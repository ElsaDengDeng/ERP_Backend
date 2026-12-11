package com.erp.online.security;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.erp.online.accounting.journal.application.DatabaseJournalAccess;
import com.erp.online.accounting.journal.application.JournalAccess;
import org.junit.jupiter.api.Test;

class DatabaseJournalAccessTest {
    @Test void allJournalOperationsUseCurrentDatabasePermissionForTheActor() {
        var auth=mock(AuthorizationService.class); var access=new DatabaseJournalAccess(auth);
        for(var operation:JournalAccess.Operation.values()) {
            if (operation==JournalAccess.Operation.SELF_APPROVE) continue;
            String action=operation.name().toLowerCase(java.util.Locale.ROOT);
            when(auth.legacyAllowed("DEMO_ADMIN","journal",action)).thenReturn(true);
            assertTrue(access.allowed("DEMO_ADMIN",operation,null));
            assertFalse(access.allowed("DEMO_USER",operation,null));
        }
    }
    @Test void selfApprovalRequiresBothAdministratorAndJournalApprovalPermission() {
        var auth=mock(AuthorizationService.class); var access=new DatabaseJournalAccess(auth);
        when(auth.legacyAllowed("ADMIN","journal","approve")).thenReturn(true);
        assertFalse(access.allowed("ADMIN",JournalAccess.Operation.SELF_APPROVE,null));
        when(auth.systemAllowed("ADMIN","role_assignment","manage")).thenReturn(true);
        assertTrue(access.allowed("ADMIN",JournalAccess.Operation.SELF_APPROVE,null));
        when(auth.legacyAllowed("ADMIN","journal","approve")).thenReturn(false);
        assertFalse(access.allowed("ADMIN",JournalAccess.Operation.SELF_APPROVE,null));
    }
}
