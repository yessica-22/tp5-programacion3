package com.inventory.smart.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inventory.smart.dto.ProductoRequest;
import com.inventory.smart.dto.ProductoResponse;
import com.inventory.smart.exception.ResourceNotFoundException;
import com.inventory.smart.service.ProductoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests para {@link ProductoController} usando Spring MockMvc.
 * Se prueba la serialización JSON, validaciones @Valid y mapeo de rutas HTTP.
 */
@WebMvcTest(ProductoController.class)
class ProductoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductoService productoService;

    @Test
    void findById_ProductoExiste_Retorna200YJson() throws Exception {
        ProductoResponse mockResponse = new ProductoResponse(1L, "Mouse", "Gamer", 50.0, 10, "Periféricos");
        when(productoService.findById(1L)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/productos/1"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Mouse"));
    }

    @Test
    void findById_ProductoNoExiste_Retorna404() throws Exception {
        when(productoService.findById(99L)).thenThrow(new ResourceNotFoundException("Producto", 99L));

        mockMvc.perform(get("/api/productos/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void create_DatosValidos_Retorna201YLocation() throws Exception {
        ProductoRequest request = new ProductoRequest("Teclado", "Mecánico", 100.0, 5, 2L);
        ProductoResponse mockResponse = new ProductoResponse(2L, "Teclado", "Mecánico", 100.0, 5, "Accesorios");
        
        when(productoService.create(any(ProductoRequest.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/productos/2"))
                .andExpect(jsonPath("$.nombre").value("Teclado"));
    }

    @Test
    void create_DatosInvalidos_Retorna400BadRequest() throws Exception {
        // Request inválido: precio negativo y nombre vacío
        ProductoRequest request = new ProductoRequest("", "Desc", -10.0, 5, 2L);

        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findAll_SinParametros_RetornaLista200() throws Exception {
        when(productoService.findAll(null, null, null, null))
                .thenReturn(List.of(
                        new ProductoResponse(1L, "A", "Desc", 10.0, 1, "Cat"),
                        new ProductoResponse(2L, "B", "Desc", 20.0, 2, "Cat")
                ));

        mockMvc.perform(get("/api/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(2));
    }
}
