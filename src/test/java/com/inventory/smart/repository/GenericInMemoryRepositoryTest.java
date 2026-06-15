package com.inventory.smart.repository;

import com.inventory.smart.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitarios para comprobar el correcto funcionamiento del {@link GenericInMemoryRepository}.
 * Se utiliza una implementación de prueba ("Dummy") para evaluar la lógica genérica.
 */
class GenericInMemoryRepositoryTest {

    // Clase de dominio ficticia (Dummy) para probar el repositorio
    static class DummyEntity {
        private final Long id;
        private final String name;

        public DummyEntity(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Long getId() { return id; }
        public String getName() { return name; }
    }

    // Implementación concreta del repositorio para las pruebas
    static class DummyRepository extends GenericInMemoryRepository<DummyEntity, Long> {
        @Override
        protected Long extractId(DummyEntity entity) {
            return entity.getId();
        }

        @Override
        protected DummyEntity withId(DummyEntity entity, Long id) {
            return new DummyEntity(id, entity.getName());
        }
    }

    private DummyRepository repository;

    @BeforeEach
    void setUp() {
        // Inicializa un repositorio limpio antes de cada test
        repository = new DummyRepository();
    }

    @Test
    void testSave_NuevaEntidad_DebeAsignarIdSecuencial() {
        DummyEntity entity1 = new DummyEntity(null, "Test 1");
        DummyEntity entity2 = new DummyEntity(null, "Test 2");

        DummyEntity saved1 = repository.save(entity1);
        DummyEntity saved2 = repository.save(entity2);

        assertNotNull(saved1.getId());
        assertNotNull(saved2.getId());
        assertEquals(1L, saved1.getId());
        assertEquals(2L, saved2.getId());
        assertEquals(2, repository.count());
    }

    @Test
    void testSave_EntidadExistente_DebeActualizar() {
        DummyEntity entity = new DummyEntity(1L, "Original");
        repository.save(entity);

        DummyEntity updated = new DummyEntity(1L, "Actualizado");
        repository.save(updated);

        Optional<DummyEntity> found = repository.findById(1L);
        assertTrue(found.isPresent());
        assertEquals("Actualizado", found.get().getName());
        assertEquals(1, repository.count());
    }

    @Test
    void testFindById_EntidadExistente_DebeRetornarEntidad() {
        DummyEntity entity = repository.save(new DummyEntity(null, "Test"));
        Optional<DummyEntity> found = repository.findById(entity.getId());

        assertTrue(found.isPresent());
        assertEquals(entity.getId(), found.get().getId());
    }

    @Test
    void testFindById_EntidadNoExistente_DebeRetornarEmpty() {
        Optional<DummyEntity> found = repository.findById(99L);
        assertTrue(found.isEmpty());
    }

    @Test
    void testFindAll_DebeRetornarTodasLasEntidades() {
        repository.save(new DummyEntity(null, "A"));
        repository.save(new DummyEntity(null, "B"));

        List<DummyEntity> all = repository.findAll();
        assertEquals(2, all.size());
    }

    @Test
    void testDeleteById_EntidadExistente_DebeEliminar() {
        DummyEntity saved = repository.save(new DummyEntity(null, "Para borrar"));
        assertTrue(repository.existsById(saved.getId()));

        repository.deleteById(saved.getId());

        assertFalse(repository.existsById(saved.getId()));
        assertEquals(0, repository.count());
    }

    @Test
    void testDeleteById_EntidadNoExistente_DebeLanzarExcepcion() {
        assertThrows(ResourceNotFoundException.class, () -> repository.deleteById(99L));
    }

    @Test
    void testExistsById_DebeRetornarTrueOFalseCorrectamente() {
        DummyEntity saved = repository.save(new DummyEntity(null, "Test"));
        
        assertTrue(repository.existsById(saved.getId()));
        assertFalse(repository.existsById(99L));
    }
}
