package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MascotaServiceImplTest {

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private MascotaServiceImpl mascotaService;

    private Usuario propietario;

    @BeforeEach
    void setUp() {
        propietario = Usuario.builder()
                .id(1L)
                .email("dueno@petsalud.cl")
                .nombre("Luis")
                .rol(Rol.CLIENTE)
                .build();
    }

    @Test
    @DisplayName("Debe registrar una mascota asignandola a su propietario")
    void testRegistrarMascotaExitoso() {
        Mascota mascota = Mascota.builder()
                .nombre("Rex")
                .especie("Perro")
                .raza("Pastor Aleman")
                .fechaNacimiento(LocalDate.of(2022, 5, 10))
                .sexo("Macho")
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(propietario));
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(inv -> {
            Mascota m = inv.getArgument(0);
            m.setId(10L);
            return m;
        });

        Mascota guardada = mascotaService.registrarMascota(mascota, 1L);

        assertNotNull(guardada);
        assertEquals(10L, guardada.getId());
        assertEquals(propietario, guardada.getPropietario());
        assertEquals("Rex", guardada.getNombre());
        verify(mascotaRepository).save(mascota);
    }

    @Test
    @DisplayName("Debe fallar al registrar mascota si el propietario no existe")
    void testRegistrarMascotaPropietarioNoEncontrado() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(new Mascota(), 99L));

        assertEquals("Propietario no encontrado", ex.getMessage());
        verify(mascotaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe actualizar los datos de una mascota existente")
    void testActualizarMascotaExitoso() {
        Mascota existente = Mascota.builder()
                .id(10L)
                .nombre("Rex")
                .especie("Perro")
                .propietario(propietario)
                .build();

        Mascota cambios = Mascota.builder()
                .nombre("Rex Jr")
                .especie("Perro")
                .raza("Mestizo")
                .fechaNacimiento(LocalDate.of(2022, 5, 10))
                .sexo("Macho")
                .build();

        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(inv -> inv.getArgument(0));

        Mascota actualizada = mascotaService.actualizarMascota(10L, cambios);

        assertEquals("Rex Jr", actualizada.getNombre());
        assertEquals("Mestizo", actualizada.getRaza());
        assertEquals(propietario, actualizada.getPropietario());
    }

    @Test
    @DisplayName("Debe fallar al actualizar mascota inexistente")
    void testActualizarMascotaNoEncontrada() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> mascotaService.actualizarMascota(99L, new Mascota()));
    }

    @Test
    @DisplayName("Debe mantener consistencia entre mascota, citas y expedientes al listar")
    void testConsistenciaMascotaConCitasYExpedientes() {
        Mascota mascota = Mascota.builder()
                .id(10L)
                .nombre("Luna")
                .propietario(propietario)
                .citas(List.of(Cita.builder().id(1L).estado("Agendada").build()))
                .expedientesMedicos(List.of(ExpedienteMedico.builder().id(2L).diagnostico("Vacuna al dia").build()))
                .build();

        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(mascotaRepository.findByPropietarioId(1L)).thenReturn(List.of(mascota));

        Optional<Mascota> encontrada = mascotaService.obtenerMascotaPorId(10L);
        assertTrue(encontrada.isPresent());
        assertEquals(1, encontrada.get().getCitas().size());
        assertEquals(1, encontrada.get().getExpedientesMedicos().size());
        assertEquals(1, mascotaService.listarMascotasPorPropietario(1L).size());

        mascotaService.eliminarMascota(10L);
        verify(mascotaRepository).deleteById(10L);
    }
}
