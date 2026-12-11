# Proyecto final · Semana 3 · GitHub Copilot

**Alumno:** `Hilda Maria Ruiz Espinoza` · **Usuario de GitHub:** `hildaruiz79`

## 1. Qué construí

| | Feature | Especificación |
|---|---|---|
| [x] | `GET /reports/progress` — avance por proyecto | [`specs/progress.md`](../specs/progress.md) |

## 2. El pull request

- **URL del PR (mergeado):** `https://github.com/hildaruiz79/taskflow-copilot-hildaruiz79/pull/5`
- **Commit del merge en `main`:** `f36467b (HEAD -> main, origin/main, origin/HEAD) Merge pull request #5 from hildaruiz79/feature/progress`
- **Comentarios de Copilot code review:** `1`

## 3. Cómo lo hice

| Paso | Qué hice | Evidencia |
|---|---|---|
| Rama y spec | `git switch -c feature/progress` y copié la spec a `specs/` | `git log --oneline main..feature/progress` (antes del merge) |
| Implementación | `copilot -p "/crear-endpoint-taskflow …"` con `gpt-6-luna` | `semana3/sesion-implementacion.md` (tiene la línea `Skill "crear-endpoint-taskflow" loaded successfully`) |
| Revisión | agente `revisor` sobre `semana3/proyecto-final.diff` | `semana3/revision.md` (termina con `Veredicto:`) |
| Tests | `mvn test` en verde | `80` |
| Comprobación REST | `verificar.ps1` con `casos-progress.ps1` | sección 5 de este documento |
| Code review | Copilot en el PR | la pestaña *Files changed* del PR |

## 4. Qué hizo el agente y qué corregí yo

| # | Qué hizo mal el agente (archivo) | Quién lo detectó | Cómo quedó corregido |
|---|---|---|---|
| 1 | ``Conflicto de compilación en `target/` provocado por la extensión de Java de VS Code (compiló sin la bandera `-parameters`), causando que Spring enviara `null` a `#id` en `@PreAuthorize` y fallaran 2 tests en `SecurityRulesTest`` | `Copilot desde VS Code` | ``Se ejecutó `mvn clean test` en la terminal para limpiar `target/` y forzar la recompilación con la configuración de Maven. La suite pasó completa en `BUILD SUCCESS``|
| 2 | ``Observación de falta de prueba del 401 sin token en `/reports/progress\` por usar `@AutoConfigureMockMvc(addFilters = false)\` (`ProgresoProyectosControllerTest.java\`)`` | `Copilot code review` | ``Hallazgo falso. Se comprobó que en las pruebas de slice los filtros se desactivan por diseño para aislar el controlador, y la regla del 401 sin token se valida mediante `verificar.ps1\` (`casos-progress.ps1\`). Se contestó y resolvió en el hilo de GitHub sin cambiar código`` |

**Lo que el agente hizo bien a la primera** (una o dos líneas): ``El agente generó correctamente a la primera toda la estructura solicitada (`ProjectProgressResponse`, `ReportController`, `ProjectService` y sus clases de test `ProgresoProyectosServiceTest` y `ProgresoProyectosControllerTest`)``

## 5. Comprobaciones REST

```text
Repositorio: C:\Users\hilda\taskflow-copilot-hildaruiz79
URL de la app: http://127.0.0.1:8080
Empaquetando con Maven (mvn -q package -DskipTests), tarda unos segundos...
App arrancando (PID 9576). Esperando a que /info responda...
App lista en 17 s.
[OK]    GET /tasks/overdue devuelve solo la tarea 7
[OK]    GET /tasks/unassigned devuelve las tareas 4 y 6
[OK]    GET /projects/1/summary
[OK]    GET /projects/2/summary
[OK]    GET /projects/3/summary
[OK]    GET /projects/99/summary responde 404
[OK]    GET /projects/1/summary sin token responde 401
[OK]    GET /reports/progress devuelve los 3 proyectos con la semilla
[OK]    El proyecto 1 se llama «Plataforma TaskFlow»
[OK]    Tras pasar la tarea 1 a DONE, el proyecto 1 queda en 2/5 = 40
[OK]    GET /reports/progress sin token responde 401
App detenida (PID 9576).
[OK]    App apagada: el puerto 8080 ya no responde
RESULTADO: 12/12 OK
```

## 6. Créditos de la semana

| Qué | AI credits |
|---|---|
| Usados en diciembre según github.com (incluye semanas anteriores si usaste Copilot antes) | `42.4` |
| Implementación con la skill (`AI Credits` del PF-2) | `0.99` |
| Revisión del `revisor` (`AI Credits` del PF-3) | `0.41` |
| Correcciones del PF-4 y del PF-6, si hubo (`AI Credits`) | `0` |
