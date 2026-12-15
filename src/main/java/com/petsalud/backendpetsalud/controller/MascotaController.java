package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.MascotaRequestDto;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.service.MascotaService;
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
@RequestMapping("/api/mascotas")
@Tag(name = "Mascotas", description = "Registro consulta y actualizacion de mascotas")
public class MascotaController {

    @Autowired
    private MascotaService mascotaService;

    @Operation(
            summary = "Registrar mascota",
            description = "Asocia una nueva mascota a un propietario. Perfiles permitidos: CLIENTE propietario o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota registrada correctamente con enlaces HATEOAS"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos o propietario no encontrado"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos para registrar en la cuenta indicada")
    })
    @PostMapping("/propietario/{propietarioId}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'ADMIN') and @ownershipSecurity.esPropioUsuario(#propietarioId, authentication)")
    public ResponseEntity<EntityModel<Mascota>> registrarMascota(
            @PathVariable Long propietarioId,
            @Valid @RequestBody MascotaRequestDto dto) {
        Mascota mascota = Mascota.builder()
                .nombre(dto.getNombre())
                .especie(dto.getEspecie())
                .raza(dto.getRaza())
                .fechaNacimiento(dto.getFechaNacimiento())
                .sexo(dto.getSexo())
                .build();
        Mascota nuevaMascota = mascotaService.registrarMascota(mascota, propietarioId);
        return ResponseEntity.ok(toModel(nuevaMascota));
    }

    @Operation(
            summary = "Obtener mascota por ID",
            description = "Consulta la ficha de una mascota. Perfiles permitidos: CLIENTE propietario, VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota encontrada con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos para consultar la mascota"),
            @ApiResponse(responseCode = "404", description = "Mascota no encontrada")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN') and @ownershipSecurity.puedeConsultarMascota(#id, authentication)")
    public ResponseEntity<EntityModel<Mascota>> obtenerMascotaPorId(@PathVariable Long id) {
        return mascotaService.obtenerMascotaPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Actualizar mascota",
            description = "Actualiza datos de la mascota manteniendo su propietario. Perfiles permitidos: CLIENTE propietario o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota actualizada correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre la mascota")
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'ADMIN') and @ownershipSecurity.esPropietarioMascota(#id, authentication)")
    public ResponseEntity<EntityModel<Mascota>> actualizarMascota(
            @PathVariable Long id,
            @Valid @RequestBody MascotaRequestDto dto) {
        Mascota datos = Mascota.builder()
                .nombre(dto.getNombre())
                .especie(dto.getEspecie())
                .raza(dto.getRaza())
                .fechaNacimiento(dto.getFechaNacimiento())
                .sexo(dto.getSexo())
                .build();
        Mascota mascotaActualizada = mascotaService.actualizarMascota(id, datos);
        return ResponseEntity.ok(toModel(mascotaActualizada));
    }

    @Operation(
            summary = "Eliminar mascota",
            description = "Elimina una mascota del sistema. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mascota eliminada correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> eliminarMascota(@PathVariable Long id) {
        mascotaService.eliminarMascota(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Listar mascotas por propietario",
            description = "Lista las mascotas registradas de un cliente. Perfiles permitidos: CLIENTE propietario, VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de mascotas con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre el propietario indicado")
    })
    @GetMapping("/propietario/{propietarioId}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN') and @ownershipSecurity.puedeConsultarPorPropietario(#propietarioId, authentication)")
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarMascotasPorPropietario(@PathVariable Long propietarioId) {
        List<EntityModel<Mascota>> mascotas = mascotaService.listarMascotasPorPropietario(propietarioId).stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                mascotas,
                linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId)).withSelfRel(),
                linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(propietarioId)).withRel("propietario")
        ));
    }

    private EntityModel<Mascota> toModel(Mascota mascota) {
        EntityModel<Mascota> model = EntityModel.of(
                mascota,
                linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascota.getId())).withSelfRel(),
                linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascota.getId())).withRel("citas"),
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascota.getId())).withRel("expedientes")
        );
        if (mascota.getPropietario() != null && mascota.getPropietario().getId() != null) {
            Long propietarioId = mascota.getPropietario().getId();
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(propietarioId)).withRel("propietario"));
            model.add(linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId)).withRel("mascotas-propietario"));
        }
        return model;
    }
}
