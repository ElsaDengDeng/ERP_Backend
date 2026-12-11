package com.erp.online.security;

import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CredentialRepository {
    private final JdbcTemplate jdbc;
    public CredentialRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record Credential(long userId, String userCode, String displayName, String passwordHash,
                             boolean active, int failures, OffsetDateTime lockedUntil, String sessionVersion) {}

    /** ログインの失敗回数を同一ユーザーの並列リクエストから保護する。呼出元のトランザクション内。 */
    public Optional<Credential> findForLogin(String userCode) {
        return jdbc.query("""
                SELECT u.AppUser_ID,u.UserCode,u.DisplayName,c.PasswordHash,
                       CASE WHEN u.Active=1 AND c.Active=1 THEN 1 ELSE 0 END AS Enabled,
                       c.FailedLoginCount,c.LockedUntil,CONVERT(VARCHAR(36),c.SessionVersion) AS SessionVersion
                FROM dbo.M_AppUser u
                JOIN dbo.M_UserCredential c WITH (UPDLOCK,HOLDLOCK) ON c.AppUser_ID=u.AppUser_ID
                WHERE u.UserCode=?
                """, (rs, n) -> new Credential(rs.getLong("AppUser_ID"),rs.getString("UserCode"),
                rs.getString("DisplayName"),rs.getString("PasswordHash"),rs.getBoolean("Enabled"),
                rs.getInt("FailedLoginCount"),rs.getObject("LockedUntil",OffsetDateTime.class),
                rs.getString("SessionVersion")), userCode).stream()
                .filter(c -> c.userCode().equals(userCode)).findFirst();
    }

    public void failed(Credential c, OffsetDateTime now) {
        int failures = c.lockedUntil()!=null && !now.isBefore(c.lockedUntil()) ? 1 : Math.min(5,c.failures()+1);
        jdbc.update("""
                UPDATE dbo.M_UserCredential SET FailedLoginCount=?,LockedUntil=?,UpdatedAt=?,UpdatedBy=?
                WHERE AppUser_ID=?
                """, failures, failures>=5 ? now.plusMinutes(15) : null, now, c.userCode(), c.userId());
    }

    public void succeeded(Credential c, OffsetDateTime now) {
        jdbc.update("""
                UPDATE dbo.M_UserCredential SET FailedLoginCount=0,LockedUntil=NULL,UpdatedAt=?,UpdatedBy=?
                WHERE AppUser_ID=?
                """, now,c.userCode(),c.userId());
    }

    public boolean sessionValid(ErpPrincipal principal, OffsetDateTime now) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM dbo.M_AppUser u JOIN dbo.M_UserCredential c ON c.AppUser_ID=u.AppUser_ID
                WHERE u.AppUser_ID=? AND u.Active=1 AND c.Active=1
                  AND CONVERT(VARCHAR(36),c.SessionVersion)=?
                  AND (c.LockedUntil IS NULL OR c.LockedUntil<=?)
                """,Integer.class,principal.userId(),principal.sessionVersion(),now);
        return count!=null && count==1;
    }
}
