package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpedienteMedicoServiceImplTest {

    @Mock
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ExpedienteMedicoServiceImpl expedienteService;

    private Mascota mascota;
    private Usuario veterinario;

    @BeforeEach
    void setUp() {
        mascota = Mascota.builder().id(10L).nombre("Michi").especie("Gato").build();
        veterinario = Usuario.builder().id(2L).email("vet@petsalud.cl").rol(Rol.VETERINARIO).build();
    }

    @Test
    @DisplayName("Debe registrar un expediente medico completo asociado a mascota y veterinario")
    void testAgregarRegistroExitoso() {
        ExpedienteMedico registro = ExpedienteMedico.builder()
                .descripcion("Control postoperatorio")
                .diagnostico("Recuperacion favorable")
                .tratamiento("Analgesico oral cada 12h")
                .build();

        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(expedienteMedicoRepository.save(any(ExpedienteMedico.class))).thenAnswer(inv -> {
            ExpedienteMedico e = inv.getArgument(0);
            e.setId(50L);
            return e;
        });

        ExpedienteMedico guardado = expedienteService.agregarRegistro(10L, 2L, registro);

        assertNotNull(guardado);
        assertEquals(50L, guardado.getId());
        assertNotNull(guardado.getFecha());
        assertEquals(mascota, guardado.getMascota());
        assertEquals(veterinario, guardado.getVeterinario());
        assertEquals("Recuperacion favorable", guardado.getDiagnostico());
        verify(expedienteMedicoRepository).save(registro);
    }

    @Test
    @DisplayName("Debe rechazar registro con campo clinico obligatorio vacio")
    void testAgregarRegistroCampoClinicoVacio() {
        ExpedienteMedico registroIncompleto = ExpedienteMedico.builder()
                .descripcion("Control general")
                .diagnostico("   ")
                .tratamiento("Reposo")
                .build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expedienteService.agregarRegistro(10L, 2L, registroIncompleto));

        assertTrue(ex.getMessage().contains("obligatorios"));
        verify(expedienteMedicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe fallar al agregar registro si la mascota no existe")
    void testAgregarRegistroMascotaNoEncontrada() {
        ExpedienteMedico registroValido = ExpedienteMedico.builder()
                .descripcion("Control")
                .diagnostico("Sano")
                .tratamiento("Ninguno")
                .build();
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expedienteService.agregarRegistro(99L, 2L, registroValido));

        assertEquals("Mascota no encontrada", ex.getMessage());
        verify(expedienteMedicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe fallar al agregar registro si el veterinario no existe")
    void testAgregarRegistroVeterinarioNoEncontrado() {
        ExpedienteMedico registroValido = ExpedienteMedico.builder()
                .descripcion("Control")
                .diagnostico("Sano")
                .tratamiento("Ninguno")
                .build();
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expedienteService.agregarRegistro(10L, 99L, registroValido));

        assertEquals("Veterinario no encontrado", ex.getMessage());
        verify(expedienteMedicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe obtener y listar expedientes por mascota y eliminar por ID")
    void testConsultarYListarExpedientes() {
        ExpedienteMedico exp = ExpedienteMedico.builder().id(50L).mascota(mascota).diagnostico("Sano").build();
        when(expedienteMedicoRepository.findById(50L)).thenReturn(Optional.of(exp));
        when(expedienteMedicoRepository.findByMascotaId(10L)).thenReturn(List.of(exp));

        assertTrue(expedienteService.obtenerRegistroPorId(50L).isPresent());
        assertEquals(1, expedienteService.listarRegistrosPorMascota(10L).size());

        expedienteService.eliminarRegistro(50L);
        verify(expedienteMedicoRepository).deleteById(50L);
    }
}
