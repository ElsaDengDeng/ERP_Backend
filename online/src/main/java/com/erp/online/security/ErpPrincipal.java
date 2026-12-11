package com.erp.online.security;

import java.io.Serializable;
import java.security.Principal;

/** Sessionにパスワードや権限スナップショットを保存しない。 */
public record ErpPrincipal(long userId, String userCode, String displayName, String sessionVersion)
        implements Principal, Serializable {
    @Override public String getName() { return userCode; }
}
