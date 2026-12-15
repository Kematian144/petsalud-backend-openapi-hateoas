package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.UsuarioRegistroDto;
import com.petsalud.backendpetsalud.dto.UsuarioResponseDto;
import com.petsalud.backendpetsalud.dto.UsuarioUpdateDto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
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
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Registro y gestion de usuarios de la plataforma")
public class UsuarioController {

    @Autowired
    private UsuarioService usuarioService;

    @Operation(
            summary = "Registrar usuario",
            description = "Registro publico que asigna rol CLIENTE por defecto. Acceso publico."
    )
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario registrado correctamente con enlaces HATEOAS"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos o correo duplicado")
    })
    @PostMapping("/registro")
    public ResponseEntity<EntityModel<UsuarioResponseDto>> registrarUsuario(@Valid @RequestBody UsuarioRegistroDto dto) {
        Usuario usuario = Usuario.builder()
                .email(dto.getEmail())
                .password(dto.getPassword())
                .nombre(dto.getNombre())
                .apellido(dto.getApellido())
                .telefono(dto.getTelefono())
                .direccion(dto.getDireccion())
                .rol(Rol.CLIENTE)
                .build();
        Usuario nuevoUsuario = usuarioService.registrarUsuario(usuario);
        return ResponseEntity.ok(toModel(UsuarioResponseDto.fromEntity(nuevoUsuario)));
    }

    @Operation(
            summary = "Obtener usuario por ID",
            description = "Consulta perfil de usuario sin exponer contrasena. Perfiles permitidos: ADMIN, VETERINARIO o el propio CLIENTE."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre el usuario solicitado"),
            @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
    })
    @GetMapping("/{id}")
    @PreAuthorize("@ownershipSecurity.puedeConsultarUsuario(#id, authentication)")
    public ResponseEntity<EntityModel<UsuarioResponseDto>> obtenerUsuarioPorId(@PathVariable Long id) {
        return usuarioService.obtenerUsuarioPorId(id)
                .map(UsuarioResponseDto::fromEntity)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Actualizar usuario",
            description = "Actualiza datos de contacto del usuario. Perfiles permitidos: ADMIN o el propio usuario."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Sin permisos para modificar este usuario")
    })
    @PutMapping("/{id}")
    @PreAuthorize("@ownershipSecurity.esPropioUsuario(#id, authentication)")
    public ResponseEntity<EntityModel<UsuarioResponseDto>> actualizarUsuario(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioUpdateDto dto) {
        Usuario datos = Usuario.builder()
                .nombre(dto.getNombre())
                .apellido(dto.getApellido())
                .telefono(dto.getTelefono())
                .direccion(dto.getDireccion())
                .build();
        Usuario usuarioActualizado = usuarioService.actualizarUsuario(id, datos);
        return ResponseEntity.ok(toModel(UsuarioResponseDto.fromEntity(usuarioActualizado)));
    }

    @Operation(
            summary = "Eliminar usuario",
            description = "Elimina un usuario del sistema. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Usuario eliminado correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> eliminarUsuario(@PathVariable Long id) {
        usuarioService.eliminarUsuario(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Listar usuarios",
            description = "Obtiene el listado completo de usuarios. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de usuarios con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @GetMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<UsuarioResponseDto>>> listarUsuarios() {
        List<EntityModel<UsuarioResponseDto>> usuarios = usuarioService.listarUsuarios().stream()
                .map(UsuarioResponseDto::fromEntity)
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                usuarios,
                linkTo(methodOn(UsuarioController.class).listarUsuarios()).withSelfRel()
        ));
    }

    private EntityModel<UsuarioResponseDto> toModel(UsuarioResponseDto dto) {
        Long id = dto.getId();
        return EntityModel.of(
                dto,
                linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(id)).withSelfRel(),
                linkTo(methodOn(UsuarioController.class).listarUsuarios()).withRel("usuarios"),
                linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(id)).withRel("mascotas"),
                linkTo(methodOn(VentaController.class).listarVentasPorUsuario(id)).withRel("ventas"),
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(id)).withRel("recompensas"),
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(id)).withRel("notificaciones")
        );
    }
}
