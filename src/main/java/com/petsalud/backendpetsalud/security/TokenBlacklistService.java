package com.petsalud.backendpetsalud.security;

import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenBlacklistService {

    // Almacena JTI revocados junto con su fecha de expiracion para limpieza automatica
    private final Map<String, Date> revokedTokens = new ConcurrentHashMap<>();

    public void revokeToken(String jti, Date expiration) {
        if (jti == null || expiration == null) {
            return;
        }
        cleanupExpiredTokens();
        revokedTokens.put(jti, expiration);
    }

    public boolean isRevoked(String jti) {
        if (jti == null) {
            return false;
        }
        Date expiration = revokedTokens.get(jti);
        if (expiration == null) {
            return false;
        }
        if (expiration.before(new Date())) {
            revokedTokens.remove(jti);
            return false;
        }
        return true;
    }

    public int getActiveRevokedCount() {
        cleanupExpiredTokens();
        return revokedTokens.size();
    }

    private void cleanupExpiredTokens() {
        Date now = new Date();
        revokedTokens.entrySet().removeIf(entry -> entry.getValue().before(now));
    }
}
