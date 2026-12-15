package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VentaServiceImplTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private VentaServiceImpl ventaService;

    private Usuario cliente;
    private Producto alimento;
    private Producto collar;

    @BeforeEach
    void setUp() {
        cliente = Usuario.builder().id(1L).email("cliente@petsalud.cl").rol(Rol.CLIENTE).build();
        alimento = Producto.builder().id(10L).nombre("Alimento Premium").precio(new BigDecimal("15000")).stock(5).categoria("Alimentos").build();
        collar = Producto.builder().id(11L).nombre("Collar Antipulgas").precio(new BigDecimal("8500")).stock(2).categoria("Accesorios").build();
    }

    @Test
    @DisplayName("Debe realizar una venta calculando el total y descontando stock")
    void testRealizarVentaExitoso() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(List.of(10L, 11L))).thenReturn(List.of(alimento, collar));
        when(ventaRepository.save(any(Venta.class))).thenAnswer(inv -> {
            Venta v = inv.getArgument(0);
            v.setId(200L);
            return v;
        });

        Venta venta = ventaService.realizarVenta(1L, List.of(10L, 11L));

        assertNotNull(venta);
        assertEquals(200L, venta.getId());
        assertEquals(new BigDecimal("23500"), venta.getTotal());
        assertEquals(2, venta.getProductos().size());
        assertEquals(4, alimento.getStock());
        assertEquals(1, collar.getStock());
        verify(productoRepository, times(2)).save(any(Producto.class));
        verify(ventaRepository).save(any(Venta.class));
    }

    @Test
    @DisplayName("Debe fallar si no se envian productos en la venta")
    void testRealizarVentaListaVacia() {
        assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(1L, Collections.emptyList()));
        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe fallar si algun producto solicitado no existe")
    void testRealizarVentaProductoInexistente() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(List.of(10L, 999L))).thenReturn(List.of(alimento));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(1L, List.of(10L, 999L)));

        assertEquals("Algunos productos no fueron encontrados", ex.getMessage());
        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe lanzar conflicto si un producto no tiene stock disponible")
    void testRealizarVentaSinStock() {
        Producto sinStock = Producto.builder().id(12L).nombre("Medicamento X").precio(new BigDecimal("5000")).stock(0).build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(List.of(12L))).thenReturn(List.of(sinStock));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> ventaService.realizarVenta(1L, List.of(12L)));

        assertTrue(ex.getMessage().contains("no tiene stock disponible"));
        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe conservar stock de ambos productos si uno esta disponible y otro agotado")
    void testRealizarVentaInventarioMixtoNoDescuentaStock() {
        Producto agotado = Producto.builder()
                .id(13L)
                .nombre("Antiparasitario")
                .precio(new BigDecimal("9500"))
                .stock(0)
                .categoria("Farmacia")
                .build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(List.of(10L, 13L))).thenReturn(List.of(alimento, agotado));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> ventaService.realizarVenta(1L, List.of(10L, 13L)));

        assertTrue(ex.getMessage().contains("no tiene stock disponible"));
        assertEquals(5, alimento.getStock());
        assertEquals(0, agotado.getStock());
        verify(productoRepository, never()).save(any());
        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe consultar venta por ID y listar ventas por usuario y totales")
    void testConsultasDeVentas() {
        Venta v = Venta.builder().id(200L).usuario(cliente).total(new BigDecimal("15000")).build();
        when(ventaRepository.findById(200L)).thenReturn(Optional.of(v));
        when(ventaRepository.findByUsuarioId(1L)).thenReturn(List.of(v));
        when(ventaRepository.findAll()).thenReturn(List.of(v));

        assertTrue(ventaService.obtenerVentaPorId(200L).isPresent());
        assertEquals(1, ventaService.listarVentasPorUsuario(1L).size());
        assertEquals(1, ventaService.listarTodasLasVentas().size());
    }
}
