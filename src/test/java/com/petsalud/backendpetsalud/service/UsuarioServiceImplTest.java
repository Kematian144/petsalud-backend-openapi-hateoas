package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioServiceImpl usuarioService;

    @Test
    @DisplayName("Debe registrar usuario encriptando la contrasena con PasswordEncoder")
    void testRegistrarUsuarioExitoso() {
        Usuario usuario = Usuario.builder()
                .email("nuevo@petsalud.cl")
                .password("Clave1234")
                .nombre("Maria")
                .rol(Rol.CLIENTE)
                .build();

        when(usuarioRepository.findByEmail("nuevo@petsalud.cl")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Clave1234")).thenReturn("$2a$10$hashed");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario guardado = usuarioService.registrarUsuario(usuario);

        assertEquals("$2a$10$hashed", guardado.getPassword());
        verify(passwordEncoder).encode("Clave1234");
        verify(usuarioRepository).save(usuario);
    }

    @Test
    @DisplayName("Debe fallar si el email ya esta registrado")
    void testRegistrarUsuarioEmailDuplicado() {
        Usuario existente = Usuario.builder().id(1L).email("duplicado@petsalud.cl").build();
        when(usuarioRepository.findByEmail("duplicado@petsalud.cl")).thenReturn(Optional.of(existente));

        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.registrarUsuario(Usuario.builder().email("duplicado@petsalud.cl").build()));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe actualizar datos de perfil sin modificar email ni contrasena")
    void testActualizarUsuarioExitoso() {
        Usuario existente = Usuario.builder()
                .id(1L)
                .email("user@petsalud.cl")
                .password("$2a$10$secret")
                .nombre("Viejo")
                .build();
        Usuario datos = Usuario.builder()
                .nombre("Nuevo")
                .apellido("Perez")
                .telefono("99999999")
                .direccion("Av. Siempre Viva 123")
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario actualizado = usuarioService.actualizarUsuario(1L, datos);

        assertEquals("Nuevo", actualizado.getNombre());
        assertEquals("user@petsalud.cl", actualizado.getEmail());
        assertEquals("$2a$10$secret", actualizado.getPassword());
    }
}
