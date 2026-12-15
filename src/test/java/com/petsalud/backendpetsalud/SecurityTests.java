package com.petsalud.backendpetsalud;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;
import com.petsalud.backendpetsalud.security.JwtUtil;
import com.petsalud.backendpetsalud.security.UsuarioDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class SecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    private Usuario admin;
    private Usuario veterinario;
    private Usuario cliente1;
    private Usuario cliente2;
    private Mascota mascotaCliente1;
    private Mascota mascotaCliente2;
    private Cita citaCliente1;
    private ExpedienteMedico expedienteCliente1;
    private Venta ventaCliente1;

    private String tokenAdmin;
    private String tokenVet;
    private String tokenCliente1;
    private String tokenCliente2;

    @BeforeEach
    void setUp() {
        expedienteMedicoRepository.deleteAll();
        citaRepository.deleteAll();
        ventaRepository.deleteAll();
        productoRepository.deleteAll();
        mascotaRepository.deleteAll();
        usuarioRepository.deleteAll();

        admin = usuarioRepository.save(Usuario.builder()
                .email("admin@petsalud.cl")
                .password(passwordEncoder.encode("Admin1234"))
                .rol(Rol.ADMIN)
                .nombre("Admin")
                .apellido("Sistema")
                .build());

        veterinario = usuarioRepository.save(Usuario.builder()
                .email("vet@petsalud.cl")
                .password(passwordEncoder.encode("Vet12345"))
                .rol(Rol.VETERINARIO)
                .nombre("Dra. Sofia")
                .apellido("Lopez")
                .build());

        cliente1 = usuarioRepository.save(Usuario.builder()
                .email("cliente1@petsalud.cl")
                .password(passwordEncoder.encode("Cliente123"))
                .rol(Rol.CLIENTE)
                .nombre("Carlos")
                .apellido("Rojas")
                .build());

        cliente2 = usuarioRepository.save(Usuario.builder()
                .email("cliente2@petsalud.cl")
                .password(passwordEncoder.encode("Cliente123"))
                .rol(Rol.CLIENTE)
                .nombre("Lucia")
                .apellido("Mendez")
                .build());

        mascotaCliente1 = mascotaRepository.save(Mascota.builder()
                .nombre("Toby")
                .especie("Perro")
                .propietario(cliente1)
                .build());

        mascotaCliente2 = mascotaRepository.save(Mascota.builder()
                .nombre("Nube")
                .especie("Gato")
                .propietario(cliente2)
                .build());

        citaCliente1 = citaRepository.save(Cita.builder()
                .mascota(mascotaCliente1)
                .veterinario(veterinario)
                .fechaHora(LocalDateTime.of(2026, 12, 15, 11, 0))
                .estado("Agendada")
                .motivo("Vacunacion")
                .build());

        expedienteCliente1 = expedienteMedicoRepository.save(ExpedienteMedico.builder()
                .mascota(mascotaCliente1)
                .veterinario(veterinario)
                .fecha(LocalDateTime.now())
                .descripcion("Chequeo general")
                .diagnostico("Saludable")
                .tratamiento("Sin tratamiento")
                .build());

        Producto prod = productoRepository.save(Producto.builder()
                .nombre("Antiparasitario")
                .precio(new BigDecimal("12000"))
                .stock(10)
                .categoria("Medicamentos")
                .build());

        ventaCliente1 = ventaRepository.save(Venta.builder()
                .usuario(cliente1)
                .productos(List.of(prod))
                .total(new BigDecimal("12000"))
                .fecha(LocalDateTime.now())
                .build());

        tokenAdmin = jwtUtil.generateToken(new UsuarioDetails(admin), Rol.ADMIN.name());
        tokenVet = jwtUtil.generateToken(new UsuarioDetails(veterinario), Rol.VETERINARIO.name());
        tokenCliente1 = jwtUtil.generateToken(new UsuarioDetails(cliente1), Rol.CLIENTE.name());
        tokenCliente2 = jwtUtil.generateToken(new UsuarioDetails(cliente2), Rol.CLIENTE.name());
    }

    @Test
    @DisplayName("1. Peticion anonima sin token debe retornar 401 Unauthorized (no 403)")
    void testAccesoNoAutenticadoRetorna401() throws Exception {
        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("2. Token revocado tras logout debe ser rechazado con 401 y refresh debe emitir nuevo token")
    void testCicloDeVidaTokenRefreshYLogout() throws Exception {
        UsuarioDetails details = new UsuarioDetails(cliente1);
        String accessToken = jwtUtil.generateToken(details, Rol.CLIENTE.name());
        String refreshToken = jwtUtil.generateRefreshToken(details, Rol.CLIENTE.name());

        // Access token funciona antes del logout
        mockMvc.perform(get("/api/mascotas/" + mascotaCliente1.getId())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        // Refresh token emite nuevo access token
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // Logout revoca el access token
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        // El mismo token revocado ya no es aceptado
        mockMvc.perform(get("/api/mascotas/" + mascotaCliente1.getId())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("3. Matriz de roles y control IDOR para CLIENTE")
    void testPermisosYPropiedadCliente() throws Exception {
        // CLIENTE puede consultar su propia mascota, cita, expediente y venta
        mockMvc.perform(get("/api/mascotas/" + mascotaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/citas/" + citaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/expedientes/" + expedienteCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/ventas/" + ventaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isOk());

        // IDOR: CLIENTE2 NO puede acceder a recursos de CLIENTE1 (403 Forbidden)
        mockMvc.perform(get("/api/mascotas/" + mascotaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente2))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/citas/" + citaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente2))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/expedientes/" + expedienteCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente2))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/ventas/" + ventaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente2))
                .andExpect(status().isForbidden());

        // CLIENTE no puede listar todos los usuarios ni eliminar mascotas (403 Forbidden)
        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/mascotas/" + mascotaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("4. Matriz de roles para VETERINARIO y ADMIN")
    void testPermisosVeterinarioYAdmin() throws Exception {
        // VETERINARIO puede consultar expedientes y actualizar estado de citas
        mockMvc.perform(get("/api/expedientes/" + expedienteCliente1.getId())
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/citas/" + citaCliente1.getId() + "/estado")
                        .param("estado", "Completada")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Completada"));

        // VETERINARIO NO puede listar todos los usuarios ni listar todas las ventas (403)
        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/ventas")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isForbidden());

        // ADMIN tiene acceso a listado de usuarios sin exponer password
        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("password"))));
    }

    @Test
    @DisplayName("5. Registro con DTO valida datos, fuerza rol CLIENTE y oculta password")
    void testRegistroDtoValidacionYSinExposicionPassword() throws Exception {
        // Intento de escalacion enviando "rol":"ADMIN" y password valido
        String body = "{\"email\":\"nuevo@petsalud.cl\",\"password\":\"ClaveSegura123\",\"nombre\":\"Pedro\",\"rol\":\"ADMIN\"}";

        mockMvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.password").doesNotExist());

        // Validacion @Valid rechaza email invalido y password corto
        String bodyInvalido = "{\"email\":\"no-es-email\",\"password\":\"123\",\"nombre\":\"\"}";
        mockMvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyInvalido))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("6. Proteccion CSRF: peticiones mutantes sin Bearer JWT son rechazadas con 401")
    void testProteccionCsrfSinCookiesEnApiStateless() throws Exception {
        // Sin Authorization header (simulando ataque cross-site basado en cookies)
        mockMvc.perform(post("/api/mascotas/propietario/" + cliente1.getId())
                        .header("Origin", "https://atacante.evil")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Hacker\",\"especie\":\"Perro\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("7. Proteccion contra SQL Injection en login y busqueda parametrizada")
    void testProteccionSqlInjectionEnEndpointsReales() throws Exception {
        // Intento SQLi en endpoint real de login
        String loginSqli = "{\"email\":\"admin@petsalud.cl' OR '1'='1\",\"password\":\"cualquiera\"}";
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginSqli))
                .andExpect(status().isBadRequest());

        // Intento SQLi en filtro de productos por categoria
        mockMvc.perform(get("/api/productos/categoria")
                        .param("categoria", "' OR '1'='1")
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").doesNotExist());
    }

    @Test
    @DisplayName("8. Manejo seguro de payload XSS sobre superficie HTTP JSON")
    void testManejoPayloadXss() throws Exception {
        String body = "{\"email\":\"xss@petsalud.cl\",\"password\":\"Pass12345\",\"nombre\":\"<script>alert('xss')</script>\"}";

        mockMvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.valueOf("application/hal+json")))
                .andExpect(jsonPath("$.password").doesNotExist());

        Optional<Usuario> usuarioGuardado = usuarioRepository.findByEmail("xss@petsalud.cl");
        assertTrue(usuarioGuardado.isPresent());
        assertEquals("<script>alert('xss')</script>", usuarioGuardado.get().getNombre());
    }
}
