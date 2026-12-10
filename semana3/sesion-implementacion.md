# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `14a451f3-7af7-4328-a02a-8882cb39cfb4`  
> - **Started:** 10/12/2026, 2:53:53 p.m.  
> - **Duration:** 4m 29s  
> - **Exported:** 10/12/2026, 2:58:23 p.m.  

---

<sub>4s</sub>

### User

/crear-endpoint-taskflow Implementa la especificación specs/progress.md. Síguela al pie de la letra: archivos, nombres, reglas y tests. Al terminar corre mvn -q test.

---

<sub>6s</sub>

### `skill`

**crear-endpoint-taskflow**

<details>
<summary>Arguments</summary>

```json
{
  "skill": "crear-endpoint-taskflow"
}
```

</details>

```
Skill "crear-endpoint-taskflow" loaded successfully. Follow the instructions in the skill context.

[cost: 1% used · $0.30 left]
```


---

<sub>9s</sub>

### Copilot

Voy a leer la especificación, las plantillas y las piezas vecinas de proyectos antes de implementar, respetando el alcance de archivos indicado.

---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\specs\\progress.md.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\specs\progress.md`

<details>
<summary>78 lines</summary>

````
# Especificación — `GET /reports/progress`

## Qué

Un reporte con el avance de **cada** proyecto: cuántas tareas tiene, cuántas están terminadas y qué
porcentaje representan. Sirve para una pantalla de «cómo vamos» sin pedir las tareas proyecto por
proyecto.

```
GET /reports/progress
Authorization: Bearer <token>
```

## Respuesta 200

```json
[
  { "projectId": 1, "projectName": "Plataforma TaskFlow", "totalTasks": 5, "doneTasks": 1, "percentDone": 20.0 },
  { "projectId": 2, "projectName": "App Móvil",           "totalTasks": 4, "doneTasks": 1, "percentDone": 25.0 },
  { "projectId": 3, "projectName": "Migración Legacy",    "totalTasks": 0, "doneTasks": 0, "percentDone": 0.0 }
]
```

| Campo | Tipo | Qué es |
|---|---|---|
| `projectId` | número | el `id` del proyecto |
| `projectName` | texto | el `name` del proyecto |
| `totalTasks` | número | cuántas tareas tiene el proyecto |
| `doneTasks` | número | cuántas de esas están en `DONE` |
| `percentDone` | número decimal | `doneTasks` entre `totalTasks`, por 100, redondeado a **un decimal** |

## Reglas

1. Aparecen **todos** los proyectos, también los que no tienen tareas.
2. Proyecto sin tareas: `totalTasks` 0, `doneTasks` 0 y `percentDone` **`0.0`**. Nunca `NaN` ni un
   error por dividir entre cero.
3. El porcentaje se calcula en decimal **antes** de dividir (`doneTasks * 100.0 / totalTasks`) y se
   redondea a un decimal: 1 de 3 → `33.3`; 2 de 3 → `66.7`; 1 de 8 → `12.5`. Es la trampa `long/long`
   que ya documenta `ReportService.porcentajeCompletadas()`: con división entera, 1 de 4 da `0`.
4. Orden: por `projectId` ascendente, aunque el repositorio los devuelva en otro orden.
5. Seguridad: cualquier usuario autenticado puede pedirlo (sin token → `401`). No cambies
   `SecurityConfig`.

## Dónde

- DTO de salida nuevo en `com.taskflow.dto`:
  `public record ProjectProgressResponse(Long projectId, String projectName, long totalTasks, long doneTasks, double percentDone)`,
  con su Javadoc.
- Mapper: método nuevo `public static ProjectProgressResponse aProgreso(Project proyecto, long totalTasks, long doneTasks, double percentDone)`
  en `ProjectMapper`.
- Método nuevo en `ProjectService`: `public List<ProjectProgressResponse> progresoPorProyecto()`.
  `ProjectService` ya tiene los dos repositorios que hacen falta (`projectRepository` y
  `taskRepository`): usa `projectRepository.findAll()` y `taskRepository.findByProjectId(Long)`.
  **No agregues métodos a los repositorios.** La cuenta y el redondeo van aquí, no en el controller.
- Controller **nuevo** `ReportController` en `com.taskflow.controller`, con
  `@Tag(name = "Reports", description = …)`, `@GetMapping("/reports/progress")` y `@Operation` en
  español. Recibe `ProjectService` por constructor. Es un controller nuevo, así que ningún slice test
  existente lo conoce y no rompe nada.

## Tests que deben existir al terminar

Los dos en **clases nuevas**:

- **Unit** `src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java`, con `@Mock` de
  `ProjectRepository`, `TaskRepository` y `UserRepository` (los tres del constructor de
  `ProjectService`) e `@InjectMocks ProjectService`. Un caso con tres proyectos que el mock devuelve
  en orden `3, 1, 2`:
  - el 1 con 5 tareas y 1 `DONE` → `20.0`;
  - el 2 con 3 tareas y 1 `DONE` → `33.3` (prueba el redondeo);
  - el 3 sin tareas → `0.0`;
  - y la lista sale en orden `1, 2, 3`.
- **Slice** `src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java`, con
  `@WebMvcTest(ReportController.class)`, `@AutoConfigureMockMvc(addFilters = false)` y `@MockitoBean`
  de `ProjectService` y `JwtAuthenticationFilter`. Caso: `200` y cada campo del JSON de los dos
  primeros elementos que devuelve el mock (`$[0].projectId`, `$[0].percentDone`, `$[1].totalTasks`…).

## Resultado esperado con la semilla

Con la app recién arrancada con el perfil `h2` y el token de `ana`:

| Petición | Resultado |
|---|---|
| `GET /reports/progress` | `200` con los tres objetos del ejemplo de arriba, en ese orden |
| `PATCH /tasks/1/status` con `{"status": "DONE"}` y luego `GET /reports/progress` | el proyecto 1 pasa a `doneTasks` 2 y `percentDone` `40.0` (la tarea 1 tiene responsable, así que el PATCH responde 200) |
| `GET /reports/progress` sin token | `401` |

## Restricciones para el agente

- No modifiques, borres ni desactives ningún test existente.
- No toques archivos fuera de `ProjectProgressResponse.java` (nuevo), `ProjectMapper.java`,
  `ProjectService.java`, `ReportController.java` (nuevo) y las dos clases de test nuevas.
- Al terminar, `mvn -q test` tiene que pasar completo.

El pull request del proyecto final lleva además `semana3/`, `.github/skills/verificar-taskflow/casos-progress.ps1`
y una línea nueva en `verificar.ps1`. Esos archivos los agregas tú en el proceso (PF-2 a PF-7 de la guía),
no el agente: no cuentan contra esta restricción.


[cost: 1% used · $0.30 left]
````

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\.github\\skills\\crear-endpoint-taskflow\\plantillas.md.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\.github\skills\crear-endpoint-taskflow\plantillas.md`

<details>
<summary>168 lines</summary>

````
# Plantillas de la skill `crear-endpoint-taskflow`

> **Ejemplo, no el endpoint que te piden.** Todo este archivo implementa un endpoint inventado,
> `GET /projects/{id}/carga`, que cuenta cuántas tareas de un proyecto tienen responsable y cuántas
> no. Úsalo para copiar la **forma** (anotaciones, imports, nombres, estructura de los tests), no el
> contenido. El código de este archivo compila y sus tests pasan contra `taskflow-api` (verificado
> con Spring Boot 3.5.3).

Respuesta del ejemplo:

```json
{"projectId":1,"conResponsable":4,"sinResponsable":1}
```

## 1. DTO de salida — `src/main/java/com/taskflow/dto/CargaProyectoResponse.java`

```java
package com.taskflow.dto;

/**
 * CargaProyectoResponse — contrato de salida de GET /projects/{id}/carga.
 * Un record: Jackson lo serializa por sus componentes, en este orden.
 */
public record CargaProyectoResponse(
        Long projectId,
        long conResponsable,
        long sinResponsable
) {
}
```

## 2. Mapper — método nuevo en `src/main/java/com/taskflow/mapper/ProjectMapper.java`

```java
    /** Conteos ya calculados por el service -> DTO de salida de GET /projects/{id}/carga. */
    public static CargaProyectoResponse aCarga(Long projectId, long conResponsable, long sinResponsable) {
        return new CargaProyectoResponse(projectId, conResponsable, sinResponsable);
    }
```

(y el import `com.taskflow.dto.CargaProyectoResponse` arriba del archivo).

## 3. Service — método nuevo en `src/main/java/com/taskflow/service/ProjectService.java`

`ProjectService` ya tiene `taskRepository`: no hace falta inyectar nada nuevo. Recibe el proyecto ya
encontrado (el 404 lo resuelve el controller, como en `GET /projects/{id}/tasks`).

```java
    /**
     * Carga de un proyecto: cuántas de sus tareas tienen responsable y cuántas no.
     * Reutiliza ReportService.SIN_ASIGNAR (no reescribe la regla).
     */
    public CargaProyectoResponse carga(Project proyecto) {
        List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
        long sinResponsable = tareas.stream().filter(ReportService.SIN_ASIGNAR).count();
        return ProjectMapper.aCarga(proyecto.getId(), tareas.size() - sinResponsable, sinResponsable);
    }
```

(imports: `com.taskflow.dto.CargaProyectoResponse`, `com.taskflow.mapper.ProjectMapper`).

## 4. Controller — método nuevo en `src/main/java/com/taskflow/controller/ProjectController.java`

```java
    /** GET /projects/{id}/carga — 200 con los conteos; 404 uniforme si el proyecto no existe. */
    @Operation(summary = "Carga de un proyecto",
            description = "Cuántas tareas del proyecto tienen responsable y cuántas no. 404 si el proyecto no existe.")
    @GetMapping("/projects/{id}/carga")
    public CargaProyectoResponse getCarga(@PathVariable("id") Long id) {
        Project proyecto = projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        return projectService.carga(proyecto);
    }
```

(import: `com.taskflow.dto.CargaProyectoResponse`; `Project` y `ProjectNotFoundException` ya están importados).

## 5. Test unitario (clase nueva) — `src/test/java/com/taskflow/unit/CargaProyectoServiceTest.java`

```java
package com.taskflow.unit;

import com.taskflow.dto.CargaProyectoResponse;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/** Unit de ProjectService.carga: sin Spring, repositorios mockeados, tareas reales. */
@ExtendWith(MockitoExtension.class)
class CargaProyectoServiceTest {

    // Un @Mock por CADA dependencia del constructor de ProjectService.
    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService service;

    private final Project proyecto = new Project(1L, "Plataforma", "d", 1L, null);

    @Test
    void carga_cuentaConYSinResponsable() throws TaskValidationException {
        when(taskRepository.findByProjectId(1L)).thenReturn(List.of(
                tarea(1L, 1L), tarea(2L, null), tarea(3L, 2L)));

        // 3 tareas y solo la 2 sin responsable -> 2 con, 1 sin (contado a mano, no copiado del código)
        assertEquals(new CargaProyectoResponse(1L, 2, 1), service.carga(proyecto));
    }

    @Test
    void carga_proyectoSinTareas_todoEnCero() {
        when(taskRepository.findByProjectId(1L)).thenReturn(List.of());

        assertEquals(new CargaProyectoResponse(1L, 0, 0), service.carga(proyecto));
    }

    private Task tarea(Long id, Long assigneeId) throws TaskValidationException {
        return new Task(id, "Tarea " + id, "d", TaskStatus.TODO, Priority.MED, 1L, assigneeId, null);
    }
}
```

## 6. Test slice (clase nueva) — `src/test/java/com/taskflow/slice/CargaProyectoControllerTest.java`

```java
package com.taskflow.slice;

import com.taskflow.controller.ProjectController;
import com.taskflow.dto.CargaProyectoResponse;
import com.taskflow.model.Project;
import com.taskflow.security.JwtAuthenticationFilter;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Slice web de GET /projects/{id}/carga: solo la capa HTTP; la lógica se prueba en el unit. */
@WebMvcTest(ProjectController.class)
@AutoConfigureMockMvc(addFilters = false)   // la seguridad se prueba en integration/, no aquí
class CargaProyectoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    // Sin este mock el slice intenta crear el filtro JWT real y falla por JwtService.
    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void getCarga_existente_devuelve200ConCadaCampo() throws Exception {
        when(projectService.buscarPorId(1L)).thenReturn(Optional.of(new Project(1L, "Plataforma", "d", 1L, null)));
        when(projectService.carga(any(Project.class))).thenReturn(new CargaProyectoResponse(1L, 4, 1));

        mockMvc.perform(get("/projects/1/carga"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(1))
                .andExpect(jsonPath("$.conResponsable").value(4))
                .andExpect(jsonPath("$.sinResponsable").value(1));
    }

    @Test
    void getCarga_proyectoInexistente_devuelve404() throws Exception {
        when(projectService.buscarPorId(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/projects/99/carga"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
```

## 7. Comprobar

```powershell
mvn -q test
```

Termina sin líneas `[ERROR]` y con código de salida 0. `git status --porcelain src/test` muestra solo
líneas que empiezan por `??` (archivos nuevos): ningún test existente cambió.


[cost: 1% used · $0.30 left]
````

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\controller\\ProjectController.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\controller\ProjectController.java`

<details>
<summary>134 lines</summary>

```
package com.taskflow.controller;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectResponse;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.dto.TaskResponse;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.mapper.ProjectMapper;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * ProjectController — la puerta HTTP de los proyectos: CRUD completo, en DTOs
 * (ProjectRequest / ProjectResponse); las tareas de un proyecto salen como TaskResponse.
 *
 * Repetición deliberada del patrón de TaskController: mismos gestos (201 + Location, @Valid, 404 vía
 * orElseThrow -> advice). Con el lado Project queda completa la tabla de endpoints de la API (menos /auth/*).
 */
@RestController
@Tag(name = "Projects", description = "CRUD de proyectos y sus tareas. Borrar un proyecto arrastra sus tareas (cascada).")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    /** GET /projects — todos los proyectos como ProjectResponse. */
    @Operation(summary = "Lista todos los proyectos",
            description = "Devuelve todos los proyectos como ProjectResponse (lista vacía si no hay ninguno).")
    @GetMapping("/projects")
    public List<ProjectResponse> getProjects() {
        return projectService.listar().stream()
                .map(ProjectMapper::aResponse)
                .toList();
    }

    /** GET /projects/{id} — 200 con ProjectResponse; 404 uniforme si no existe. */
    @Operation(summary = "Obtiene un proyecto por id",
            description = "200 con el ProjectResponse; 404 uniforme si el id no existe.")
    @GetMapping("/projects/{id}")
    public ProjectResponse getProject(@PathVariable("id") Long id) {
        Project proyecto = projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        return ProjectMapper.aResponse(proyecto);
    }

    /**
     * GET /projects/{id}/tasks — las tareas de un proyecto como TaskResponse. Distinción clave:
     * proyecto inexistente -> 404 (orElseThrow); proyecto sin tareas -> 200 con []. El filtro
     * ?status= es opcional (mismo enum que /tasks). Delega en ProjectService.tareasDe.
     */
    @Operation(summary = "Lista las tareas de un proyecto",
            description = "Tareas del proyecto como TaskResponse; 404 si el proyecto no existe, 200 con [] si no tiene tareas. Filtro opcional ?status=.")
    @GetMapping("/projects/{id}/tasks")
    public List<TaskResponse> getTareasDeProyecto(
            @PathVariable("id") Long id,
            @RequestParam(name = "status", required = false) TaskStatus status) {   // status: opcional
        projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        List<Task> tareas = projectService.tareasDe(id);
        if (status != null) {                          // filtro opcional por estado
            tareas = tareas.stream().filter(t -> t.getStatus() == status).toList();
        }
        return tareas.stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /projects/{id}/summary — resumen de tareas; 404 uniforme si no existe el proyecto. */
    @Operation(summary = "Resume las tareas de un proyecto",
            description = "Devuelve el total, el conteo por estado y las tareas vencidas; 404 si el proyecto no existe.")
    @GetMapping("/projects/{id}/summary")
    public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
        Project proyecto = projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        return projectService.resumen(proyecto);
    }

    /**
     * POST /projects — 201 + Location a /projects/{id}. @Valid dispara Bean Validation (400 si falla).
     * El owner sale del JWT — el Authentication (inyectado por Spring Security) trae el username
     * del token; el service lo resuelve a ownerId. El dueño es QUIEN crea, no una constante.
     */
    @Operation(summary = "Crea un proyecto",
            description = "El owner se toma del usuario autenticado (el username del JWT).")
    @PostMapping("/projects")
    public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody ProjectRequest request,
                                                         Authentication authentication) {
        Project creado = projectService.crear(request, authentication.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/projects/{id}")
                .buildAndExpand(creado.getId())
                .toUri();
        return ResponseEntity.created(location).body(ProjectMapper.aResponse(creado));
    }

    /** PUT /projects/{id} — reemplazo COMPLETO. 200 con ProjectResponse; 404 si no existe. */
    @Operation(summary = "Reemplaza un proyecto",
            description = "Conserva id, owner y createdAt; name y description vienen del cuerpo.")
    @PutMapping("/projects/{id}")
    public ProjectResponse updateProject(@PathVariable("id") Long id,
                                         @Valid @RequestBody ProjectRequest request) {
        Project actualizado = projectService.reemplazar(id, request);
        return ProjectMapper.aResponse(actualizado);
    }

    /**
     * DELETE /projects/{id} — 204 No Content; 404 si no existe. Borra en cascada las tareas del
     * proyecto (regla "no Task sin Project").
     *
     * La regla de negocio, aplicada: @PreAuthorize se evalúa ANTES del método: pasa si el
     * usuario es ADMIN o es el owner del proyecto (bean @projectSecurity, data-driven). Un USER que no
     * es owner -> 403 (la API SÍ sabe quién es, por eso 403 y no 401). Proyecto inexistente ->
     * esOwner devuelve true a propósito para que hable el 404 del servicio.
     */
    @Operation(summary = "Borra un proyecto y sus tareas",
            description = "Solo ADMIN o el owner. Un USER no-owner recibe 403.")
    @PreAuthorize("hasRole('ADMIN') or @projectSecurity.esOwner(#id, authentication.name)")
    @DeleteMapping("/projects/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable("id") Long id) {
        projectService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\service\\ProjectService.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\service\ProjectService.java`

<details>
<summary>111 lines</summary>

```
package com.taskflow.service;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.mapper.ProjectMapper;
import com.taskflow.model.User;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * ProjectService — la capa de negocio del lado Project. Cero HTTP aquí (el "no existe" se traduce con
 * orElseThrow -> ProjectNotFoundException; el advice le pone el 404).
 *
 * Dos decisiones que se ven aquí:
 *   - Project guarda un ownerId (Long), no un objeto User, así que 'crear' y 'reemplazar' manejan
 *     ese Long. 'crear' construye con id null y la BD asigna el id (IDENTITY).
 *   - 'tareasDe' usa la derived query taskRepository.findByProjectId(id) en vez de filtrar findAll()
 *     con un stream: el filtro lo hace la BD.
 */
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;   // para resolver el owner desde el username del JWT

    public ProjectService(ProjectRepository projectRepository, TaskRepository taskRepository,
                          UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    /** Todos los proyectos. */
    public List<Project> listar() {
        return projectRepository.findAll();
    }

    /** Un proyecto por id (el Optional sube tal cual: el controller decide 404 vs 200). */
    public Optional<Project> buscarPorId(Long id) {
        return projectRepository.findById(id);
    }

    /**
     * Las tareas de un proyecto, con la derived query taskRepository.findByProjectId(projectId):
     * el WHERE project_id = ? lo hace
     * la BD (viajan solo las filas del proyecto). "no existe el proyecto" (404) lo decide el
     * controller con buscarPorId; ESTE método, si el proyecto existe pero no tiene tareas, devuelve
     * [] (-> 200 con []). No son lo mismo.
     */
    public List<Task> tareasDe(Long projectId) {
        return taskRepository.findByProjectId(projectId);
    }

    /** Resume el total de tareas, sus estados y cuántas están vencidas según el dominio. */
    public ProjectSummaryResponse resumen(Project proyecto) {
        List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
        for (TaskStatus estado : TaskStatus.values()) {
            porEstado.put(estado, 0L);
        }
        for (Task tarea : tareas) {
            porEstado.merge(tarea.getStatus(), 1L, Long::sum);
        }
        long vencidas = tareas.stream().filter(Task::estaVencida).count();
        return ProjectMapper.aResumen(proyecto.getId(), proyecto.getName(), tareas.size(),
                porEstado, vencidas);
    }

    /**
     * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
     * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
     * Authentication). El dueño no lo decide el cliente ni una semilla: es QUIEN llama. createdAt = hoy;
     * id == null -> la BD lo asigna (IDENTITY).
     */
    public Project crear(ProjectRequest request, String ownerUsername) {
        User owner = userRepository.findByUsername(ownerUsername)
                .orElseThrow(() -> new UsernameNotFoundException(ownerUsername));
        Project nuevo = new Project(null, request.name(), request.description(),
                owner.getId(), LocalDate.now());
        return projectRepository.save(nuevo);
    }

    /**
     * Reemplazo COMPLETO (PUT): existe -> reconstruye con el MISMO id, conservando ownerId y createdAt
     * (el cliente no los toca); name y description vienen del request. save con id presente = update.
     * No existe -> 404.
     */
    public Project reemplazar(Long id, ProjectRequest request) {
        Project actual = projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        Project reemplazo = new Project(actual.getId(), request.name(), request.description(),
                actual.getOwnerId(), actual.getCreatedAt());
        return projectRepository.save(reemplazo);
    }

    /**
     * Elimina un proyecto (DELETE) con CASCADA MANUAL: borra primero sus tareas (regla "no Task sin
     * Project" — y además la FK task.project_id lo EXIGE: borrar el proyecto con tareas colgando daría
     * una violación de integridad) y luego el proyecto. No existe -> 404. La regla owner/ADMIN no
     * vive aquí: la aplica el @PreAuthorize del controller antes de llegar a este método.
     */
    public void eliminar(Long id) {
        projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        tareasDe(id).forEach(t -> taskRepository.deleteById(t.getId()));   // cascada manual (la FK obliga el orden)
        projectRepository.deleteById(id);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\mapper\\ProjectMapper.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\mapper\ProjectMapper.java`

<details>
<summary>29 lines</summary>

```
package com.taskflow.mapper;

import com.taskflow.dto.ProjectResponse;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.model.Project;
import com.taskflow.model.TaskStatus;

import java.util.Map;

/**
 * ProjectMapper — puente DTO &lt;-&gt; dominio del lado Project. Estático, a mano, sin MapStruct.
 *
 * Mapeo trivial: la entidad guarda 'ownerId' directo (no un objeto User), así que aResponse no
 * deriva el id desde un objeto — lee p.getOwnerId() tal cual. Cuando el
 * dominio coincide con el contrato de salida (ProjectResponse con ownerId Long), el mapeo es una línea.
 */
public final class ProjectMapper {

    private ProjectMapper() {
        // no instanciable
    }

    /** Entidad -> DTO de salida. ownerId sale directo del campo (sin puente por objeto). */
    public static ProjectResponse aResponse(Project p) {
        return new ProjectResponse(p.getId(), p.getName(), p.getDescription(),
                p.getOwnerId(), p.getCreatedAt());
    }

    /** Conteos calculados por el servicio -> DTO de resumen del proyecto. */
    public static ProjectSummaryResponse aResumen(Long projectId, String projectName, long totalTasks,
                                                   Map<TaskStatus, Long> byStatus, long overdue) {
        return new ProjectSummaryResponse(projectId, projectName, totalTasks, byStatus, overdue);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>10s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\advice\\GlobalExceptionHandler.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\advice\GlobalExceptionHandler.java`

<details>
<summary>117 lines</summary>

```
package com.taskflow.advice;

import com.taskflow.dto.ErrorResponse;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.exception.TaskNotFoundException;
import com.taskflow.exception.TaskStateException;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.exception.UsernameAlreadyExistsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.List;

/**
 * GlobalExceptionHandler — el INTERCEPTOR GLOBAL de excepciones de la API. Centraliza en un solo
 * lugar lo que sin él queda disperso: el 404 a mano en cada controller, el 400 default feo de Boot,
 * y la TaskValidationException dando 500.
 *
 * @RestControllerAdvice = @ControllerAdvice + @ResponseBody: cada método devuelve el cuerpo JSON
 * directo. Cada @ExceptionHandler ataja UN tipo (o una lista de tipos) y lo traduce al ErrorResponse
 * uniforme con su status. Spring elige el handler MÁS ESPECÍFICO declarado.
 *
 * Mapa de decisión de status:
 *   400 = el request está mal construido/formato   (Bean Validation, JSON malformado, tipo ilegible)
 *   404 = el recurso no existe
 *   422 = el request es impecable, pero el ESTADO del negocio dice "no" (regla de estado)
 *
 * Lección "el advice tragón": NO declaramos un handler de Exception.class
 * "por si acaso" — se tragaría los 400/404 que Spring ya lanza (HttpMessageNotReadableException,
 * NoResourceFoundException) y los volvería 500. Regla: maneja lo que CONOCES; deja que Spring
 * responda su default para lo que no. Si algún día declaras el genérico, declara TAMBIÉN explícitas
 * las de Spring que te importan (como estas de abajo) y re-prueba los casos de error.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 404 — recurso inexistente. Un solo handler para las dos excepciones de "no encontrado". */
    @ExceptionHandler({TaskNotFoundException.class, ProjectNotFoundException.class})
    public ResponseEntity<ErrorResponse> handleNotFound(RuntimeException ex) {
        return construir(HttpStatus.NOT_FOUND, ex.getMessage(), List.of());
    }

    /**
     * 400 — reglas de dominio violadas al CREAR/EDITAR (título fuera de rango, projectId nulo,
     * dueDate en el pasado al crear). Es la checked TaskValidationException subiendo desde
     * Task.crear/constructor: aquí es donde "la fecha pasada da 400".
     */
    @ExceptionHandler(TaskValidationException.class)
    public ResponseEntity<ErrorResponse> handleTaskValidation(TaskValidationException ex) {
        return construir(HttpStatus.BAD_REQUEST, ex.getMessage(), List.of());
    }

    /**
     * 400 con DETALLE POR CAMPO — falló @Valid en un @RequestBody (Bean Validation en la frontera).
     * getFieldErrors() + stream map a "campo: mensaje": el cuerpo default de Boot,
     * feo y sin detalle, se vuelve una lista accionable de qué campo falló y por qué.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBeanValidation(MethodArgumentNotValidException ex) {
        List<String> errores = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .toList();
        return construir(HttpStatus.BAD_REQUEST, "La validación de la petición falló.", errores);
    }

    /**
     * 400 — JSON malformado o valor ilegible (una coma de más, un enum que no matchea como
     * {"status":"FINISHED"}). Ocurre en la DESERIALIZACIÓN, ANTES de @Valid: por eso el parseo NUNCA
     * dispara la validación (parseo != validación). Handler EXPLÍCITO de esta excepción DE Spring.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        return construir(HttpStatus.BAD_REQUEST, "JSON malformado o valor ilegible.", List.of());
    }

    /**
     * 422 — el request es sintácticamente impecable, pero el ESTADO del dominio no permite la
     * operación ("no DONE sin assignee"). TaskService.cambiarStatus tradujo la TaskValidationException
     * de setStatus a esta TaskStateException. Es la distinción de diseño frente al 400.
     */
    @ExceptionHandler(TaskStateException.class)
    public ResponseEntity<ErrorResponse> handleState(TaskStateException ex) {
        return construir(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), List.of());
    }

    /**
     * 409 — username duplicado al registrar. El request es válido, pero choca con el estado
     * actual del recurso (username único). AuthService.register lanza UsernameAlreadyExistsException.
     */
    @ExceptionHandler(UsernameAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleUsernameExists(UsernameAlreadyExistsException ex) {
        return construir(HttpStatus.CONFLICT, ex.getMessage(), List.of());
    }

    /**
     * 401 — credenciales inválidas en el login. El AuthenticationManager lanza
     * BadCredentialsException DENTRO del controller /auth/login (endpoint público), así que SÍ llega
     * al advice (contraste con las excepciones del filtro JWT, que corren antes del DispatcherServlet
     * y este advice NO ve). No se filtra si falló el usuario o el password: mensaje genérico a propósito.
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        return construir(HttpStatus.UNAUTHORIZED, "Credenciales inválidas.", List.of());
    }

    /**
     * 400 para un path variable de tipo ilegible: GET /tasks/abc (id no numérico) sin este handler da
     * un 400 default sin cuerpo uniforme; aquí lo unificamos al ErrorResponse.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return construir(HttpStatus.BAD_REQUEST,
                "El parámetro '" + ex.getName() + "' tiene un valor ilegible.", List.of());
    }

    /** Fábrica del cuerpo uniforme: mismo formato para todos los status. */
    private ResponseEntity<ErrorResponse> construir(HttpStatus status, String message, List<String> errors) {
        ErrorResponse cuerpo = new ErrorResponse(Instant.now(), status.value(), message, errors);
        return ResponseEntity.status(status).body(cuerpo);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>15s</sub>

### `powershell`

**Comprueba cambios locales existentes**

<details>
<summary>Arguments</summary>

```json
{
  "command": "git status --short",
  "description": "Comprueba cambios locales existentes"
}
```

</details>

```

<shellId: 0 completed with exit code 0>

[cost: 1% used · $0.30 left]
```


---

<sub>20s</sub>

### Copilot

La especificación define por completo la respuesta y los casos. Ahora verificaré cómo se representan `DONE`, las entidades y los patrones de tests para que el cálculo siga las convenciones existentes.

---

<sub>20s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\service\\ReportService.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\service\ReportService.java`

<details>
<summary>111 lines</summary>

```
package com.taskflow.service;

import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * ReportService — los reportes, cada uno calculado donde conviene, con JUICIO.
 *
 * La idea NO es "meter derived queries en todo": es DECIDIR, método por método, dónde manda la
 * BD y dónde mandan los streams. Los métodos de consulta llevan un comentario que justifica la
 * decisión. Tres categorías:
 *   - DERIVED: el filtro/conteo lo hace la BD y viajan menos filas (buscarPorTitulo, porcentaje...).
 *   - MIXTO: la BD filtra, el stream ordena porque el orden es regla de DOMINIO, no del dialecto.
 *   - STREAMS: agrupaciones Map&lt;K, List&lt;Task&gt;&gt; que SQL GROUP BY no devuelve (da conteos);
 *     a esta escala la claridad gana. Nota honesta: con millones de filas se repiensa.
 *
 * repo es el JpaRepository (proxy de Spring Data), pero el constructor recibe la INTERFAZ
 * TaskRepository por inyección: no depende de qué implementación hay detrás. Esa es la paga de
 * programar contra el contrato.
 */
@Service
public class ReportService {

    private final TaskRepository repo;

    public ReportService(TaskRepository repo) {
        this.repo = repo;
    }

    // ---- Predicados nombrados (se leen como reglas de negocio y se reutilizan en los streams) ----

    /** Una tarea está pendiente mientras NO esté DONE. '!=' entre enums es seguro. */
    public static final Predicate<Task> ES_PENDIENTE = t -> t.getStatus() != TaskStatus.DONE;

    /** Está sin asignar si no tiene responsable. */
    public static final Predicate<Task> SIN_ASIGNAR = t -> t.getAssigneeId() == null;

    // ==================== Reportes ====================

    /**
     * Tareas por estado: agrupa por estado.
     * streams: SQL GROUP BY devuelve CONTEOS, no Map&lt;Enum, List&lt;Task&gt;&gt;; a esta escala la claridad gana.
     */
    public Map<TaskStatus, List<Task>> tareasPorEstado() {
        return repo.findAll().stream()
                .collect(Collectors.groupingBy(Task::getStatus));
    }

    /**
     * Pendientes ordenadas con la ESTRATEGIA que se le pase.
     * mixto: el filtro "no DONE" va a la BD (findByStatusNot); el ORDEN es intercambiable y de dominio, en stream.
     */
    public List<Task> pendientes(Comparator<Task> orden) {
        return repo.findByStatusNot(TaskStatus.DONE).stream()
                .sorted(orden)
                .collect(Collectors.toList());
    }

    /**
     * Pendientes ordenadas por fecha. Delega en la sobrecarga con POR_FECHA.
     * mixto: el orden de los null (nullsLast) es regla de DOMINIO, no del dialecto — el comparator se queda en Java.
     */
    public List<Task> pendientesPorFecha() {
        return pendientes(TaskOrders.POR_FECHA);
    }

    /**
     * Buscar por título: las tareas cuyo título CONTIENE q, sin distinguir mayúsculas.
     * derived: el LIKE lo hace la BD (findByTitleContainingIgnoreCase); viajan menos filas que traer todo y filtrar en memoria.
     */
    public List<Task> buscarPorTitulo(String q) {
        return repo.findByTitleContainingIgnoreCase(q);
    }

    /**
     * % completadas: DONE respecto al total.
     * derived: contar en la BD (countByStatus/count), no traer todo para contarlo; ojo con la trampa long/long (* 100.0).
     */
    public double porcentajeCompletadas() {
        long total = repo.count();
        if (total == 0) {
            return 0.0;                                  // evita 0/0 = NaN
        }
        long completadas = repo.countByStatus(TaskStatus.DONE);
        return completadas * 100.0 / total;             // * 100.0 ANTES de dividir (si no, división entera -> 0)
    }

    /**
     * Tareas por asignado: agrupa por assigneeId (primero descarta las sin responsable: groupingBy
     * lanza NPE si el clasificador da null).
     * streams: es otra agrupación Map&lt;K, List&lt;Task&gt;&gt; que GROUP BY no devuelve; claridad a esta escala.
     */
    public Map<Long, List<Task>> tareasPorAsignado() {
        return repo.findAll().stream()
                .filter(SIN_ASIGNAR.negate())
                .collect(Collectors.groupingBy(Task::getAssigneeId));
    }

    /** Cuántas tareas están sin asignar (complemento del reporte anterior). */
    public long sinAsignar() {
        return repo.findAll().stream()
                .filter(SIN_ASIGNAR)
                .count();
    }

    // ==================== Reportes extra ====================

    /** Tareas por prioridad: mismo patrón de agrupación en stream. */
    public Map<Priority, List<Task>> tareasPorPrioridad() {
        return repo.findAll().stream()
                .collect(Collectors.groupingBy(Task::getPriority));
    }

    /** Exportar títulos a una sola línea CSV con Collectors.joining(", "). */
    public String titulosCsv() {
        return repo.findAll().stream()
                .map(Task::getTitle)
                .collect(Collectors.joining(", "));
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>20s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\model\\Project.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\model\Project.java`

<details>
<summary>67 lines</summary>

```
package com.taskflow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Project — un proyecto dueño de tareas (entidad JPA).
 *
 * El dueño se guarda como 'Long ownerId', no como un objeto User: forma (id, name, description,
 * ownerId, createdAt). "El repositorio/BD guarda ids": la referencia al dueño, en la BD, es una
 * columna Long.
 *
 * Como Task: @Entity + @Table(name = "projects"), @Id @GeneratedValue(IDENTITY), constructor no-arg
 * protegido para JPA. El id es 'Long' (envoltorio), no 'long' primitivo: un id nuevo es null hasta
 * que la BD lo asigna (sin valores mágicos como 0L para "aún sin id").
 *
 * ownerId NO lleva @ManyToOne (juicio, como assigneeId en Task): no navegamos al User dueño al
 * listar proyectos; con el id basta. Se mapea objeto cuando se NAVEGA, no cuando solo se REFERENCIA.
 */
@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String description;

    private Long ownerId;

    private LocalDate createdAt;

    /** Constructor no-arg protegido: EXCLUSIVO de JPA (rehidratación por reflexión). */
    protected Project() {
        // solo para JPA
    }

    public Project(Long id, String name, String description, Long ownerId, LocalDate createdAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.ownerId = ownerId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public LocalDate getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "Project{id=" + id + ", name='" + name + '\''
                + ", ownerId=" + ownerId
                + ", createdAt=" + createdAt + '}';
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>21s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\model\\Task.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\model\Task.java`

<details>
<summary>226 lines</summary>

```
package com.taskflow.model;

import com.taskflow.exception.TaskValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Task — entidad central del dominio TaskFlow (persistida con JPA).
 *
 * Es una clase de dominio normal (8 campos, validaciones, comportamiento): NO hay un "modelo de
 * BD" aparte. Lo que la hace entidad, todo por anotación:
 *   - @Entity + @Table(name = "tasks"): esta clase mapea a la tabla TASKS.
 *   - @Id + @GeneratedValue(IDENTITY): el id lo asigna la BD (columna autoincremental). Nada de
 *     secuencia manual en Java: el id lo pone la BD y nadie más.
 *   - @Enumerated(STRING) en status y priority: se guardan como TEXTO ('TODO'), NUNCA como ORDINAL
 *     (0,1,2): reordenar o insertar un enum corrompería datos históricos. El orden LOW,MED,HIGH
 *     es contrato del SORT (compareTo), no del almacenamiento.
 *   - relación @ManyToOne Task->Project (patrón "asociación de solo lectura"): la COLUMNA la
 *     manda el escalar 'projectId' (por eso Task.crear, TaskService, mappers y DTOs hablan de projectId);
 *     el objeto 'project' solo NAVEGA. Frase ancla: "la columna manda; el objeto navega".
 *
 * Tensión JPA vs validaciones: JPA rehidrata
 * por reflexión con un constructor sin args protegido, SIN pasar por las validaciones. Está bien:
 * Task.crear(...) sigue siendo el ÚNICO camino de CREACIÓN de negocio; JPA solo REHIDRATA datos que
 * ya existían (la distinción crear/rehidratar).
 *
 * OJO: las columnas persistentes NO pueden ser 'final' (JPA las escribe por reflexión tras el no-arg);
 * por eso title/description/projectId/dueDate no son 'final'. La inmutabilidad
 * de negocio la sigue garantizando la ausencia de setters públicos para esos campos.
 */
@Entity
@Table(name = "tasks")
public class Task implements Comparable<Task> {

    // Reglas de longitud del título (regla de negocio).
    private static final int TITULO_MIN = 3;
    private static final int TITULO_MAX = 120;

    // id nace null; lo asigna la BD (IDENTITY). Ver setId (uso interno de JPA/repo).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    private String description;                 // por convención -> columna DESCRIPTION

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;                  // texto 'TODO'/'IN_PROGRESS'/'DONE' (nunca 0/1/2)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;                  // texto 'LOW'/'MED'/'HIGH'

    // La COLUMNA project_id la posee este escalar (insertable/updatable por default). Sigue siendo
    // el dueño: Task.crear, el mapper y el servicio hablan con projectId, no con el objeto.
    @Column(name = "project_id", nullable = false)
    private Long projectId;

    // assigneeId se queda Long a secas (juicio explícito): es nullable, NUNCA navegamos al User
    // completo al leer tareas, y las derived queries operan igual. No toda FK necesita ser objeto:
    // mapea objeto cuando NAVEGAS, deja el id cuando solo REFERENCIAS.
    @Column(name = "assignee_id")
    private Long assigneeId;

    private LocalDate dueDate;                  // por convención -> columna DUE_DATE (camelCase->snake_case)

    /**
     * Asociación de SOLO LECTURA hacia el proyecto. Comparte la MISMA columna project_id con
     * el escalar de arriba, pero marcada insertable=false/updatable=false: no escribe la columna (el
     * escalar lo hace), solo permite NAVEGAR (task.getProject().getName()). LAZY: no se carga hasta
     * que se toca — y fuera de una sesión abierta, tocarla lanza LazyInitializationException (por eso
     * la API responde con DTOs, nunca con la entidad).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", insertable = false, updatable = false)
    private Project project;

    /**
     * Constructor NO-ARG protegido: EXCLUSIVO de JPA (rehidratación por reflexión). Nunca es un camino
     * de creación de negocio. Su existencia es obligatoria para cualquier @Entity: sin él, al arrancar
     * Hibernate lanza "No default constructor for entity: com.taskflow.model.Task".
     */
    protected Task() {
        // solo para JPA: rehidratación, nunca creación de negocio
    }

    /**
     * Constructor de REHIDRATACIÓN: reconstruye una tarea que YA existía (semilla del DataSeeder,
     * datos releídos). Valida las INVARIANTES que siempre deben cumplirse (título y proyecto), pero
     * NO la regla temporal de dueDate: una tarea vencida es un dato válido que hay que poder releer.
     */
    public Task(Long id, String title, String description, TaskStatus status,
                Priority priority, Long projectId, Long assigneeId, LocalDate dueDate)
            throws TaskValidationException {
        // Invariante 1: título obligatorio, 3-120 chars.
        if (title == null || title.isBlank()) {
            throw new TaskValidationException("El título es obligatorio (no puede ir vacío).");
        }
        if (title.length() < TITULO_MIN || title.length() > TITULO_MAX) {
            throw new TaskValidationException(
                    "El título debe tener entre " + TITULO_MIN + " y " + TITULO_MAX
                            + " caracteres; recibí " + title.length() + ": \"" + title + "\".");
        }
        // Invariante 2: una tarea no puede existir sin proyecto (regla de negocio).
        if (projectId == null) {
            throw new TaskValidationException(
                    "Una tarea no puede existir sin proyecto (projectId == null).");
        }
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.projectId = projectId;
        this.assigneeId = assigneeId;
        this.dueDate = dueDate;
    }

    /**
     * Factory de CREACIÓN de negocio: añade la regla temporal (dueDate no en el pasado) y delega en
     * el constructor. id nace null, status nace TODO. La usan el mapper y el servicio tal cual: que
     * Task sea @Entity no cambia esta firma.
     */
    public static Task crear(String title, String description, Priority priority,
                             LocalDate dueDate, Long projectId, Long assigneeId)
            throws TaskValidationException {
        if (dueDate != null && dueDate.isBefore(LocalDate.now())) {
            throw new TaskValidationException(
                    "La fecha límite no puede estar en el pasado: " + dueDate + ".");
        }
        return new Task(null, title, description, TaskStatus.TODO, priority, projectId, assigneeId, dueDate);
    }

    // ---- Comportamiento: vive CON los datos ----

    /** true si tiene fecha, ya pasó, y la tarea aún no está terminada. */
    public boolean estaVencida() {
        return dueDate != null && dueDate.isBefore(LocalDate.now()) && status != TaskStatus.DONE;
    }

    // ---- Getters ----

    public Long getId() {
        return id;
    }

    /** Uso interno (JPA/repo) para el id autoincremental. Nadie más lo llama a mano. */
    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public Priority getPriority() {
        return priority;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    /**
     * Navega al proyecto asociado (asociación de solo lectura). Fuera de una sesión JPA abierta puede
     * lanzar LazyInitializationException (por eso la API expone DTOs, no la entidad). En el runtime
     * nadie del camino principal lo usa; existe para NAVEGAR cuando haga falta.
     */
    public Project getProject() {
        return project;
    }

    // ---- Setters SOLO donde el dominio muta ----

    /**
     * Cambia el estado aplicando la regla de negocio: no se puede pasar a DONE una tarea sin
     * responsable (assigneeId). La regla vive AQUÍ, no en el servicio ni en el controller.
     */
    public void setStatus(TaskStatus status) throws TaskValidationException {
        if (status == TaskStatus.DONE && assigneeId == null) {
            throw new TaskValidationException(
                    "No se puede marcar como " + TaskStatus.DONE
                            + " una tarea sin responsable: \"" + title + "\".");
        }
        this.status = status;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    // ---- Identidad de ENTIDAD por id (literalmente lo que hace JPA) ----

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Task otra = (Task) o;
        return Objects.equals(id, otra.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    // ---- Orden natural por prioridad (Comparable) ----

    @Override
    public int compareTo(Task otra) {
        return this.priority.compareTo(otra.priority);
    }

    @Override
    public String toString() {
        return "Task{id=" + id
                + ", title='" + title + '\''
                + ", status=" + status
                + ", priority=" + priority
                + ", assigneeId=" + (assigneeId == null ? "sin asignar" : assigneeId)
                + ", dueDate=" + (dueDate == null ? "sin fecha" : dueDate)
                + (estaVencida() ? " *VENCIDA*" : "")
                + '}';
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>21s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\model\\TaskStatus.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\model\TaskStatus.java`

<details>
<summary>20 lines</summary>

```
package com.taskflow.model;

/**
 * TaskStatus — los 3 estados posibles de una tarea. Conjunto CERRADO que vigila el
 * compilador: nadie puede meter un "DONEE", como pasaría con String mágicos.
 *
 * Cada constante lleva su 'etiqueta' legible: un enum PUEDE tener campos y constructor.
 */
public enum TaskStatus {
    TODO("Por hacer"),
    IN_PROGRESS("En curso"),
    DONE("Hecha");

    private final String etiqueta;

    TaskStatus(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>21s</sub>

### `view` — Failed

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\test\\java\\com\\taskflow\\unit\\ProjectServiceTest.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\test\java\com\taskflow\unit\ProjectServiceTest.java`

```
Path does not exist
```


---

<sub>21s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\test\\java\\com\\taskflow\\slice\\ProjectControllerTest.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\test\java\com\taskflow\slice\ProjectControllerTest.java`

<details>
<summary>122 lines</summary>

```
package com.taskflow.slice;

import com.taskflow.controller.ProjectController;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.security.JwtAuthenticationFilter;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ProjectControllerTest — SLICE web. MISMO tratamiento que TaskControllerTest:
 * @WebMvcTest + @MockitoBean del service + addFilters=false + @MockitoBean del filtro JWT.
 *
 * La seguridad (owner/ADMIN en el DELETE, 401/403) NO se prueba aquí: vive en integration/SecurityRulesTest
 * con token real. En el slice solo se verifica el CONTRATO web (200/201/400/404 + JSON).
 *
 * Nota del principal: createProject lee el username del Authentication; con
 * addFilters=false NO corre el filtro de seguridad que normalmente puebla request.getUserPrincipal(),
 * así que aquí se inyecta el principal directo en el request con .principal(...). (@WithMockUser sería
 * la alternativa cuando se quiere method security en el slice; aquí se elige addFilters=false y la
 * seguridad se deja a integration/.)
 */
@WebMvcTest(ProjectController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    // ==================== GET ====================

    @Test
    void getProjects_retorna200YLista() throws Exception {
        when(projectService.listar()).thenReturn(List.of(
                new Project(1L, "Plataforma", "d", 1L, null),
                new Project(2L, "App Móvil", "d", 2L, null),
                new Project(3L, "Legacy", "d", 1L, null)));

        mockMvc.perform(get("/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void getProject_inexistente_retorna404() throws Exception {
        when(projectService.buscarPorId(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/projects/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getTareasDeProyecto_conTareas_retorna200() throws Exception {
        when(projectService.buscarPorId(1L)).thenReturn(Optional.of(new Project(1L, "P", "d", 1L, null)));
        when(projectService.tareasDe(1L)).thenReturn(List.of(
                tarea(1L, "T-1"), tarea(2L, "T-2")));

        mockMvc.perform(get("/projects/1/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    // ==================== Escritura ====================

    @Test
    void postProject_valido_devuelve201ConLocation() throws Exception {
        // authentication.getName() = "ana" (lo pone .principal(...)). El service resuelve el ownerId.
        Authentication ana = new UsernamePasswordAuthenticationToken("ana", null, List.of());
        when(projectService.crear(any(), eq("ana")))
                .thenReturn(new Project(5L, "Nuevo proyecto de prueba", "Creado desde el test", 1L, null));

        String body = """
                {
                  "name": "Nuevo proyecto de prueba",
                  "description": "Creado desde el test"
                }
                """;

        mockMvc.perform(post("/projects")
                        .principal(ana)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern(".*/projects/\\d+")))
                .andExpect(jsonPath("$.name").value("Nuevo proyecto de prueba"))
                .andExpect(jsonPath("$.ownerId").value(1));
    }

    @Test
    void postProject_nombreEnBlanco_devuelve400ConDetalleDeCampo() throws Exception {
        // @Valid falla ANTES del cuerpo del controller: el detalle por campo del advice menciona "name".
        String body = """
                { "name": "", "description": "sin nombre" }
                """;

        mockMvc.perform(post("/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value(containsString("name")));
    }

    private Task tarea(Long id, String title) {
        try {
            return new Task(id, title, "desc", TaskStatus.TODO, Priority.MED, 1L, 1L, null);
        } catch (TaskValidationException e) {
            throw new IllegalStateException("dato de prueba inválido", e);
        }
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>21s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\repository\\ProjectRepository.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\repository\ProjectRepository.java`

<details>
<summary>11 lines</summary>

```
package com.taskflow.repository;

import com.taskflow.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * ProjectRepository — igual que TaskRepository: extends JpaRepository&lt;Project, Long&gt;, y
 * save/findById/findAll/deleteById vienen gratis, sin implementación ni adaptadores: un PROXY de
 * Spring Data la implementa en runtime.
 */
public interface ProjectRepository extends JpaRepository<Project, Long> {
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>21s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\repository\\TaskRepository.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\repository\TaskRepository.java`

<details>
<summary>34 lines</summary>

```
package com.taskflow.repository;

import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * TaskRepository — extiende JpaRepository&lt;Task, Long&gt;: save/findById/findAll/deleteById VIENEN
 * GRATIS (+ count/existsById/etc.). NO se implementa nadie: un PROXY de runtime lo hace (la misma
 * "magia" de la inyección de dependencias).
 *
 * La paga de programar contra una interfaz: TaskService/ReportService dependen de ESTE contrato, y
 * sus firmas (Optional&lt;Task&gt; findById, void deleteById) son las de Spring Data. Si cambiara la
 * implementación, el servicio no se tocaría: depende de la interfaz, no de JPA.
 *
 * DERIVED QUERIES: el NOMBRE del método es la query. Gramática findBy + propiedad + And/Not/
 * Containing/IgnoreCase/OrderBy, y countBy. Se validan AL ARRANCAR: un nombre con una propiedad que
 * no existe (p.ej. findByEstado) lanza QueryCreationException y la app NO levanta — error de arranque,
 * no de runtime. Estas seis se prueban en TaskRepositoryTest (@DataJpaTest).
 */
public interface TaskRepository extends JpaRepository<Task, Long> {

    /** Tareas en un estado dado (hoy la usan los tests; queda para vistas por estado). */
    List<Task> findByStatus(TaskStatus status);

    /** Tareas de un proyecto (por la columna project_id). La consume ProjectService.tareasDe. */
    List<Task> findByProjectId(Long projectId);

    /** Combina dos criterios con And: tareas de un asignado en un estado. */
    List<Task> findByAssigneeIdAndStatus(Long assigneeId, TaskStatus status);

    /** LIKE case-insensitive: título que CONTIENE el fragmento (la BD hace el filtrado). */
    List<Task> findByTitleContainingIgnoreCase(String fragment);

    /** El complemento de findByStatus: todas MENOS las de ese estado (Not). Sirve a "pendientes". */
    List<Task> findByStatusNot(TaskStatus status);

    /** Cuenta en la BD (no trae filas para contarlas): conteo por estado. */
    long countByStatus(TaskStatus status);
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>27s</sub>

### `glob`

**src/test/java/com/taskflow/unit/\*.java**

`"src/test/java/com/taskflow/unit/*.java"`

<details>
<summary>5 matches</summary>

```
.\src\test\java\com\taskflow\unit\TaskValidationTest.java
.\src\test\java\com\taskflow\unit\TaskServiceTest.java
.\src\test\java\com\taskflow\unit\ReportServiceTest.java
.\src\test\java\com\taskflow\unit\ProjectSummaryServiceTest.java

[cost: 2% used · $0.29 left]
```

</details>


---

<sub>30s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\test\\java\\com\\taskflow\\unit\\ProjectSummaryServiceTest.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\test\java\com\taskflow\unit\ProjectSummaryServiceTest.java`

<details>
<summary>56 lines</summary>

```
package com.taskflow.unit;

import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectSummaryServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService service;

    private final Project proyecto = new Project(2L, "App Móvil", "d", 1L, null);

    @Test
    void resumen_cuentaEstadosYReutilizaReglaDeVencimiento() throws TaskValidationException {
        LocalDate ayer = LocalDate.now().minusDays(1);
        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
                tarea(1L, TaskStatus.TODO, ayer),
                tarea(2L, TaskStatus.TODO, null),
                tarea(3L, TaskStatus.IN_PROGRESS, null),
                tarea(4L, TaskStatus.DONE, ayer)));

        assertEquals(new ProjectSummaryResponse(2L, "App Móvil", 4,
                Map.of(TaskStatus.TODO, 2L, TaskStatus.IN_PROGRESS, 1L, TaskStatus.DONE, 1L), 1),
                service.resumen(proyecto));
    }

    @Test
    void resumen_proyectoSinTareas_devuelveCerosEnCadaEstado() {
        when(taskRepository.findByProjectId(2L)).thenReturn(List.of());

        assertEquals(new ProjectSummaryResponse(2L, "App Móvil", 0,
                Map.of(TaskStatus.TODO, 0L, TaskStatus.IN_PROGRESS, 0L, TaskStatus.DONE, 0L), 0),
                service.resumen(proyecto));
    }

    private Task tarea(Long id, TaskStatus status, LocalDate dueDate) throws TaskValidationException {
        return new Task(id, "Tarea " + id, "d", status, Priority.MED, 2L, 1L, dueDate);
    }
}


[cost: 2% used · $0.29 left]
```

</details>


---

<sub>30s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\test\\java\\com\\taskflow\\unit\\ReportServiceTest.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\test\java\com\taskflow\unit\ReportServiceTest.java`

<details>
<summary>115 lines</summary>

```
package com.taskflow.unit;

import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.TaskRepository;
import com.taskflow.service.ReportService;
import com.taskflow.service.TaskOrders;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * ReportServiceTest — UNIT PURO con Mockito (cobertura guiada por el reporte de JaCoCo).
 *
 * Sin este test, ReportService (los streams del reporte) no tendría test DIRECTO y el reporte JaCoCo lo
 * delataría en rojo; se cubre DONDE ES BARATO: un unit con @Mock TaskRepository. Ojo con
 * porcentajeCompletadas: esconde la trampa long/long (* 100.0 ANTES de dividir).
 *
 * Los DATOS (Task) se construyen reales; solo el repositorio (colaborador) se mockea.
 */
@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private TaskRepository repo;

    @InjectMocks
    private ReportService service;

    // ---- % completadas: la trampa long/long ----

    @Test
    void porcentajeCompletadas_unaDeCuatro_devuelve25() {
        when(repo.count()).thenReturn(4L);
        when(repo.countByStatus(TaskStatus.DONE)).thenReturn(1L);

        // Si fuese división entera (1/4) daría 0.0; el * 100.0 ANTES de dividir salva el cálculo.
        assertEquals(25.0, service.porcentajeCompletadas());
    }

    @Test
    void porcentajeCompletadas_sinTareas_devuelveCeroSinDividirPorCero() {
        when(repo.count()).thenReturn(0L);
        // countByStatus NO se stubbea: con total 0 el método regresa antes (evita 0/0 = NaN). Stubearlo
        // dispararía UnnecessaryStubbingException — el strict-stubs vigila que cada stub tenga propósito.

        assertEquals(0.0, service.porcentajeCompletadas());
    }

    // ---- delegación en derived queries ----

    @Test
    void buscarPorTitulo_delegaEnLaDerivedQuery() {
        List<Task> esperado = List.of(tarea("Documentar la API", TaskStatus.TODO, Priority.MED, 1L));
        when(repo.findByTitleContainingIgnoreCase("api")).thenReturn(esperado);

        assertThat(service.buscarPorTitulo("api")).isEqualTo(esperado);
    }

    @Test
    void pendientes_filtraEnBdYOrdenaEnStream() {
        Task a = tarea("Alta", TaskStatus.TODO, Priority.HIGH, 1L);
        Task b = tarea("Baja", TaskStatus.IN_PROGRESS, Priority.LOW, 1L);
        when(repo.findByStatusNot(TaskStatus.DONE)).thenReturn(List.of(b, a));

        // POR_URGENCIA (reuso de la Strategy de TaskOrders): a igualdad de vencidas, HIGH antes que LOW.
        List<Task> orden = service.pendientes(TaskOrders.POR_URGENCIA);

        assertThat(orden).containsExactly(a, b);
    }

    @Test
    void pendientesPorFecha_delegaEnPendientesConPorFecha() {
        when(repo.findByStatusNot(TaskStatus.DONE)).thenReturn(List.of());
        assertThat(service.pendientesPorFecha()).isEmpty();
    }

    // ---- agrupaciones en streams ----

    @Test
    void tareasPorEstado_agrupaPorStatus() {
        when(repo.findAll()).thenReturn(List.of(
                tarea("Uno TODO", TaskStatus.TODO, Priority.MED, 1L),
                tarea("Dos TODO", TaskStatus.TODO, Priority.LOW, 1L),
                tarea("Tres DONE", TaskStatus.DONE, Priority.HIGH, 1L)));

        Map<TaskStatus, List<Task>> porEstado = service.tareasPorEstado();

        assertThat(porEstado.get(TaskStatus.TODO)).hasSize(2);
        assertThat(porEstado.get(TaskStatus.DONE)).hasSize(1);
    }

    @Test
    void tareasPorAsignado_descartaSinResponsableYAgrupa() {
        when(repo.findAll()).thenReturn(List.of(
                tarea("de 10", TaskStatus.TODO, Priority.MED, 10L),
                tarea("de 10 otra", TaskStatus.DONE, Priority.LOW, 10L),
                tarea("sin nadie", TaskStatus.TODO, Priority.HIGH, null)));

        Map<Long, List<Task>> porAsignado = service.tareasPorAsignado();

        assertThat(porAsignado).containsOnlyKeys(10L);
        assertThat(porAsignado.get(10L)).hasSize(2);
    }

    @Test
    void sinAsignar_cuentaSoloLasSinResponsable() {
        when(repo.findAll()).thenReturn(List.of(
                tarea("con", TaskStatus.TODO, Priority.MED, 10L),
                tarea("sin", TaskStatus.TODO, Priority.LOW, null)));

        assertThat(service.sinAsignar()).isEqualTo(1);
    }

    @Test
    void tareasPorPrioridad_yTitulosCsv() {
        when(repo.findAll()).thenReturn(List.of(
                tarea("Uno", TaskStatus.TODO, Priority.HIGH, 1L),
                tarea("Dos", TaskStatus.TODO, Priority.HIGH, 1L)));

        assertThat(service.tareasPorPrioridad().get(Priority.HIGH)).hasSize(2);
        assertThat(service.titulosCsv()).isEqualTo("Uno, Dos");
    }

    /** Dato REAL (constructor de rehidratación). */
    private Task tarea(String title, TaskStatus status, Priority priority, Long assigneeId) {
        try {
            return new Task(null, title, "desc", status, priority, 1L, assigneeId, null);
        } catch (TaskValidationException e) {
            throw new IllegalStateException("dato de prueba inválido", e);
        }
    }
}


[cost: 2% used · $0.29 left]
```

</details>


---

<sub>30s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\dto\\ProjectSummaryResponse.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\dto\ProjectSummaryResponse.java`

<details>
<summary>12 lines</summary>

```
package com.taskflow.dto;

import com.taskflow.model.TaskStatus;

import java.util.Map;

public record ProjectSummaryResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        Map<TaskStatus, Long> byStatus,
        long overdue
) {
}


[cost: 2% used · $0.29 left]
```

</details>


---

<sub>44s</sub>

### Copilot

El diseño queda dentro del alcance permitido: un nuevo DTO y controller, cálculo en `ProjectService` reutilizando el predicado de tareas no terminadas, y dos tests en clases nuevas. Implemento ahora los seis archivos especificados.

---

<sub>1m 5s</sub>

### `apply_patch`

<details>
<summary>Arguments</summary>

```json
"*** Begin Patch\n*** Add File: src/main/java/com/taskflow/dto/ProjectProgressResponse.java\n+package com.taskflow.dto;\n+\n+/**\n+ * Avance de un proyecto: total de tareas, tareas terminadas y porcentaje completado.\n+ */\n+public record ProjectProgressResponse(\n+        Long projectId,\n+        String projectName,\n+        long totalTasks,\n+        long doneTasks,\n+        double percentDone\n+) {\n+}\n*** Update File: src/main/java/com/taskflow/mapper/ProjectMapper.java\n@@\n import com.taskflow.dto.ProjectResponse;\n+import com.taskflow.dto.ProjectProgressResponse;\n import com.taskflow.dto.ProjectSummaryResponse;\n@@\n     public static ProjectResponse aResponse(Project p) {\n         return new ProjectResponse(p.getId(), p.getName(), p.getDescription(),\n                 p.getOwnerId(), p.getCreatedAt());\n     }\n \n+    /** Proyecto y conteos calculados por el servicio -> DTO de avance. */\n+    public static ProjectProgressResponse aProgreso(Project proyecto, long totalTasks,\n+                                                     long doneTasks, double percentDone) {\n+        return new ProjectProgressResponse(proyecto.getId(), proyecto.getName(),\n+                totalTasks, doneTasks, percentDone);\n+    }\n+\n     /** Conteos calculados por el servicio -> DTO de resumen del proyecto. */\n     public static ProjectSummaryResponse aResumen(Long projectId, String projectName, long totalTasks,\n                                                    Map<TaskStatus, Long> byStatus, long overdue) {\n*** Update File: src/main/java/com/taskflow/service/ProjectService.java\n@@\n import com.taskflow.dto.ProjectRequest;\n+import com.taskflow.dto.ProjectProgressResponse;\n import com.taskflow.dto.ProjectSummaryResponse;\n@@\n import java.time.LocalDate;\n+import java.util.Comparator;\n import java.util.List;\n@@\n     public ProjectSummaryResponse resumen(Project proyecto) {\n         List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());\n@@\n                 porEstado, vencidas);\n     }\n \n+    /** Avance de todos los proyectos, ordenados por id ascendente. */\n+    public List<ProjectProgressResponse> progresoPorProyecto() {\n+        return projectRepository.findAll().stream()\n+                .sorted(Comparator.comparing(Project::getId))\n+                .map(proyecto -> {\n+                    List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());\n+                    long totalTasks = tareas.size();\n+                    long doneTasks = tareas.stream()\n+                            .filter(ReportService.ES_PENDIENTE.negate())\n+                            .count();\n+                    double percentDone = totalTasks == 0\n+                            ? 0.0\n+                            : Math.round((doneTasks * 100.0 / totalTasks) * 10.0) / 10.0;\n+                    return ProjectMapper.aProgreso(proyecto, totalTasks, doneTasks, percentDone);\n+                })\n+                .toList();\n+    }\n+\n     /**\n      * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante\n*** Add File: src/main/java/com/taskflow/controller/ReportController.java\n+package com.taskflow.controller;\n+\n+import com.taskflow.dto.ProjectProgressResponse;\n+import com.taskflow.service.ProjectService;\n+import io.swagger.v3.oas.annotations.Operation;\n+import io.swagger.v3.oas.annotations.tags.Tag;\n+import org.springframework.web.bind.annotation.GetMapping;\n+import org.springframework.web.bind.annotation.RestController;\n+\n+import java.util.List;\n+\n+/** Endpoints HTTP de reportes. */\n+@RestController\n+@Tag(name = \"Reports\", description = \"Reportes de avance de los proyectos.\")\n+public class ReportController {\n+\n+    private final ProjectService projectService;\n+\n+    public ReportController(ProjectService projectService) {\n+        this.projectService = projectService;\n+    }\n+\n+    /** GET /reports/progress — avance de todos los proyectos. */\n+    @Operation(summary = \"Muestra el avance de los proyectos\",\n+            description = \"Devuelve el total de tareas, las terminadas y su porcentaje por proyecto.\")\n+    @GetMapping(\"/reports/progress\")\n+    public List<ProjectProgressResponse> getProgress() {\n+        return projectService.progresoPorProyecto();\n+    }\n+}\n*** Add File: src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java\n+package com.taskflow.unit;\n+\n+import com.taskflow.dto.ProjectProgressResponse;\n+import com.taskflow.exception.TaskValidationException;\n+import com.taskflow.model.Priority;\n+import com.taskflow.model.Project;\n+import com.taskflow.model.Task;\n+import com.taskflow.model.TaskStatus;\n+import com.taskflow.repository.ProjectRepository;\n+import com.taskflow.repository.TaskRepository;\n+import com.taskflow.repository.UserRepository;\n+import com.taskflow.service.ProjectService;\n+import org.junit.jupiter.api.Test;\n+import org.junit.jupiter.api.extension.ExtendWith;\n+import org.mockito.InjectMocks;\n+import org.mockito.Mock;\n+import org.mockito.junit.jupiter.MockitoExtension;\n+\n+import java.util.List;\n+\n+import static org.junit.jupiter.api.Assertions.assertEquals;\n+import static org.mockito.Mockito.when;\n+\n+@ExtendWith(MockitoExtension.class)\n+class ProgresoProyectosServiceTest {\n+\n+    @Mock\n+    private ProjectRepository projectRepository;\n+\n+    @Mock\n+    private TaskRepository taskRepository;\n+\n+    @Mock\n+    private UserRepository userRepository;\n+\n+    @InjectMocks\n+    private ProjectService service;\n+\n+    @Test\n+    void progresoPorProyecto_ordenaCuentaYRedondea() throws TaskValidationException {\n+        Project proyecto1 = new Project(1L, \"Plataforma TaskFlow\", \"d\", 1L, null);\n+        Project proyecto2 = new Project(2L, \"App Móvil\", \"d\", 1L, null);\n+        Project proyecto3 = new Project(3L, \"Migración Legacy\", \"d\", 1L, null);\n+        when(projectRepository.findAll()).thenReturn(List.of(proyecto3, proyecto1, proyecto2));\n+        when(taskRepository.findByProjectId(1L)).thenReturn(List.of(\n+                tarea(1L, 1L, TaskStatus.DONE),\n+                tarea(2L, 1L, TaskStatus.TODO),\n+                tarea(3L, 1L, TaskStatus.TODO),\n+                tarea(4L, 1L, TaskStatus.TODO),\n+                tarea(5L, 1L, TaskStatus.TODO)));\n+        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(\n+                tarea(6L, 2L, TaskStatus.DONE),\n+                tarea(7L, 2L, TaskStatus.TODO),\n+                tarea(8L, 2L, TaskStatus.TODO)));\n+        when(taskRepository.findByProjectId(3L)).thenReturn(List.of());\n+\n+        assertEquals(List.of(\n+                new ProjectProgressResponse(1L, \"Plataforma TaskFlow\", 5, 1, 20.0),\n+                new ProjectProgressResponse(2L, \"App Móvil\", 3, 1, 33.3),\n+                new ProjectProgressResponse(3L, \"Migración Legacy\", 0, 0, 0.0)),\n+                service.progresoPorProyecto());\n+    }\n+\n+    private Task tarea(Long id, Long projectId, TaskStatus status) throws TaskValidationException {\n+        return new Task(id, \"Tarea \" + id, \"d\", status, Priority.MED, projectId, 1L, null);\n+    }\n+}\n*** Add File: src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java\n+package com.taskflow.slice;\n+\n+import com.taskflow.controller.ReportController;\n+import com.taskflow.dto.ProjectProgressResponse;\n+import com.taskflow.security.JwtAuthenticationFilter;\n+import com.taskflow.service.ProjectService;\n+import org.junit.jupiter.api.Test;\n+import org.springframework.beans.factory.annotation.Autowired;\n+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;\n+import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;\n+import org.springframework.test.context.bean.override.mockito.MockitoBean;\n+import org.springframework.test.web.servlet.MockMvc;\n+\n+import java.util.List;\n+\n+import static org.mockito.Mockito.when;\n+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;\n+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;\n+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;\n+\n+@WebMvcTest(ReportController.class)\n+@AutoConfigureMockMvc(addFilters = false)\n+class ProgresoProyectosControllerTest {\n+\n+    @Autowired\n+    private MockMvc mockMvc;\n+\n+    @MockitoBean\n+    private ProjectService projectService;\n+\n+    @MockitoBean\n+    private JwtAuthenticationFilter jwtAuthenticationFilter;\n+\n+    @Test\n+    void getProgress_devuelve200ConCadaCampo() throws Exception {\n+        when(projectService.progresoPorProyecto()).thenReturn(List.of(\n+                new ProjectProgressResponse(1L, \"Plataforma TaskFlow\", 5, 1, 20.0),\n+                new ProjectProgressResponse(2L, \"App Móvil\", 3, 1, 33.3)));\n+\n+        mockMvc.perform(get(\"/reports/progress\"))\n+                .andExpect(status().isOk())\n+                .andExpect(jsonPath(\"$[0].projectId\").value(1))\n+                .andExpect(jsonPath(\"$[0].projectName\").value(\"Plataforma TaskFlow\"))\n+                .andExpect(jsonPath(\"$[0].totalTasks\").value(5))\n+                .andExpect(jsonPath(\"$[0].doneTasks\").value(1))\n+                .andExpect(jsonPath(\"$[0].percentDone\").value(20.0))\n+                .andExpect(jsonPath(\"$[1].projectId\").value(2))\n+                .andExpect(jsonPath(\"$[1].projectName\").value(\"App Móvil\"))\n+                .andExpect(jsonPath(\"$[1].totalTasks\").value(3))\n+                .andExpect(jsonPath(\"$[1].doneTasks\").value(1))\n+                .andExpect(jsonPath(\"$[1].percentDone\").value(33.3));\n+    }\n+}\n*** End Patch\n"
```

</details>

```
Added 4 file(s): C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\dto\ProjectProgressResponse.java, C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\controller\ReportController.java, C:\Users\hilda\taskflow-copilot-hildaruiz79\src\test\java\com\taskflow\unit\ProgresoProyectosServiceTest.java, C:\Users\hilda\taskflow-copilot-hildaruiz79\src\test\java\com\taskflow\slice\ProgresoProyectosControllerTest.java
Modified 2 file(s): C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\mapper\ProjectMapper.java, C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\service\ProjectService.java

[cost: 3% used · $0.29 left]
```


---

<sub>1m 11s</sub>

### Copilot

La implementación y los tests nuevos ya están añadidos. Verifico ahora la suite completa solicitada y que el diff solo contenga los archivos permitidos, sin errores de formato.

---

<sub>4m 15s</sub>

### `powershell`

**Ejecuta la suite completa de Maven**

<details>
<summary>Arguments</summary>

```json
{
  "command": "mvn -q test",
  "description": "Ejecuta la suite completa de Maven",
  "initial_wait": 180,
  "mode": "sync"
}
```

</details>

<details>
<summary>7 lines</summary>

```
Output too large to read at once (32.3 KB). Saved to: C:\Users\hilda\AppData\Local\Temp\1796939878962-copilot-tool-output-14864-c439bd2e-3d60-4117-ad30-777bc7f2aed4.txt
Consider using tools like rg (for searching), head/tail (for viewing start/end), view with view_range (for specific sections), or jq (for JSON) to examine portions of the output.

Preview (first 500 chars):
14:57:00.241 [main] INFO org.springframework.test.context.support.AnnotationConfigContextLoaderUtils -- Could not detect default configuration classes for test class [com.taskflow.integration.AuthControllerTest]: AuthControllerTest does not declare any static, non-private, non-final, nested classes annotated with @Configuration.
14:57:01.330 [main] INFO org.springframework.boot.test.context.SpringBootTestContextBootstrapper -- Found @SpringBootConfiguration com.taskflow.TaskflowApiApplication fo
<shellId: 1 completed with exit code 0>

[cost: 3% used · $0.29 left]
```

</details>


---

<sub>1m 57s</sub>

### `powershell`

**Revisa formato y alcance del diff**

<details>
<summary>Arguments</summary>

```json
{
  "command": "git diff --check; git status --short; git diff -- src/main/java/com/taskflow/mapper/ProjectMapper.java src/main/java/com/taskflow/service/ProjectService.java",
  "description": "Revisa formato y alcance del diff"
}
```

</details>

<details>
<summary>74 lines</summary>

```diff
 M src/main/java/com/taskflow/mapper/ProjectMapper.java
 M src/main/java/com/taskflow/service/ProjectService.java
?? src/main/java/com/taskflow/controller/ReportController.java
?? src/main/java/com/taskflow/dto/ProjectProgressResponse.java
?? src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java
?? src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java
diff --git a/src/main/java/com/taskflow/mapper/ProjectMapper.java b/src/main/java/com/taskflow/mapper/ProjectMapper.java
index 7ffbddc..6d07b6f 100644
--- a/src/main/java/com/taskflow/mapper/ProjectMapper.java
+++ b/src/main/java/com/taskflow/mapper/ProjectMapper.java
@@ -1,6 +1,7 @@
 package com.taskflow.mapper;
 
 import com.taskflow.dto.ProjectResponse;
+import com.taskflow.dto.ProjectProgressResponse;
 import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.model.Project;
 import com.taskflow.model.TaskStatus;
@@ -26,6 +27,13 @@ public final class ProjectMapper {
                 p.getOwnerId(), p.getCreatedAt());
     }
 
+    /** Proyecto y conteos calculados por el servicio -> DTO de avance. */
+    public static ProjectProgressResponse aProgreso(Project proyecto, long totalTasks,
+                                                     long doneTasks, double percentDone) {
+        return new ProjectProgressResponse(proyecto.getId(), proyecto.getName(),
+                totalTasks, doneTasks, percentDone);
+    }
+
     /** Conteos calculados por el servicio -> DTO de resumen del proyecto. */
     public static ProjectSummaryResponse aResumen(Long projectId, String projectName, long totalTasks,
                                                    Map<TaskStatus, Long> byStatus, long overdue) {
diff --git a/src/main/java/com/taskflow/service/ProjectService.java b/src/main/java/com/taskflow/service/ProjectService.java
index 536128e..02dbb44 100644
--- a/src/main/java/com/taskflow/service/ProjectService.java
+++ b/src/main/java/com/taskflow/service/ProjectService.java
@@ -1,6 +1,7 @@
 package com.taskflow.service;
 
 import com.taskflow.dto.ProjectRequest;
+import com.taskflow.dto.ProjectProgressResponse;
 import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.exception.ProjectNotFoundException;
 import com.taskflow.model.Project;
@@ -15,6 +16,7 @@ import org.springframework.security.core.userdetails.UsernameNotFoundException;
 import org.springframework.stereotype.Service;
 
 import java.time.LocalDate;
+import java.util.Comparator;
 import java.util.List;
 import java.util.EnumMap;
 import java.util.Map;
@@ -80,6 +82,24 @@ public class ProjectService {
                 porEstado, vencidas);
     }
 
+    /** Avance de todos los proyectos, ordenados por id ascendente. */
+    public List<ProjectProgressResponse> progresoPorProyecto() {
+        return projectRepository.findAll().stream()
+                .sorted(Comparator.comparing(Project::getId))
+                .map(proyecto -> {
+                    List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
+                    long totalTasks = tareas.size();
+                    long doneTasks = tareas.stream()
+                            .filter(ReportService.ES_PENDIENTE.negate())
+                            .count();
+                    double percentDone = totalTasks == 0
+                            ? 0.0
+                            : Math.round((doneTasks * 100.0 / totalTasks) * 10.0) / 10.0;
+                    return ProjectMapper.aProgreso(proyecto, totalTasks, doneTasks, percentDone);
+                })
+                .toList();
+    }
+
     /**
      * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
      * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
<shellId: 2 completed with exit code 0>

[cost: 3% used · $0.29 left]
```

</details>


---

<sub>4m 24s</sub>

### Copilot

Implementé `GET /reports/progress`: incluye todos los proyectos, ordenados por ID, y calcula el total, las tareas `DONE` y el porcentaje redondeado a un decimal; los proyectos sin tareas devuelven `0.0`.

**Creados:** `ProjectProgressResponse.java`, `ReportController.java`, `ProgresoProyectosServiceTest.java` y `ProgresoProyectosControllerTest.java`. **Modificados:** `ProjectMapper.java` y `ProjectService.java`.

`mvn -q test` pasó. También pasó `git diff --check`.

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
