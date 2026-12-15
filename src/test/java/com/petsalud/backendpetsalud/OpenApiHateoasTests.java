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

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class OpenApiHateoasTests {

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
    private ProductoRepository productoRepository;

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private RecompensaRepository recompensaRepository;

    private Usuario admin;
    private Usuario veterinario;
    private Usuario cliente;
    private Mascota mascota;
    private Cita cita;
    private ExpedienteMedico expediente;
    private Producto productoDisponible;
    private Producto productoAgotado;
    private Venta venta;
    private Recompensa recompensa;

    private String tokenAdmin;
    private String tokenVet;
    private String tokenCliente;

    @BeforeEach
    void setUp() {
        recompensaRepository.deleteAll();
        ventaRepository.deleteAll();
        productoRepository.deleteAll();
        expedienteMedicoRepository.deleteAll();
        citaRepository.deleteAll();
        mascotaRepository.deleteAll();
        usuarioRepository.deleteAll();

        admin = usuarioRepository.save(Usuario.builder()
                .email("admin.api@petsalud.cl")
                .password(passwordEncoder.encode("Admin1234"))
                .rol(Rol.ADMIN)
                .nombre("Admin")
                .apellido("PetSalud")
                .build());

        veterinario = usuarioRepository.save(Usuario.builder()
                .email("vet.api@petsalud.cl")
                .password(passwordEncoder.encode("Vet12345"))
                .rol(Rol.VETERINARIO)
                .nombre("Camila")
                .apellido("Vega")
                .build());

        cliente = usuarioRepository.save(Usuario.builder()
                .email("cliente.api@petsalud.cl")
                .password(passwordEncoder.encode("Cliente123"))
                .rol(Rol.CLIENTE)
                .nombre("Diego")
                .apellido("Silva")
                .build());

        mascota = mascotaRepository.save(Mascota.builder()
                .nombre("Luna")
                .especie("Gato")
                .raza("Siames")
                .propietario(cliente)
                .build());

        cita = citaRepository.save(Cita.builder()
                .mascota(mascota)
                .veterinario(veterinario)
                .fechaHora(LocalDateTime.now().plusDays(1))
                .motivo("Control anual")
                .estado("Programada")
                .build());

        expediente = expedienteMedicoRepository.save(ExpedienteMedico.builder()
                .mascota(mascota)
                .veterinario(veterinario)
                .descripcion("Revision general")
                .diagnostico("Paciente saludable")
                .tratamiento("Control en 6 meses")
                .fecha(LocalDateTime.now())
                .build());

        productoDisponible = productoRepository.save(Producto.builder()
                .nombre("Shampoo Dermatologico")
                .descripcion("Uso veterinario")
                .precio(new BigDecimal("12000"))
                .stock(5)
                .categoria("Higiene")
                .build());

        productoAgotado = productoRepository.save(Producto.builder()
                .nombre("Vitamina Renal")
                .descripcion("Suplemento")
                .precio(new BigDecimal("18000"))
                .stock(0)
                .categoria("Farmacia")
                .build());

        venta = ventaRepository.save(Venta.builder()
                .usuario(cliente)
                .productos(List.of(productoDisponible))
                .total(new BigDecimal("12000"))
                .fecha(LocalDateTime.now())
                .build());

        recompensa = recompensaRepository.save(Recompensa.builder()
                .usuario(cliente)
                .puntos(120)
                .descripcion("Bono primera compra")
                .build());

        tokenAdmin = jwtUtil.generateToken(new UsuarioDetails(admin), "ADMIN");
        tokenVet = jwtUtil.generateToken(new UsuarioDetails(veterinario), "VETERINARIO");
        tokenCliente = jwtUtil.generateToken(new UsuarioDetails(cliente), "CLIENTE");
    }

    @Test
    @DisplayName("Debe exponer documentacion OpenAPI en /v3/api-docs sin requerir autenticacion")
    void testOpenApiDocsPublico() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.info.title").value("PetSalud API"))
                .andExpect(jsonPath("$.paths['/api/citas']").exists())
                .andExpect(jsonPath("$.paths['/api/expedientes']").exists())
                .andExpect(jsonPath("$.paths['/api/ventas']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth").exists());
    }

    @Test
    @DisplayName("Debe exponer Swagger UI en /swagger-ui/index.html")
    void testSwaggerUiAccesible() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Swagger UI")));
    }

    @Test
    @DisplayName("Debe retornar enlaces HATEOAS en citas y coleccion de citas")
    void testHateoasCitas() throws Exception {
        mockMvc.perform(get("/api/citas/" + cita.getId())
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivo").value("Control anual"))
                .andExpect(jsonPath("$._links.self.href").value(containsString("/api/citas/" + cita.getId())))
                .andExpect(jsonPath("$._links.mascota.href").value(containsString("/api/mascotas/" + mascota.getId())))
                .andExpect(jsonPath("$._links.expedientes-mascota.href").value(containsString("/api/expedientes/mascota/" + mascota.getId())));

        mockMvc.perform(get("/api/citas")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value(containsString("/api/citas")))
                .andExpect(jsonPath("$._embedded").exists());
    }

    @Test
    @DisplayName("Debe retornar enlaces HATEOAS en expedientes mascotas productos ventas y recompensas")
    void testHateoasRecursosPrincipales() throws Exception {
        mockMvc.perform(get("/api/expedientes/" + expediente.getId())
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value(containsString("/api/expedientes/" + expediente.getId())))
                .andExpect(jsonPath("$._links.mascota.href").value(containsString("/api/mascotas/" + mascota.getId())))
                .andExpect(jsonPath("$._links.veterinario.href").value(containsString("/api/usuarios/" + veterinario.getId())));

        mockMvc.perform(get("/api/mascotas/" + mascota.getId())
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value(containsString("/api/mascotas/" + mascota.getId())))
                .andExpect(jsonPath("$._links.citas.href").value(containsString("/api/citas/mascota/" + mascota.getId())))
                .andExpect(jsonPath("$._links.expedientes.href").value(containsString("/api/expedientes/mascota/" + mascota.getId())));

        mockMvc.perform(get("/api/productos/" + productoDisponible.getId())
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value(containsString("/api/productos/" + productoDisponible.getId())))
                .andExpect(jsonPath("$._links.productos.href").value(containsString("/api/productos")));

        mockMvc.perform(get("/api/ventas/" + venta.getId())
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value(containsString("/api/ventas/" + venta.getId())))
                .andExpect(jsonPath("$._links.recompensas-usuario.href").value(containsString("/api/recompensas/usuario/" + cliente.getId())));

        mockMvc.perform(get("/api/recompensas/" + recompensa.getId())
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value(containsString("/api/recompensas/" + recompensa.getId())))
                .andExpect(jsonPath("$._links.ventas-usuario.href").value(containsString("/api/ventas/usuario/" + cliente.getId())));
    }

    @Test
    @DisplayName("Debe rechazar expediente con campo clinico obligatorio vacio")
    void testExpedienteCampoClinicoVacio() throws Exception {
        String payload = """
                {
                  "descripcion": "Control postoperatorio",
                  "diagnostico": "",
                  "tratamiento": "Analgesico"
                }
                """;

        mockMvc.perform(post("/api/expedientes")
                        .param("mascotaId", String.valueOf(mascota.getId()))
                        .param("veterinarioId", String.valueOf(veterinario.getId()))
                        .header("Authorization", "Bearer " + tokenVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("Debe rechazar venta con inventario mixto conservando ambos stocks")
    void testVentaInventarioMixtoConservaStock() throws Exception {
        String body = "[" + productoDisponible.getId() + "," + productoAgotado.getId() + "]";

        mockMvc.perform(post("/api/ventas")
                        .param("usuarioId", String.valueOf(cliente.getId()))
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        Producto disponibleActualizado = productoRepository.findById(productoDisponible.getId()).orElseThrow();
        Producto agotadoActualizado = productoRepository.findById(productoAgotado.getId()).orElseThrow();

        assertEquals(5, disponibleActualizado.getStock());
        assertEquals(0, agotadoActualizado.getStock());
        assertEquals(1, ventaRepository.count());
    }
}
