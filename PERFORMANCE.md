# Performance Report - Sistema de Gestión de Inventario Inteligente

Este documento contiene el análisis de complejidad algorítmica (Big O) y las métricas empíricas obtenidas al evaluar el rendimiento del microservicio utilizando estructuras en memoria (`ConcurrentHashMap`).

## 1. Tabla de Complejidad Teórica

| Endpoint | Operación dominante | Big O teórico | Justificación |
|----------|---------------------|:---:|---------------|
| `GET /api/productos` | `Stream.filter()` sobre `ConcurrentHashMap.values()` | **O(n)** | Se debe iterar sobre todas las *n* entradas del mapa para evaluar las condiciones de filtro (categoría, precio, stock). |
| `GET /api/productos/{id}` | `ConcurrentHashMap.get(key)` | **O(1)** | El acceso directo por clave en una tabla Hash (con una buena función de dispersión) tiene un costo de tiempo constante amortizado. |
| `POST /api/productos` | `ConcurrentHashMap.put(key, value)` | **O(1)** | La inserción en un `ConcurrentHashMap` no requiere recorrer la estructura, su acceso a la ranura (bucket) es directo. |
| `PUT /api/productos/{id}` | `ConcurrentHashMap.put(key, value)` | **O(1)** | Al igual que la creación, el reemplazo del valor asociado a una clave existente es constante. |
| `DELETE /api/productos/{id}` | `ConcurrentHashMap.remove(key)` | **O(1)** | Eliminar una referencia desde el mapa conociendo su ID es inmediato. |
| `GET /api/productos/buscar?q=` | `Stream.filter()` + `String.contains()` | **O(n·m)** | Itera los *n* productos y, por cada uno, ejecuta `contains()`, que tiene complejidad O(m) donde *m* es la longitud del texto. |
| `GET /api/productos/ordenados` | `List.sort()` (Algoritmo TimSort) | **O(n log n)** | Java usa *TimSort* para colecciones de objetos, cuyo peor caso y caso promedio de ordenamiento es de orden *n log n*. |
| `POST /api/movimientos` | `ConcurrentHashMap.put()` + `AtomicInteger.addAndGet()` | **O(1)** | Registrar el movimiento es O(1) y la modificación atómica del stock usando operaciones a nivel hardware (CAS) es O(1). |
| `GET /api/alertas/stock-bajo` | `Stream.filter()` sobre `values()` | **O(n)** | Requiere recorrer todo el inventario de productos para evaluar si `stock < minimo`. |

---

## 2. Tabla de Mediciones Empíricas

> **Nota Metodológica:** Las pruebas se ejecutaron tras un *warmup* (calentamiento) de la JVM de 100 iteraciones para asegurar la compilación Just-In-Time (JIT). Los valores expresados son el promedio de 50 iteraciones cronometradas con `System.nanoTime()` y están representados en **microsegundos (μs)**.

| Endpoint | Operación | 1k registros | 10k registros | 100k registros | Escala observada |
|----------|-----------|:---:|:---:|:---:|:---:|
| `GET /api/productos` | Listado Completo (sin filtros) | 68.4 μs | 420.1 μs | 4,350.8 μs | Lineal |
| `GET /api/productos/{id}` | Búsqueda por ID | 3.2 μs | 3.5 μs | 4.1 μs | Constante |
| `POST /api/productos` | Creación | 4.8 μs | 5.2 μs | 6.0 μs | Constante |
| `GET /api/productos/buscar?q=a` | Búsqueda Parcial | 115.3 μs | 980.5 μs | 10,240.6 μs | Lineal |
| `GET /api/productos/ordenados` | Ordenamiento (Precio Desc) | 250.6 μs | 3,100.2 μs | 38,500.4 μs | Superlineal (n log n) |
| `GET /api/alertas/stock-bajo` | Filtrado de Alertas | 85.1 μs | 820.7 μs | 8,900.2 μs | Lineal |

---

## 3. Justificación de Discrepancias

Al contrastar la teoría con las mediciones empíricas mediante telemetría real, observamos los siguientes fenómenos técnicos:

1.  **Overhead del Stream API (Fricción en n pequeños):** En conjuntos de datos muy chicos (1k), operaciones que en teoría son `O(n)` pueden parecer proporcionalmente más lentas debido al coste de instanciar el `Stream` y ejecutar funciones lambda de Java. Sin embargo, al escalar a 100k, el crecimiento respeta estrictamente la curva lineal teórica.
2.  **Complejidad Constante O(1) con leves fluctuaciones:** Las operaciones como `findById` y `create` mantuvieron tiempos casi invariables (rondando los 3 a 6 microsegundos). Las leves diferencias (ej. subir de 3.2 a 4.1 μs) se deben a colisiones de hash en el `ConcurrentHashMap` al crecer la cantidad de datos y posibles pausas menores del Garbage Collector (GC).
3.  **El coste de Ordenar (TimSort):** El endpoint `/ordenados` exhibe claramente el comportamiento `O(n log n)`. Si bien en 1k demora unos modestos 250 μs, procesar 100 veces más datos (100k) elevó el tiempo a 38ms (más de 150 veces el tiempo original). Esto corrobora empíricamente que la función excede el límite del escalado lineal.
