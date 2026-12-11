package com.erp.online.security;

import java.nio.charset.StandardCharsets;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** 明示的に有効化した1回だけ、サンプルユーザー2名のローカル認証情報を登録する。 */
@Component
@ConditionalOnProperty(name="erp.security.bootstrap-sample-credentials",havingValue="true")
public class SampleCredentialBootstrap implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final Environment environment;
    public SampleCredentialBootstrap(JdbcTemplate jdbc,PasswordEncoder encoder,Environment environment) {
        this.jdbc=jdbc; this.encoder=encoder; this.environment=environment;
    }
    @Override @Transactional
    public void run(ApplicationArguments arguments) {
        String admin=password("ERP_SAMPLE_ADMIN_PASSWORD"), user=password("ERP_SAMPLE_USER_PASSWORD");
        if(admin.equals(user)) throw new IllegalStateException("サンプル2名には異なるパスワードを設定してください。");
        provision("DEMO_ADMIN",admin);
        provision("DEMO_USER",user);
    }
    private String password(String name) {
        String value=environment.getProperty(name);
        if(value==null || value.length()<12 || value.getBytes(StandardCharsets.UTF_8).length>72)
            throw new IllegalStateException(name+"に12文字以上・UTF-8で72バイト以下のパスワードを設定してください。");
        return value;
    }
    private void provision(String userCode,String password) {
        var ids=jdbc.queryForList("SELECT AppUser_ID FROM dbo.M_AppUser WHERE UserCode=? AND Active=1",Long.class,userCode);
        if(ids.size()!=1) throw new IllegalStateException("先に有効なサンプルユーザーを登録してください: "+userCode);
        long id=ids.getFirst();
        Integer count=jdbc.queryForObject("SELECT COUNT(*) FROM dbo.M_UserCredential WITH (UPDLOCK,HOLDLOCK) WHERE AppUser_ID=?",Integer.class,id);
        if(count==null || count!=0) throw new IllegalStateException("認証情報は登録済みです。上書きしません: "+userCode);
        jdbc.update("INSERT dbo.M_UserCredential(AppUser_ID,PasswordHash,CreatedBy,UpdatedBy) VALUES(?,?,?,?)",
                id,encoder.encode(password),"SAMPLE_SETUP","SAMPLE_SETUP");
    }
}
