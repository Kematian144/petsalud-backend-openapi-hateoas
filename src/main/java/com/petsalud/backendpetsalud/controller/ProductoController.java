package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.service.ProductoService;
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
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Administracion y consulta del catalogo de productos")
public class ProductoController {

    @Autowired
    private ProductoService productoService;

    @Operation(
            summary = "Agregar producto",
            description = "Crea un nuevo producto en el inventario. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto creado correctamente con enlaces HATEOAS"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @PostMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<EntityModel<Producto>> agregarProducto(@RequestBody Producto producto) {
        Producto nuevoProducto = productoService.agregarProducto(producto);
        return ResponseEntity.ok(toModel(nuevoProducto));
    }

    @Operation(
            summary = "Obtener producto por ID",
            description = "Consulta el detalle de un producto. Perfiles permitidos: CLIENTE, VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN')")
    public ResponseEntity<EntityModel<Producto>> obtenerProductoPorId(@PathVariable Long id) {
        return productoService.obtenerProductoPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Actualizar producto",
            description = "Modifica datos o stock de un producto. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Producto no encontrado o datos invalidos"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<EntityModel<Producto>> actualizarProducto(
            @PathVariable Long id,
            @RequestBody Producto producto) {
        Producto productoActualizado = productoService.actualizarProducto(id, producto);
        return ResponseEntity.ok(toModel(productoActualizado));
    }

    @Operation(
            summary = "Eliminar producto",
            description = "Elimina un producto del catalogo. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> eliminarProducto(@PathVariable Long id) {
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Listar productos",
            description = "Obtiene todos los productos del catalogo. Perfiles permitidos: CLIENTE, VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de productos con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado")
    })
    @GetMapping
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductos() {
        List<EntityModel<Producto>> productos = productoService.listarProductos().stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                productos,
                linkTo(methodOn(ProductoController.class).listarProductos()).withSelfRel()
        ));
    }

    @Operation(
            summary = "Listar productos por categoria",
            description = "Filtra el catalogo por categoria. Perfiles permitidos: CLIENTE, VETERINARIO o ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado filtrado con enlaces HATEOAS"),
            @ApiResponse(responseCode = "401", description = "No autenticado")
    })
    @GetMapping("/categoria")
    @PreAuthorize("hasAnyAuthority('CLIENTE', 'VETERINARIO', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosPorCategoria(@RequestParam String categoria) {
        List<EntityModel<Producto>> productos = productoService.listarProductosPorCategoria(categoria).stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                productos,
                linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(categoria)).withSelfRel(),
                linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos")
        ));
    }

    @Operation(
            summary = "Listar productos con stock bajo",
            description = "Consulta productos cuyo stock es menor o igual al umbral indicado. Perfil permitido: ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de productos con bajo stock"),
            @ApiResponse(responseCode = "401", description = "No autenticado"),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para ADMIN")
    })
    @GetMapping("/stock-bajo")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosConStockBajo(@RequestParam Integer cantidad) {
        List<EntityModel<Producto>> productos = productoService.listarProductosConStockBajo(cantidad).stream()
                .map(this::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(
                productos,
                linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(cantidad)).withSelfRel(),
                linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos")
        ));
    }

    private EntityModel<Producto> toModel(Producto producto) {
        EntityModel<Producto> model = EntityModel.of(
                producto,
                linkTo(methodOn(ProductoController.class).obtenerProductoPorId(producto.getId())).withSelfRel(),
                linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos")
        );
        if (producto.getCategoria() != null && !producto.getCategoria().isBlank()) {
            model.add(linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(producto.getCategoria())).withRel("por-categoria"));
        }
        return model;
    }
}
