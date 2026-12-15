package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.service.NotificacionService;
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
@RequestMapping("/api/notificaciones")
@Tag(name = "Notificaciones", description = "Envio y consulta de notificaciones para usuarios")
public class NotificacionController {

    @Autowired
    private NotificacionService notificacionService;

    @Operation(
            summary = "Enviar notificacion",
            description = "Crea una notificacion dirigida a un usuario. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificacion enviada correctamente con enlaces HATEOAS"),
            @ApiResponse(responseCode = "400", description = "Usuario no encontrado"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @PostMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<EntityModel<Notificacion>> enviarNotificacion(
            @PathVariable Long usuarioId,
            @RequestBody Notificacion notificacion) {
        Notificacion nuevaNotificacion = notificacionService.enviarNotificacion(usuarioId, notificacion);
        return ResponseEntity.ok(toModel(nuevaNotificacion));
    }

    @Operation(
            summary = "Obtener notificacion por ID",
            description = "Consulta una notificacion especifica. Perfiles permitidos: CLIENTE propietario o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificacion encontrada con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre la notificacion"),
            @ApiResponse(responseCode = "404", description = "Notificacion no encontrada")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'ADMIN') and @ownershipSecurity.esPropietarioNotificacion(#id, authentication)")
    public ResponseEntity<EntityModel<Notificacion>> obtenerNotificacionPorId(@PathVariable Long id) {
        return notificacionService.obtenerNotificacionPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Listar notificaciones por usuario",
            description = "Lista las notificaciones de un usuario. Perfiles permitidos: CLIENTE propietario o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de notificaciones con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre el usuario")
    })
    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'ADMIN') and @ownershipSecurity.esPropioUsuario(#usuarioId, authentication)")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> listarNotificacionesPorUsuario(@PathVariable Long usuarioId) {
        List<EntityModel<Notificacion>> notificaciones = notificacionService.listarNotificacionesPorUsuario(usuarioId).stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                notificaciones,
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId)).withSelfRel(),
                linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId)).withRel("no-leidas")
        ));
    }

    @Operation(
            summary = "Listar notificaciones no leidas",
            description = "Lista las notificaciones pendientes de lectura de un usuario. Perfiles permitidos: CLIENTE propietario o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de notificaciones no leidas"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre el usuario")
    })
    @GetMapping("/usuario/{usuarioId}/no-leidas")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'ADMIN') and @ownershipSecurity.esPropioUsuario(#usuarioId, authentication)")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> listarNotificacionesNoLeidas(@PathVariable Long usuarioId) {
        List<EntityModel<Notificacion>> notificaciones = notificacionService.listarNotificacionesNoLeidas(usuarioId).stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                notificaciones,
                linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId)).withSelfRel(),
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId)).withRel("todas")
        ));
    }

    @Operation(
            summary = "Marcar notificacion como leida",
            description = "Actualiza el estado de lectura de una notificacion. Perfiles permitidos: CLIENTE propietario o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Notificacion marcada como leida"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre la notificacion")
    })
    @PutMapping("/{id}/leida")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'ADMIN') and @ownershipSecurity.esPropietarioNotificacion(#id, authentication)")
    public ResponseEntity<Void> marcarComoLeida(@PathVariable Long id) {
        notificacionService.marcarComoLeida(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Eliminar notificacion",
            description = "Elimina una notificacion del sistema. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Notificacion eliminada correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> eliminarNotificacion(@PathVariable Long id) {
        notificacionService.eliminarNotificacion(id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<Notificacion> toModel(Notificacion notificacion) {
        EntityModel<Notificacion> model = EntityModel.of(
                notificacion,
                linkTo(methodOn(NotificacionController.class).obtenerNotificacionPorId(notificacion.getId())).withSelfRel(),
                linkTo(methodOn(NotificacionController.class).marcarComoLeida(notificacion.getId())).withRel("marcar-leida")
        );
        if (notificacion.getUsuario() != null && notificacion.getUsuario().getId() != null) {
            Long usuarioId = notificacion.getUsuario().getId();
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel("usuario"));
            model.add(linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId)).withRel("notificaciones-usuario"));
            model.add(linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId)).withRel("no-leidas"));
        }
        return model;
    }
}
