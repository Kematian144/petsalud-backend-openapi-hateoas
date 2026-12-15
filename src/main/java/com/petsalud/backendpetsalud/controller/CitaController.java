package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas", description = "Gestion y seguimiento de citas medicas veterinarias")
public class CitaController {

    @Autowired
    private CitaService citaService;

    @Operation(
            summary = "Agendar nueva cita",
            description = "Crea una cita medica para una mascota. Perfiles permitidos: CLIENTE propietario, VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita agendada correctamente con enlaces HATEOAS"),
            @ApiResponse(responseCode = "400", description = "Parametros invalidos o mascota/veterinario no encontrado"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre la mascota indicada"),
            @ApiResponse(responseCode = "409", description = "Horario ocupado para el veterinario seleccionado")
    })
    @PostMapping
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN') and @ownershipSecurity.puedeAgendarCita(#mascotaId, authentication)")
    public ResponseEntity<EntityModel<Cita>> agendarCita(
            @Parameter(description = "ID de la mascota") @RequestParam Long mascotaId,
            @Parameter(description = "ID del veterinario") @RequestParam Long veterinarioId,
            @Parameter(description = "Fecha y hora en formato ISO-8601") @RequestParam String fechaHora,
            @Parameter(description = "Motivo de la consulta") @RequestParam String motivo) {
        LocalDateTime fechaHoraParsed = LocalDateTime.parse(fechaHora);
        Cita nuevaCita = citaService.agendarCita(mascotaId, veterinarioId, fechaHoraParsed, motivo);
        return ResponseEntity.ok(toModel(nuevaCita));
    }

    @Operation(
            summary = "Listar todas las citas",
            description = "Obtiene el listado completo de citas registradas. Perfiles permitidos: VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de citas con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado para rol CLIENTE")
    })
    @GetMapping
    @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarTodasLasCitas() {
        List<EntityModel<Cita>> citas = citaService.listarTodasLasCitas().stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                citas,
                linkTo(methodOn(CitaController.class).listarTodasLasCitas()).withSelfRel()
        ));
    }

    @Operation(
            summary = "Obtener cita por ID",
            description = "Consulta el detalle de una cita especifica. Perfiles permitidos: CLIENTE propietario, VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita encontrada con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre la cita solicitada"),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN') and @ownershipSecurity.puedeAccederCita(#id, authentication)")
    public ResponseEntity<EntityModel<Cita>> obtenerCitaPorId(@PathVariable Long id) {
        return citaService.obtenerCitaPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Actualizar estado de cita",
            description = "Actualiza el estado de una cita existente. Perfiles permitidos: VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Cita no encontrada o estado invalido"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado para rol CLIENTE")
    })
    @PutMapping("/{id}/estado")
    @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
    public ResponseEntity<EntityModel<Cita>> actualizarEstadoCita(
            @PathVariable Long id,
            @RequestParam String estado) {
        Cita citaActualizada = citaService.actualizarEstadoCita(id, estado);
        return ResponseEntity.ok(toModel(citaActualizada));
    }

    @Operation(
            summary = "Cancelar cita",
            description = "Marca una cita como cancelada conservando su registro. Perfiles permitidos: CLIENTE propietario, VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cita cancelada correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre la cita"),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN') and @ownershipSecurity.puedeAccederCita(#id, authentication)")
    public ResponseEntity<Void> cancelarCita(@PathVariable Long id) {
        citaService.cancelarCita(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Listar citas por mascota",
            description = "Obtiene las citas asociadas a una mascota. Perfiles permitidos: CLIENTE propietario, VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de citas de la mascota"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos para consultar la mascota")
    })
    @GetMapping("/mascota/{mascotaId}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN') and @ownershipSecurity.puedeConsultarMascota(#mascotaId, authentication)")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorMascota(@PathVariable Long mascotaId) {
        List<EntityModel<Cita>> citas = citaService.listarCitasPorMascota(mascotaId).stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                citas,
                linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withSelfRel(),
                linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota")
        ));
    }

    @Operation(
            summary = "Listar citas por veterinario",
            description = "Obtiene las citas asignadas a un veterinario. Perfiles permitidos: VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de citas del veterinario"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado para rol CLIENTE")
    })
    @GetMapping("/veterinario/{veterinarioId}")
    @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorVeterinario(@PathVariable Long veterinarioId) {
        List<EntityModel<Cita>> citas = citaService.listarCitasPorVeterinario(veterinarioId).stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                citas,
                linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(veterinarioId)).withSelfRel()
        ));
    }

    @Operation(
            summary = "Listar citas entre fechas",
            description = "Consulta citas dentro de un rango horario. Perfiles permitidos: VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de citas en el rango indicado"),
            @ApiResponse(responseCode = "400", description = "Formato de fecha invalido"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado para rol CLIENTE")
    })
    @GetMapping("/entre-fechas")
    @PreAuthorize("hasAnyAuthority('VETERINARIO', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasEntreFechas(
            @RequestParam String inicio,
            @RequestParam String fin) {
        LocalDateTime inicioParsed = LocalDateTime.parse(inicio);
        LocalDateTime finParsed = LocalDateTime.parse(fin);
        List<EntityModel<Cita>> citas = citaService.listarCitasEntreFechas(inicioParsed, finParsed).stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                citas,
                linkTo(methodOn(CitaController.class).listarCitasEntreFechas(inicio, fin)).withSelfRel()
        ));
    }

    private EntityModel<Cita> toModel(Cita cita) {
        EntityModel<Cita> model = EntityModel.of(
                cita,
                linkTo(methodOn(CitaController.class).obtenerCitaPorId(cita.getId())).withSelfRel(),
                linkTo(methodOn(CitaController.class).listarTodasLasCitas()).withRel("citas"),
                linkTo(methodOn(CitaController.class).cancelarCita(cita.getId())).withRel("cancelar")
        );
        if (cita.getMascota() != null && cita.getMascota().getId() != null) {
            Long mascotaId = cita.getMascota().getId();
            model.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota"));
            model.add(linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withRel("citas-mascota"));
            model.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId)).withRel("expedientes-mascota"));
        }
        return model;
    }
}
