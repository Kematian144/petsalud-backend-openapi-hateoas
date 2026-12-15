package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.LoginRequestDto;
import com.petsalud.backendpetsalud.dto.LoginResponseDto;
import com.petsalud.backendpetsalud.dto.RefreshTokenRequestDto;
import com.petsalud.backendpetsalud.security.JwtUtil;
import com.petsalud.backendpetsalud.security.TokenBlacklistService;
import com.petsalud.backendpetsalud.security.UsuarioDetails;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticacion", description = "Inicio de sesion renovacion y cierre de sesion con JWT")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UsuarioDetailsService usuarioDetailsService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TokenBlacklistService tokenBlacklistService;

    @Operation(
            summary = "Iniciar sesion",
            description = "Autentica al usuario y entrega access token y refresh token JWT. Acceso publico."
    )
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Autenticacion exitosa"),
            @ApiResponse(responseCode = "400", description = "Formato de credenciales invalido"),
            @ApiResponse(responseCode = "401", description = "Credenciales incorrectas")
    })
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequestDto loginRequest) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginRequest.getEmail(), loginRequest.getPassword())
            );
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(401).body(Map.of(
                    "status", 401,
                    "error", "No autorizado",
                    "message", "Credenciales invalidas"
            ));
        }

        UsuarioDetails userDetails = (UsuarioDetails) usuarioDetailsService.loadUserByUsername(loginRequest.getEmail());
        String rol = userDetails.getUsuario().getRol().name();

        String token = jwtUtil.generateToken(userDetails, rol);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails, rol);

        LoginResponseDto response = LoginResponseDto.builder()
                .token(token)
                .refreshToken(refreshToken)
                .tipo("Bearer")
                .expiresIn(jwtUtil.getExpirationSeconds())
                .email(userDetails.getUsername())
                .rol(rol)
                .build();

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Renovar token de acceso",
            description = "Genera un nuevo access token a partir de un refresh token valido. Acceso publico."
    )
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Token renovado correctamente"),
            @ApiResponse(responseCode = "401", description = "Refresh token invalido expirado o revocado")
    })
    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@Valid @RequestBody RefreshTokenRequestDto request) {
        String refreshToken = request.getRefreshToken();
        try {
            String jti = jwtUtil.extractJti(refreshToken);
            if (tokenBlacklistService.isRevoked(jti)) {
                return ResponseEntity.status(401).body(Map.of("message", "Refresh token revocado"));
            }
            String email = jwtUtil.extractUsername(refreshToken);
            UsuarioDetails userDetails = (UsuarioDetails) usuarioDetailsService.loadUserByUsername(email);

            if (!jwtUtil.validateRefreshToken(refreshToken, userDetails)) {
                return ResponseEntity.status(401).body(Map.of("message", "Refresh token invalido o expirado"));
            }

            String rol = userDetails.getUsuario().getRol().name();
            String newAccessToken = jwtUtil.generateToken(userDetails, rol);

            return ResponseEntity.ok(LoginResponseDto.builder()
                    .token(newAccessToken)
                    .refreshToken(refreshToken)
                    .tipo("Bearer")
                    .expiresIn(jwtUtil.getExpirationSeconds())
                    .email(userDetails.getUsername())
                    .rol(rol)
                    .build());
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("message", "Refresh token invalido"));
        }
    }

    @Operation(
            summary = "Cerrar sesion",
            description = "Revoca el token JWT actual agregandolo a la lista negra. Requiere token Bearer."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesion cerrada y token revocado"),
            @ApiResponse(responseCode = "401", description = "No autenticado")
    })
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                String jti = jwtUtil.extractJti(token);
                Date expiration = jwtUtil.extractExpiration(token);
                tokenBlacklistService.revokeToken(jti, expiration);
            } catch (Exception ignored) {
                return ResponseEntity.ok(Map.of("message", "Sesion cerrada y token revocado exitosamente"));
            }
        }
        return ResponseEntity.ok(Map.of("message", "Sesion cerrada y token revocado exitosamente"));
    }
}
