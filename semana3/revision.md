# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `04b36677-9d05-4186-9847-602789551687`  
> - **Started:** 10/12/2026, 3:18:06 p.m.  
> - **Duration:** 50s  
> - **Exported:** 10/12/2026, 3:18:57 p.m.  

---

<sub>4s</sub>

### Warning

MCP servers: 2 still pending (taskflow, playwright). Open /mcp for details.

---

<sub>5s</sub>

### User

Revisa semana3/proyecto-final.diff contra la especificación specs/progress.md.

---

<sub>8s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\semana3\\proyecto-final.diff.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\semana3\proyecto-final.diff`

<details>
<summary>254 lines</summary>

```diff
diff --git a/src/main/java/com/taskflow/controller/ReportController.java b/src/main/java/com/taskflow/controller/ReportController.java
new file mode 100644
index 0000000..8094bbf
--- /dev/null
+++ b/src/main/java/com/taskflow/controller/ReportController.java
@@ -0,0 +1,30 @@
+package com.taskflow.controller;
+
+import com.taskflow.dto.ProjectProgressResponse;
+import com.taskflow.service.ProjectService;
+import io.swagger.v3.oas.annotations.Operation;
+import io.swagger.v3.oas.annotations.tags.Tag;
+import org.springframework.web.bind.annotation.GetMapping;
+import org.springframework.web.bind.annotation.RestController;
+
+import java.util.List;
+
+/** Endpoints HTTP de reportes. */
+@RestController
+@Tag(name = "Reports", description = "Reportes de avance de los proyectos.")
+public class ReportController {
+
+    private final ProjectService projectService;
+
+    public ReportController(ProjectService projectService) {
+        this.projectService = projectService;
+    }
+
+    /** GET /reports/progress — avance de todos los proyectos. */
+    @Operation(summary = "Muestra el avance de los proyectos",
+            description = "Devuelve el total de tareas, las terminadas y su porcentaje por proyecto.")
+    @GetMapping("/reports/progress")
+    public List<ProjectProgressResponse> getProgress() {
+        return projectService.progresoPorProyecto();
+    }
+}
diff --git a/src/main/java/com/taskflow/dto/ProjectProgressResponse.java b/src/main/java/com/taskflow/dto/ProjectProgressResponse.java
new file mode 100644
index 0000000..4c64774
--- /dev/null
+++ b/src/main/java/com/taskflow/dto/ProjectProgressResponse.java
@@ -0,0 +1,13 @@
+package com.taskflow.dto;
+
+/**
+ * Avance de un proyecto: total de tareas, tareas terminadas y porcentaje completado.
+ */
+public record ProjectProgressResponse(
+        Long projectId,
+        String projectName,
+        long totalTasks,
+        long doneTasks,
+        double percentDone
+) {
+}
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
diff --git a/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java b/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java
new file mode 100644
index 0000000..aad90f5
--- /dev/null
+++ b/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java
@@ -0,0 +1,53 @@
+package com.taskflow.slice;
+
+import com.taskflow.controller.ReportController;
+import com.taskflow.dto.ProjectProgressResponse;
+import com.taskflow.security.JwtAuthenticationFilter;
+import com.taskflow.service.ProjectService;
+import org.junit.jupiter.api.Test;
+import org.springframework.beans.factory.annotation.Autowired;
+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
+import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
+import org.springframework.test.context.bean.override.mockito.MockitoBean;
+import org.springframework.test.web.servlet.MockMvc;
+
+import java.util.List;
+
+import static org.mockito.Mockito.when;
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
+
+@WebMvcTest(ReportController.class)
+@AutoConfigureMockMvc(addFilters = false)
+class ProgresoProyectosControllerTest {
+
+    @Autowired
+    private MockMvc mockMvc;
+
+    @MockitoBean
+    private ProjectService projectService;
+
+    @MockitoBean
+    private JwtAuthenticationFilter jwtAuthenticationFilter;
+
+    @Test
+    void getProgress_devuelve200ConCadaCampo() throws Exception {
+        when(projectService.progresoPorProyecto()).thenReturn(List.of(
+                new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
+                new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3)));
+
+        mockMvc.perform(get("/reports/progress"))
+                .andExpect(status().isOk())
+                .andExpect(jsonPath("$[0].projectId").value(1))
+                .andExpect(jsonPath("$[0].projectName").value("Plataforma TaskFlow"))
+                .andExpect(jsonPath("$[0].totalTasks").value(5))
+                .andExpect(jsonPath("$[0].doneTasks").value(1))
+                .andExpect(jsonPath("$[0].percentDone").value(20.0))
+                .andExpect(jsonPath("$[1].projectId").value(2))
+                .andExpect(jsonPath("$[1].projectName").value("App Móvil"))
+                .andExpect(jsonPath("$[1].totalTasks").value(3))
+                .andExpect(jsonPath("$[1].doneTasks").value(1))
+                .andExpect(jsonPath("$[1].percentDone").value(33.3));
+    }
+}
diff --git a/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java b/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java
new file mode 100644
index 0000000..ff6aad9
--- /dev/null
+++ b/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java
@@ -0,0 +1,67 @@
+package com.taskflow.unit;
+
+import com.taskflow.dto.ProjectProgressResponse;
+import com.taskflow.exception.TaskValidationException;
+import com.taskflow.model.Priority;
+import com.taskflow.model.Project;
+import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.repository.ProjectRepository;
+import com.taskflow.repository.TaskRepository;
+import com.taskflow.repository.UserRepository;
+import com.taskflow.service.ProjectService;
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.extension.ExtendWith;
+import org.mockito.InjectMocks;
+import org.mockito.Mock;
+import org.mockito.junit.jupiter.MockitoExtension;
+
+import java.util.List;
+
+import static org.junit.jupiter.api.Assertions.assertEquals;
+import static org.mockito.Mockito.when;
+
+@ExtendWith(MockitoExtension.class)
+class ProgresoProyectosServiceTest {
+
+    @Mock
+    private ProjectRepository projectRepository;
+
+    @Mock
+    private TaskRepository taskRepository;
+
+    @Mock
+    private UserRepository userRepository;
+
+    @InjectMocks
+    private ProjectService service;
+
+    @Test
+    void progresoPorProyecto_ordenaCuentaYRedondea() throws TaskValidationException {
+        Project proyecto1 = new Project(1L, "Plataforma TaskFlow", "d", 1L, null);
+        Project proyecto2 = new Project(2L, "App Móvil", "d", 1L, null);
+        Project proyecto3 = new Project(3L, "Migración Legacy", "d", 1L, null);
+        when(projectRepository.findAll()).thenReturn(List.of(proyecto3, proyecto1, proyecto2));
+        when(taskRepository.findByProjectId(1L)).thenReturn(List.of(
+                tarea(1L, 1L, TaskStatus.DONE),
+                tarea(2L, 1L, TaskStatus.TODO),
+                tarea(3L, 1L, TaskStatus.TODO),
+                tarea(4L, 1L, TaskStatus.TODO),
+                tarea(5L, 1L, TaskStatus.TODO)));
+        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
+                tarea(6L, 2L, TaskStatus.DONE),
+                tarea(7L, 2L, TaskStatus.TODO),
+                tarea(8L, 2L, TaskStatus.TODO)));
+        when(taskRepository.findByProjectId(3L)).thenReturn(List.of());
+
+        assertEquals(List.of(
+                new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
+                new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3),
+                new ProjectProgressResponse(3L, "Migración Legacy", 0, 0, 0.0)),
+                service.progresoPorProyecto());
+    }
+
+    private Task tarea(Long id, Long projectId, TaskStatus status) throws TaskValidationException {
+        return new Task(id, "Tarea " + id, "d", status, Priority.MED, projectId, 1L, null);
+    }
+}


[cost: 0% used · $0.30 left]
```

</details>


---

<sub>8s</sub>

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


[cost: 0% used · $0.30 left]
````

</details>


---

<sub>13s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\controller\\ReportController.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\controller\ReportController.java`

<details>
<summary>25 lines</summary>

```
package com.taskflow.controller;

import com.taskflow.dto.ProjectProgressResponse;
import com.taskflow.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints HTTP de reportes. */
@RestController
@Tag(name = "Reports", description = "Reportes de avance de los proyectos.")
public class ReportController {

    private final ProjectService projectService;

    public ReportController(ProjectService projectService) {
        this.projectService = projectService;
    }

    /** GET /reports/progress — avance de todos los proyectos. */
    @Operation(summary = "Muestra el avance de los proyectos",
            description = "Devuelve el total de tareas, las terminadas y su porcentaje por proyecto.")
    @GetMapping("/reports/progress")
    public List<ProjectProgressResponse> getProgress() {
        return projectService.progresoPorProyecto();
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>13s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\dto\\ProjectProgressResponse.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\dto\ProjectProgressResponse.java`

<details>
<summary>13 lines</summary>

```
package com.taskflow.dto;

/**
 * Avance de un proyecto: total de tareas, tareas terminadas y porcentaje completado.
 */
public record ProjectProgressResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        long doneTasks,
        double percentDone
) {
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>13s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\mapper\\ProjectMapper.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\mapper\ProjectMapper.java`

<details>
<summary>36 lines</summary>

```
package com.taskflow.mapper;

import com.taskflow.dto.ProjectResponse;
import com.taskflow.dto.ProjectProgressResponse;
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

    /** Proyecto y conteos calculados por el servicio -> DTO de avance. */
    public static ProjectProgressResponse aProgreso(Project proyecto, long totalTasks,
                                                     long doneTasks, double percentDone) {
        return new ProjectProgressResponse(proyecto.getId(), proyecto.getName(),
                totalTasks, doneTasks, percentDone);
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

<sub>13s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\service\\ProjectService.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\service\ProjectService.java`

<details>
<summary>130 lines</summary>

```
package com.taskflow.service;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectProgressResponse;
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
import java.util.Comparator;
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

    /** Avance de todos los proyectos, ordenados por id ascendente. */
    public List<ProjectProgressResponse> progresoPorProyecto() {
        return projectRepository.findAll().stream()
                .sorted(Comparator.comparing(Project::getId))
                .map(proyecto -> {
                    List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
                    long totalTasks = tareas.size();
                    long doneTasks = tareas.stream()
                            .filter(ReportService.ES_PENDIENTE.negate())
                            .count();
                    double percentDone = totalTasks == 0
                            ? 0.0
                            : Math.round((doneTasks * 100.0 / totalTasks) * 10.0) / 10.0;
                    return ProjectMapper.aProgreso(proyecto, totalTasks, doneTasks, percentDone);
                })
                .toList();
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

<sub>13s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\test\\java\\com\\taskflow\\slice\\ProgresoProyectosControllerTest.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\test\java\com\taskflow\slice\ProgresoProyectosControllerTest.java`

<details>
<summary>45 lines</summary>

```
package com.taskflow.slice;

import com.taskflow.controller.ReportController;
import com.taskflow.dto.ProjectProgressResponse;
import com.taskflow.security.JwtAuthenticationFilter;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReportController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProgresoProyectosControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void getProgress_devuelve200ConCadaCampo() throws Exception {
        when(projectService.progresoPorProyecto()).thenReturn(List.of(
                new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
                new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3)));

        mockMvc.perform(get("/reports/progress"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectId").value(1))
                .andExpect(jsonPath("$[0].projectName").value("Plataforma TaskFlow"))
                .andExpect(jsonPath("$[0].totalTasks").value(5))
                .andExpect(jsonPath("$[0].doneTasks").value(1))
                .andExpect(jsonPath("$[0].percentDone").value(20.0))
                .andExpect(jsonPath("$[1].projectId").value(2))
                .andExpect(jsonPath("$[1].projectName").value("App Móvil"))
                .andExpect(jsonPath("$[1].totalTasks").value(3))
                .andExpect(jsonPath("$[1].doneTasks").value(1))
                .andExpect(jsonPath("$[1].percentDone").value(33.3));
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>13s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\test\\java\\com\\taskflow\\unit\\ProgresoProyectosServiceTest.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\test\java\com\taskflow\unit\ProgresoProyectosServiceTest.java`

<details>
<summary>57 lines</summary>

```
package com.taskflow.unit;

import com.taskflow.dto.ProjectProgressResponse;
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

@ExtendWith(MockitoExtension.class)
class ProgresoProyectosServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService service;

    @Test
    void progresoPorProyecto_ordenaCuentaYRedondea() throws TaskValidationException {
        Project proyecto1 = new Project(1L, "Plataforma TaskFlow", "d", 1L, null);
        Project proyecto2 = new Project(2L, "App Móvil", "d", 1L, null);
        Project proyecto3 = new Project(3L, "Migración Legacy", "d", 1L, null);
        when(projectRepository.findAll()).thenReturn(List.of(proyecto3, proyecto1, proyecto2));
        when(taskRepository.findByProjectId(1L)).thenReturn(List.of(
                tarea(1L, 1L, TaskStatus.DONE),
                tarea(2L, 1L, TaskStatus.TODO),
                tarea(3L, 1L, TaskStatus.TODO),
                tarea(4L, 1L, TaskStatus.TODO),
                tarea(5L, 1L, TaskStatus.TODO)));
        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
                tarea(6L, 2L, TaskStatus.DONE),
                tarea(7L, 2L, TaskStatus.TODO),
                tarea(8L, 2L, TaskStatus.TODO)));
        when(taskRepository.findByProjectId(3L)).thenReturn(List.of());

        assertEquals(List.of(
                new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
                new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3),
                new ProjectProgressResponse(3L, "Migración Legacy", 0, 0, 0.0)),
                service.progresoPorProyecto());
    }

    private Task tarea(Long id, Long projectId, TaskStatus status) throws TaskValidationException {
        return new Task(id, "Tarea " + id, "d", status, Priority.MED, projectId, 1L, null);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>14s</sub>

### `rg`

**porcentajeCompletadas|ES\_PENDIENTE|SecurityFilterChain|requestMatchers|findByProjectId**

`"porcentajeCompletadas|ES_PENDIENTE|SecurityFilterChain|requestMatchers|findByProjectId" (src\main\java)`

<details>
<summary>84 matches</summary>

```
[grep content: 48 matches across 4 file(s) under C:/Users/hilda/taskflow-copilot-hildaruiz79/src/main/java/com/taskflow; delimited groups]

service/ReportService.java (2 match(es)):
  40- 
  41-     /** Una tarea está pendiente mientras NO esté DONE. '!=' entre enums es seguro. */
  42:     public static final Predicate<Task> ES_PENDIENTE = t -> t.getStatus() != TaskStatus.DONE;
  43- 
  44-     /** Está sin asignar si no tiene responsable. */
  86-      * derived: contar en la BD (countByStatus/count), no traer todo para contarlo; ojo con la trampa long/long (* 100.0).
  87-      */
  88:     public double porcentajeCompletadas() {
  89-         long total = repo.count();
  90-         if (total == 0) {

service/ProjectService.java (6 match(es)):
  30-  *   - Project guarda un ownerId (Long), no un objeto User, así que 'crear' y 'reemplazar' manejan
  31-  *     ese Long. 'crear' construye con id null y la BD asigna el id (IDENTITY).
  32:  *   - 'tareasDe' usa la derived query taskRepository.findByProjectId(id) en vez de filtrar findAll()
  33-  *     con un stream: el filtro lo hace la BD.
  34-  */
  58- 
  59-     /**
  60:      * Las tareas de un proyecto, con la derived query taskRepository.findByProjectId(projectId):
  61-      * el WHERE project_id = ? lo hace
  62-      * la BD (viajan solo las filas del proyecto). "no existe el proyecto" (404) lo decide el
  65-      */
  66-     public List<Task> tareasDe(Long projectId) {
  67:         return taskRepository.findByProjectId(projectId);
  68-     }
  69- 
  70-     /** Resume el total de tareas, sus estados y cuántas están vencidas según el dominio. */
  71-     public ProjectSummaryResponse resumen(Project proyecto) {
  72:         List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
  73-         Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
  74-         for (TaskStatus estado : TaskStatus.values()) {
  88-                 .sorted(Comparator.comparing(Project::getId))
  89-                 .map(proyecto -> {
  90:                     List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
  91-                     long totalTasks = tareas.size();
  92-                     long doneTasks = tareas.stream()
  93:                             .filter(ReportService.ES_PENDIENTE.negate())
  94-                             .count();
  95-                     double percentDone = totalTasks == 0

config/SecurityConfig.java (35 match(es)):
  22- import org.springframework.security.web.AuthenticationEntryPoint;
  23- import org.springframework.security.web.access.AccessDeniedHandler;
  24: import org.springframework.security.web.SecurityFilterChain;
  25- import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
  26- 
  28-  * SecurityConfig — la configuración de seguridad de la API. Reemplaza CADA default de
  29-  * spring-boot-starter-security:
  30:  *   - la SecurityFilterChain por defecto -> nuestra chain con lambda DSL (moderna: el
  31-  *     WebSecurityConfigurerAdapter MURIÓ en Spring Security 6, los tutoriales viejos no compilan);
  32-  *   - el usuario en memoria -> la tabla users (vía JpaUserDetailsService);
  48- 
  49-     /**
  50:      * La SecurityFilterChain. ORDEN de los matchers: de lo específico a lo general, y
  51-      * anyRequest().authenticated() SIEMPRE al final (declararlo antes de un permitAll ->
  52-      * IllegalStateException y la app NI ARRANCA).
  53-      */
  54-     @Bean
  55:     public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
  56-         http
  57-                 // CSRF deshabilitado: protege apps con SESIÓN/cookies (un atacante forja requests que
  82-                         // Solo GET, y solo la raíz o rutas con extensión — el API no usa
  83-                         // extensiones, así que no hay forma de que choquen.
  84:                         .requestMatchers(HttpMethod.GET,
  85-                                 "/", "/*.html", "/css/**", "/js/**", "/favicon.ico").permitAll()
  86-                         // Público: login/registro y las herramientas de doc/consola.
  87:                         .requestMatchers("/auth/**").permitAll()
  88-                         // /info: metadatos del servicio (nombre + versión) — PÚBLICO para el smoke
  89-                         // test de un despliegue (curl http://<host>:8080/info). Sin esta línea
  90-                         // heredaría anyRequest().authenticated() -> 401 sin token, y el smoke test
  91-                         // no podría distinguir "no desplegado" de "desplegado y pidiendo login".
  92:                         .requestMatchers("/info").permitAll()
  93:                         .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
  94:                         .requestMatchers("/h2-console/**").permitAll()
  95-                         // Todo lo demás exige autenticación (sin token -> 401).
  96-                         .anyRequest().authenticated())

repository/TaskRepository.java (5 match(es)):
  27- 
  28-     /** Tareas de un proyecto (por la columna project_id). La consume ProjectService.tareasDe. */
  29:     List<Task> findByProjectId(Long projectId);
  30- 
  31-     /** Combina dos criterios con And: tareas de un asignado en un estado. */

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>22s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\config\\SecurityConfig.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\config\SecurityConfig.java (lines 80-100)`

<details>
<summary>22 lines</summary>

```
                        // .authenticated() devuelve 401 hasta para "/" y el navegador no
                        // llega ni a pintar el login: la UI no se puede servir desde aquí.
                        // Solo GET, y solo la raíz o rutas con extensión — el API no usa
                        // extensiones, así que no hay forma de que choquen.
                        .requestMatchers(HttpMethod.GET,
                                "/", "/*.html", "/css/**", "/js/**", "/favicon.ico").permitAll()
                        // Público: login/registro y las herramientas de doc/consola.
                        .requestMatchers("/auth/**").permitAll()
                        // /info: metadatos del servicio (nombre + versión) — PÚBLICO para el smoke
                        // test de un despliegue (curl http://<host>:8080/info). Sin esta línea
                        // heredaría anyRequest().authenticated() -> 401 sin token, y el smoke test
                        // no podría distinguir "no desplegado" de "desplegado y pidiendo login".
                        .requestMatchers("/info").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        // Todo lo demás exige autenticación (sin token -> 401).
                        .anyRequest().authenticated())
                // Stateless: el servidor no guarda sesión; cada request se autoexplica con su token.
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Sin este entry point, el anónimo recibiría 403; lo forzamos a 401 JSON (la
                // distinción 401 vs 403 depende de esto).

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>22s</sub>

### `view`

**view the file at C:\\Users\\hilda\\taskflow-copilot-hildaruiz79\\src\\main\\java\\com\\taskflow\\service\\ReportService.java.**

`C:\Users\hilda\taskflow-copilot-hildaruiz79\src\main\java\com\taskflow\service\ReportService.java (lines 36-46)`

<details>
<summary>8 lines</summary>

```
        this.repo = repo;
    }

    // ---- Predicados nombrados (se leen como reglas de negocio y se reutilizan en los streams) ----

    /** Una tarea está pendiente mientras NO esté DONE. '!=' entre enums es seguro. */
    public static final Predicate<Task> ES_PENDIENTE = t -> t.getStatus() != TaskStatus.DONE;

    /** Está sin asignar si no tiene responsable. */
    public static final Predicate<Task> SIN_ASIGNAR = t -> t.getAssigneeId() == null;


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>23s</sub>

### `rg`

**@WebMvcTest|@AutoConfigureMockMvc|void getProgress|sinToken|withoutToken|reports/progress**

`"@WebMvcTest|@AutoConfigureMockMvc|void getProgress|sinToken|withoutToken|reports/progress" (src\test\java)`

<details>
<summary>68 matches</summary>

```
[grep content: 26 matches across 9 file(s) under C:/Users/hilda/taskflow-copilot-hildaruiz79/src/test/java/com/taskflow; delimited groups]

integration/SecurityRulesTest.java (2 match(es)):
  29- @SpringBootTest
  30: @AutoConfigureMockMvc
  31- @ActiveProfiles("test")
  56-     @ValueSource(strings = {"/projects", "/tasks", "/projects/1/tasks"})
  57:     void rutaProtegida_sinToken_devuelve401(String ruta) throws Exception {
  58-         mockMvc.perform(get(ruta))

slice/TaskControllerTest.java (5 match(es)):
  43-  * TaskControllerTest — SLICE web. El CRUD no necesita un @SpringBootTest lento: le basta
  44:  * @WebMvcTest. Aquí NO se levanta JPA, ni el seeder, ni la seguridad real: solo la
  45-  * capa web (controller + advice + Jackson + validación). El service es un @MockitoBean.
  47-  * Las 3 anotaciones CLAVE del slice:
  48:  *   1. @WebMvcTest(TaskController.class) -> levanta SOLO la capa web de este controller.
  49-  *   2. @MockitoBean del/los service(s) -> el colaborador ausente, programado con when(...).
  50:  *   3. @AutoConfigureMockMvc(addFilters = false) -> la seguridad NO se prueba en el slice: se prueba
  51-  *      donde vive, en integration/. Sin esto, el slice aplica la seguridad default de Boot y TODO da 401.
  61-  */
  62: @WebMvcTest(TaskController.class)
  63: @AutoConfigureMockMvc(addFilters = false)
  64- class TaskControllerTest {

slice/ProjectSummaryControllerTest.java (2 match(es)):
  24- 
  25: @WebMvcTest(ProjectController.class)
  26: @AutoConfigureMockMvc(addFilters = false)
  27- class ProjectSummaryControllerTest {

integration/ProjectSummarySecurityTest.java (2 match(es)):
  18- @SpringBootTest
  19: @AutoConfigureMockMvc
  20- @ActiveProfiles("test")
  27-     @Test
  28:     void getResumen_sinToken_devuelve401() throws Exception {
  29-         mockMvc.perform(get("/projects/2/summary"))

slice/ProjectControllerTest.java (3 match(es)):
  36-  * ProjectControllerTest — SLICE web. MISMO tratamiento que TaskControllerTest:
  37:  * @WebMvcTest + @MockitoBean del service + addFilters=false + @MockitoBean del filtro JWT.
  38-  *
  47-  */
  48: @WebMvcTest(ProjectController.class)
  49: @AutoConfigureMockMvc(addFilters = false)
  50- class ProjectControllerTest {

integration/InfoControllerTest.java (6 match(es)):
  26- @SpringBootTest
  27: @AutoConfigureMockMvc
  28- @ActiveProfiles("test")
  34-     @Test
  35:     void getInfo_sinToken_devuelve200ConAppYVersion() throws Exception {
  36-         // SIN header Authorization: /info debe ser público (permitAll). Si falta la regla -> 401 y el test cae.

slice/ProgresoProyectosControllerTest.java (4 match(es)):
  20- 
  21: @WebMvcTest(ReportController.class)
  22: @AutoConfigureMockMvc(addFilters = false)
  23- class ProgresoProyectosControllerTest {
  34-     @Test
  35:     void getProgress_devuelve200ConCadaCampo() throws Exception {
  36-         when(projectService.progresoPorProyecto()).thenReturn(List.of(
  39- 
  40:         mockMvc.perform(get("/reports/progress"))
  41-                 .andExpect(status().isOk())

integration/FlujoCompletoE2ETest.java (1 match(es)):
  28- @SpringBootTest
  29: @AutoConfigureMockMvc
  30- @ActiveProfiles("test")

integration/AuthControllerTest.java (1 match(es)):
  25- @SpringBootTest
  26: @AutoConfigureMockMvc
  27- @ActiveProfiles("test")

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>31s</sub>

### Copilot

| # | Gravedad | Archivo:línea | Punto de la checklist | Qué pasa | Qué harías |
|---|---|---|---|---|---|
| 1 | Sugerencia | `src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java:22` | Tests | El slice desactiva los filtros, así que no comprueba que la ruta nueva responda `401` sin token. La configuración actual exige autenticación para rutas no públicas. | Verificar ese caso en una prueba de seguridad o en el smoke test. |

El alcance coincide con la especificación; no se modifican tests existentes. La respuesta, el orden, el cálculo y los casos unitarios requeridos están cubiertos.

**Casos sin test:** `GET /reports/progress` sin token → `401`.

Veredicto: APROBADO

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
