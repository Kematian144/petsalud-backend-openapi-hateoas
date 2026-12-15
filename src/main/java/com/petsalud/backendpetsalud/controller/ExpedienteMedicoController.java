package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.ExpedienteMedicoRequestDto;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/expedientes")
@Tag(name = "Expedientes Medicos", description = "Gestion de historiales clinicos diagnosticos y tratamientos")
public class ExpedienteMedicoController {

    @Autowired
    private ExpedienteMedicoService expedienteMedicoService;

    @Operation(
            summary = "Agregar registro medico",
            description = "Registra un nuevo antecedente clinico para una mascota. Perfiles permitidos: VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expediente registrado correctamente con enlaces HATEOAS"),
            @ApiResponse(responseCode = "400", description = "Campos clinicos invalidos o mascota/veterinario no encontrado"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado para rol CLIENTE")
    })
    @PostMapping
    @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
    public ResponseEntity<EntityModel<ExpedienteMedico>> agregarRegistro(
            @RequestParam Long mascotaId,
            @RequestParam Long veterinarioId,
            @Valid @RequestBody ExpedienteMedicoRequestDto dto) {
        ExpedienteMedico registro = ExpedienteMedico.builder()
                .descripcion(dto.getDescripcion())
                .diagnostico(dto.getDiagnostico())
                .tratamiento(dto.getTratamiento())
                .build();
        ExpedienteMedico nuevoRegistro = expedienteMedicoService.agregarRegistro(mascotaId, veterinarioId, registro);
        return ResponseEntity.ok(toModel(nuevoRegistro));
    }

    @Operation(
            summary = "Listar todos los expedientes",
            description = "Obtiene todos los registros clinicos del sistema. Perfiles permitidos: VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de expedientes con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado para rol CLIENTE")
    })
    @GetMapping
    @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarTodosLosRegistros() {
        List<EntityModel<ExpedienteMedico>> registros = expedienteMedicoService.listarTodosLosRegistros().stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                registros,
                linkTo(methodOn(ExpedienteMedicoController.class).listarTodosLosRegistros()).withSelfRel()
        ));
    }

    @Operation(
            summary = "Obtener expediente por ID",
            description = "Consulta un registro clinico por su identificador. Perfiles permitidos: CLIENTE propietario, VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expediente encontrado con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre el expediente solicitado"),
            @ApiResponse(responseCode = "404", description = "Expediente no encontrado")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN', 'CLIENTE') and @ownershipSecurity.puedeAccederExpediente(#id, authentication)")
    public ResponseEntity<EntityModel<ExpedienteMedico>> obtenerRegistroPorId(@PathVariable Long id) {
        return expedienteMedicoService.obtenerRegistroPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Listar expedientes por mascota",
            description = "Obtiene el historial clinico de una mascota. Perfiles permitidos: CLIENTE propietario, VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historial clinico de la mascota"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos para consultar la mascota")
    })
    @GetMapping("/mascota/{mascotaId}")
    @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN', 'CLIENTE') and @ownershipSecurity.puedeConsultarMascota(#mascotaId, authentication)")
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarRegistrosPorMascota(@PathVariable Long mascotaId) {
        List<EntityModel<ExpedienteMedico>> registros = expedienteMedicoService.listarRegistrosPorMascota(mascotaId).stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                registros,
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId)).withSelfRel(),
                linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota")
        ));
    }

    @Operation(
            summary = "Eliminar expediente",
            description = "Elimina un registro clinico por su ID. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Expediente eliminado correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> eliminarRegistro(@PathVariable Long id) {
        expedienteMedicoService.eliminarRegistro(id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<ExpedienteMedico> toModel(ExpedienteMedico expediente) {
        EntityModel<ExpedienteMedico> model = EntityModel.of(
                expediente,
                linkTo(methodOn(ExpedienteMedicoController.class).obtenerRegistroPorId(expediente.getId())).withSelfRel(),
                linkTo(methodOn(ExpedienteMedicoController.class).listarTodosLosRegistros()).withRel("expedientes")
        );
        if (expediente.getMascota() != null && expediente.getMascota().getId() != null) {
            Long mascotaId = expediente.getMascota().getId();
            model.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota"));
            model.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId)).withRel("expedientes-mascota"));
            model.add(linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withRel("citas-mascota"));
        }
        if (expediente.getVeterinario() != null && expediente.getVeterinario().getId() != null) {
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(expediente.getVeterinario().getId())).withRel("veterinario"));
        }
        return model;
    }
}
