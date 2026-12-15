package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private UsuarioDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(jwtUtil, "expiration", 900000L);
        ReflectionTestUtils.setField(jwtUtil, "refreshExpiration", 604800000L);

        Usuario usuario = Usuario.builder()
                .id(1L)
                .email("vet@petsalud.cl")
                .password("encoded")
                .rol(Rol.VETERINARIO)
                .build();
        userDetails = new UsuarioDetails(usuario);
    }

    @Test
    @DisplayName("Debe generar Access Token valido con JTI, rol y expiracion de 15 minutos")
    void testGenerarYValidarAccessToken() {
        String token = jwtUtil.generateToken(userDetails, "VETERINARIO");

        assertNotNull(token);
        assertEquals("vet@petsalud.cl", jwtUtil.extractUsername(token));
        assertEquals("VETERINARIO", jwtUtil.extractRol(token));
        assertEquals(JwtUtil.TOKEN_TYPE_ACCESS, jwtUtil.extractTokenType(token));
        assertNotNull(jwtUtil.extractJti(token));
        assertTrue(jwtUtil.validateToken(token, userDetails));
        assertFalse(jwtUtil.isRefreshToken(token));
        assertEquals(900L, jwtUtil.getExpirationSeconds());
    }

    @Test
    @DisplayName("Debe generar Refresh Token valido y rechazarlo como Access Token")
    void testRefreshTokenNoSirveComoAccessToken() {
        String refreshToken = jwtUtil.generateRefreshToken(userDetails, "VETERINARIO");

        assertTrue(jwtUtil.isRefreshToken(refreshToken));
        assertTrue(jwtUtil.validateRefreshToken(refreshToken, userDetails));
        assertFalse(jwtUtil.validateToken(refreshToken, userDetails));
    }
}
