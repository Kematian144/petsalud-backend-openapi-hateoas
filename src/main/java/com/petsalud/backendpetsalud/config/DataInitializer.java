package com.petsalud.backendpetsalud.config;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Configuration
@Profile("local")
public class DataInitializer {

    @Bean
    CommandLineRunner initLocalData(
            UsuarioRepository usuarioRepository,
            MascotaRepository mascotaRepository,
            CitaRepository citaRepository,
            ExpedienteMedicoRepository expedienteMedicoRepository,
            ProductoRepository productoRepository,
            VentaRepository ventaRepository,
            RecompensaRepository recompensaRepository,
            NotificacionRepository notificacionRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            if (usuarioRepository.count() > 0) {
                return;
            }

            Usuario admin = usuarioRepository.save(Usuario.builder()
                    .email("admin@petsalud.cl")
                    .password(passwordEncoder.encode("Admin1234"))
                    .rol(Rol.ADMIN)
                    .nombre("Admin")
                    .apellido("Sistema")
                    .telefono("+56911111111")
                    .direccion("Av. Principal 100")
                    .build());

            Usuario vet = usuarioRepository.save(Usuario.builder()
                    .email("vet@petsalud.cl")
                    .password(passwordEncoder.encode("Vet12345"))
                    .rol(Rol.VETERINARIO)
                    .nombre("Sofia")
                    .apellido("Lopez")
                    .telefono("+56922222222")
                    .direccion("Clinica Central")
                    .build());

            Usuario cliente = usuarioRepository.save(Usuario.builder()
                    .email("cliente@petsalud.cl")
                    .password(passwordEncoder.encode("Cliente123"))
                    .rol(Rol.CLIENTE)
                    .nombre("Carlos")
                    .apellido("Rojas")
                    .telefono("+56933333333")
                    .direccion("Calle Los Robles 45")
                    .build());

            Mascota mascota = mascotaRepository.save(Mascota.builder()
                    .nombre("Toby")
                    .especie("Perro")
                    .raza("Beagle")
                    .fechaNacimiento(LocalDate.of(2022, 5, 10))
                    .sexo("Macho")
                    .propietario(cliente)
                    .build());

            citaRepository.save(Cita.builder()
                    .mascota(mascota)
                    .veterinario(vet)
                    .fechaHora(LocalDateTime.now().plusDays(2))
                    .motivo("Control preventivo")
                    .estado("Programada")
                    .build());

            expedienteMedicoRepository.save(ExpedienteMedico.builder()
                    .mascota(mascota)
                    .veterinario(vet)
                    .descripcion("Control anual completo")
                    .diagnostico("Estado general optimo")
                    .tratamiento("Vacuna antirrabica al dia")
                    .fecha(LocalDateTime.now())
                    .build());

            Producto producto = productoRepository.save(Producto.builder()
                    .nombre("Alimento Premium 10kg")
                    .descripcion("Nutricion balanceada para perros adultos")
                    .precio(new BigDecimal("25990"))
                    .stock(15)
                    .categoria("Alimentos")
                    .build());

            ventaRepository.save(Venta.builder()
                    .usuario(cliente)
                    .productos(List.of(producto))
                    .total(new BigDecimal("25990"))
                    .fecha(LocalDateTime.now())
                    .build());

            recompensaRepository.save(Recompensa.builder()
                    .usuario(cliente)
                    .puntos(250)
                    .descripcion("Puntos acumulados por compra")
                    .build());

            notificacionRepository.save(Notificacion.builder()
                    .usuario(cliente)
                    .mensaje("Recordatorio de control preventivo para Toby")
                    .tipo("Recordatorio")
                    .fecha(LocalDateTime.now())
                    .leida(false)
                    .build());
        };
    }
}
