package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.service.RecompensaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@RequestMapping("/api/recompensas")
@Tag(name = "Recompensas", description = "Gestion de puntos de lealtad y beneficios")
public class RecompensaController {

    @Autowired
    private RecompensaService recompensaService;

    @Operation(
            summary = "Asignar recompensa",
            description = "Agrega puntos o beneficios a un usuario. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recompensa asignada correctamente con enlaces HATEOAS"),
            @ApiResponse(responseCode = "400", description = "Usuario no encontrado o datos invalidos"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @PostMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<EntityModel<Recompensa>> agregarRecompensa(
            @PathVariable Long usuarioId,
            @RequestBody Recompensa recompensa) {
        Recompensa nuevaRecompensa = recompensaService.agregarRecompensa(usuarioId, recompensa);
        return ResponseEntity.ok(toModel(nuevaRecompensa));
    }

    @Operation(
            summary = "Obtener recompensa por ID",
            description = "Consulta el detalle de una recompensa. Perfiles permitidos: CLIENTE propietario o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recompensa encontrada con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre la recompensa"),
            @ApiResponse(responseCode = "404", description = "Recompensa no encontrada")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'ADMIN') and @ownershipSecurity.esPropietarioRecompensa(#id, authentication)")
    public ResponseEntity<EntityModel<Recompensa>> obtenerRecompensaPorId(@PathVariable Long id) {
        return recompensaService.obtenerRecompensaPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Listar recompensas por usuario",
            description = "Lista las recompensas asociadas a un usuario. Perfiles permitidos: CLIENTE propietario o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de recompensas con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre el usuario indicado")
    })
    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'ADMIN') and @ownershipSecurity.esPropioUsuario(#usuarioId, authentication)")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarRecompensasPorUsuario(@PathVariable Long usuarioId) {
        List<EntityModel<Recompensa>> recompensas = recompensaService.listarRecompensasPorUsuario(usuarioId).stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                recompensas,
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId)).withSelfRel(),
                linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel("usuario")
        ));
    }

    @Operation(
            summary = "Eliminar recompensa",
            description = "Elimina un registro de recompensa. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Recompensa eliminada correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> eliminarRecompensa(@PathVariable Long id) {
        recompensaService.eliminarRecompensa(id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<Recompensa> toModel(Recompensa recompensa) {
        EntityModel<Recompensa> model = EntityModel.of(
                recompensa,
                linkTo(methodOn(RecompensaController.class).obtenerRecompensaPorId(recompensa.getId())).withSelfRel()
        );
        if (recompensa.getUsuario() != null && recompensa.getUsuario().getId() != null) {
            Long usuarioId = recompensa.getUsuario().getId();
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel("usuario"));
            model.add(linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId)).withRel("recompensas-usuario"));
            model.add(linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId)).withRel("ventas-usuario"));
        }
        return model;
    }
}
