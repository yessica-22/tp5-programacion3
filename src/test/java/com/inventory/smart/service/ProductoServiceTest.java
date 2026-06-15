package com.inventory.smart.service;

import com.inventory.smart.dto.ProductoRequest;
import com.inventory.smart.dto.ProductoResponse;
import com.inventory.smart.exception.ResourceNotFoundException;
import com.inventory.smart.model.Categoria;
import com.inventory.smart.model.Producto;
import com.inventory.smart.repository.CategoriaRepository;
import com.inventory.smart.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios para {@link ProductoServiceImpl} usando Mockito.
 * Se aíslan las dependencias (Repositorios) para probar únicamente la lógica de negocio.
 */
@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private ProductoServiceImpl productoService;

    private Producto productoPrueba;
    private Categoria categoriaPrueba;

    @BeforeEach
    void setUp() {
        categoriaPrueba = new Categoria(1L, "Electrónica", "Cosas con cables");
        productoPrueba = new Producto(100L, "Notebook", "Laptop", 1500.0, 10, 1L);
    }

    @Test
    void create_CategoriaExiste_DebeCrearYRetornarResponse() {
        // Arrange
        ProductoRequest request = new ProductoRequest("Notebook", "Laptop", 1500.0, 10, 1L);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaPrueba));
        when(productoRepository.save(any(Producto.class))).thenReturn(productoPrueba);

        // Act
        ProductoResponse response = productoService.create(request);

        // Assert
        assertNotNull(response);
        assertEquals("Notebook", response.nombre());
        assertEquals("Electrónica", response.categoriaNombre());
        verify(categoriaRepository, times(1)).findById(1L);
        verify(productoRepository, times(1)).save(any(Producto.class));
    }

    @Test
    void create_CategoriaNoExiste_DebeLanzarExcepcion() {
        // Arrange
        ProductoRequest request = new ProductoRequest("Notebook", "Laptop", 1500.0, 10, 99L);
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> productoService.create(request));
        verify(productoRepository, never()).save(any(Producto.class));
    }

    @Test
    void findById_ProductoExiste_DebeRetornarResponse() {
        // Arrange
        when(productoRepository.findById(100L)).thenReturn(Optional.of(productoPrueba));
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaPrueba));

        // Act
        ProductoResponse response = productoService.findById(100L);

        // Assert
        assertNotNull(response);
        assertEquals(100L, response.id());
        assertEquals("Notebook", response.nombre());
        assertEquals("Electrónica", response.categoriaNombre());
    }

    @Test
    void findById_ProductoNoExiste_DebeLanzarExcepcion() {
        // Arrange
        when(productoRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> productoService.findById(999L));
    }

    @Test
    void delete_ProductoExiste_DebeEliminarlo() {
        // Arrange
        when(productoRepository.existsById(100L)).thenReturn(true);

        // Act
        productoService.delete(100L);

        // Assert
        verify(productoRepository, times(1)).deleteById(100L);
    }

    @Test
    void findAll_SinFiltros_DebeRetornarTodos() {
        // Arrange
        when(productoRepository.findAll()).thenReturn(List.of(productoPrueba));
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaPrueba));

        // Act
        List<ProductoResponse> result = productoService.findAll(null, null, null, null);

        // Assert
        assertEquals(1, result.size());
        assertEquals("Notebook", result.get(0).nombre());
    }

    @Test
    void findAll_FiltroPrecioMinimo_DebeFiltrarCorrectamente() {
        // Arrange
        Producto prodCaro = new Producto(101L, "Caro", "Desc", 5000.0, 5, 1L);
        when(productoRepository.findAll()).thenReturn(List.of(productoPrueba, prodCaro));
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoriaPrueba));

        // Act: pedir productos que salgan más de 2000
        List<ProductoResponse> result = productoService.findAll(null, 2000.0, null, null);

        // Assert
        assertEquals(1, result.size());
        assertEquals("Caro", result.get(0).nombre());
    }
}
