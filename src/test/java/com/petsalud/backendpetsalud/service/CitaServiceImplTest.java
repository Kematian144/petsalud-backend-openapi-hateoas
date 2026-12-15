package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CitaServiceImplTest {

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CitaServiceImpl citaService;

    private Mascota mascota;
    private Usuario veterinario;
    private Usuario cliente;
    private LocalDateTime fechaCita;

    @BeforeEach
    void setUp() {
        cliente = Usuario.builder()
                .id(1L)
                .email("cliente@petsalud.cl")
                .nombre("Ana")
                .rol(Rol.CLIENTE)
                .build();

        veterinario = Usuario.builder()
                .id(2L)
                .email("vet@petsalud.cl")
                .nombre("Dr. Carlos")
                .rol(Rol.VETERINARIO)
                .build();

        mascota = Mascota.builder()
                .id(10L)
                .nombre("Firulais")
                .especie("Perro")
                .propietario(cliente)
                .build();

        fechaCita = LocalDateTime.of(2026, 12, 10, 10, 30);
    }

    @Test
    @DisplayName("Debe agendar cita correctamente con estado Agendada")
    void testAgendarCitaExitoso() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(citaRepository.existsByVeterinarioIdAndFechaHoraAndEstadoNot(2L, fechaCita, "Cancelada"))
                .thenReturn(false);
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> {
            Cita c = inv.getArgument(0);
            c.setId(100L);
            return c;
        });

        Cita resultado = citaService.agendarCita(10L, 2L, fechaCita, "Control anual");

        assertNotNull(resultado);
        assertEquals(100L, resultado.getId());
        assertEquals("Agendada", resultado.getEstado());
        assertEquals("Control anual", resultado.getMotivo());
        assertEquals(mascota, resultado.getMascota());
        assertEquals(veterinario, resultado.getVeterinario());
        verify(citaRepository).save(any(Cita.class));
    }

    @Test
    @DisplayName("Debe fallar al agendar cita si la mascota no existe")
    void testAgendarCitaMascotaNoEncontrada() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(99L, 2L, fechaCita, "Vacuna"));

        assertEquals("Mascota no encontrada", ex.getMessage());
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe fallar al agendar cita si el usuario asignado no es veterinario")
    void testAgendarCitaUsuarioNoEsVeterinario() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(10L, 1L, fechaCita, "Consulta"));

        assertTrue(ex.getMessage().contains("veterinario"));
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe lanzar conflicto si el veterinario ya tiene cita en ese horario")
    void testAgendarCitaConflictoHorario() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(citaRepository.existsByVeterinarioIdAndFechaHoraAndEstadoNot(2L, fechaCita, "Cancelada"))
                .thenReturn(true);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> citaService.agendarCita(10L, 2L, fechaCita, "Control"));

        assertTrue(ex.getMessage().contains("horario"));
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe actualizar el estado de la cita a Completada")
    void testActualizarEstadoCitaExitoso() {
        Cita citaExistente = Cita.builder().id(100L).estado("Agendada").build();
        when(citaRepository.findById(100L)).thenReturn(Optional.of(citaExistente));
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        Cita actualizada = citaService.actualizarEstadoCita(100L, "Completada");

        assertEquals("Completada", actualizada.getEstado());
        verify(citaRepository).save(citaExistente);
    }

    @Test
    @DisplayName("Debe rechazar un estado de cita invalido")
    void testActualizarEstadoCitaInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> citaService.actualizarEstadoCita(100L, "EnEspera"));
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe cancelar una cita cambiando su estado a Cancelada")
    void testCancelarCitaExitoso() {
        Cita citaExistente = Cita.builder().id(100L).estado("Agendada").build();
        when(citaRepository.findById(100L)).thenReturn(Optional.of(citaExistente));
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        citaService.cancelarCita(100L);

        assertEquals("Cancelada", citaExistente.getEstado());
        verify(citaRepository).save(citaExistente);
    }

    @Test
    @DisplayName("Debe listar citas por mascota, veterinario y rango de fechas")
    void testListadosDeCitas() {
        Cita c1 = Cita.builder().id(1L).mascota(mascota).veterinario(veterinario).fechaHora(fechaCita).build();
        when(citaRepository.findByMascotaId(10L)).thenReturn(List.of(c1));
        when(citaRepository.findByVeterinarioId(2L)).thenReturn(List.of(c1));
        when(citaRepository.findByFechaHoraBetween(fechaCita.minusDays(1), fechaCita.plusDays(1)))
                .thenReturn(List.of(c1));

        assertEquals(1, citaService.listarCitasPorMascota(10L).size());
        assertEquals(1, citaService.listarCitasPorVeterinario(2L).size());
        assertEquals(1, citaService.listarCitasEntreFechas(fechaCita.minusDays(1), fechaCita.plusDays(1)).size());
    }
}
