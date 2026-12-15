package com.petsalud.backendpetsalud.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class TokenBlacklistServiceTest {

    @Test
    @DisplayName("Debe revocar token vigente y limpiar tokens ya expirados")
    void testRevocacionYLimpieza() {
        TokenBlacklistService service = new TokenBlacklistService();
        Date future = new Date(System.currentTimeMillis() + 60000);
        Date past = new Date(System.currentTimeMillis() - 60000);

        service.revokeToken("jti-activo", future);
        service.revokeToken("jti-expirado", past);

        assertTrue(service.isRevoked("jti-activo"));
        assertFalse(service.isRevoked("jti-expirado"));
        assertFalse(service.isRevoked("jti-inexistente"));
        assertEquals(1, service.getActiveRevokedCount());
    }
}
