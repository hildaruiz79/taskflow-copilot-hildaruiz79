# Arquitectura de TaskFlow

Esta guía presenta la estructura de la API y sigue la creación de una tarea desde HTTP hasta su
persistencia. El código de producción está bajo `src/main/java/com/taskflow/`; los tests están bajo
`src/test/java/com/taskflow/`.

## Capas y paquetes

- `controller`: adaptadores HTTP. Reciben parámetros y cuerpos, validan la entrada y coordinan los
  servicios. Devuelven DTOs, no entidades JPA. Por ejemplo, `TaskController` y `ProjectController`.
- `service`: casos de uso y coordinación de operaciones. `TaskService` trabaja con tareas y
  `ProjectService` con proyectos; delegan el acceso a datos en repositorios.
- `model`: entidades y tipos del dominio, incluidos `Task`, `Project`, `TaskStatus` y `Priority`.
  Aquí viven las invariantes propias de las entidades.
- `repository`: contratos de acceso a datos basados en Spring Data JPA. `TaskRepository` extiende
  `JpaRepository<Task, Long>`; Spring proporciona su implementación en tiempo de ejecución.
- `dto`: contratos de entrada y salida de la API, como `TaskRequest` y `TaskResponse`. Los DTOs de
  entrada usan Bean Validation.
- `mapper`: conversión explícita entre DTOs y entidades. `TaskMapper` construye nuevas tareas y
  transforma entidades en respuestas.
- `exception`: excepciones de la aplicación y traducción uniforme de errores HTTP mediante
  `GlobalExceptionHandler`.
- `config` y `security`: configuración transversal. `SecurityConfig` declara la cadena de filtros;
  las clases de `security` procesan JWT y reglas de acceso.

## Recorrido de `POST /projects/{projectId}/tasks`

1. `SecurityConfig` exige autenticación para esta ruta. Antes de llegar al controlador, el filtro JWT
   autentica la solicitud si incluye un token válido.
2. `TaskController.createTask` recibe `projectId` de la ruta y el cuerpo como `TaskRequest`. La
   anotación `@Valid` aplica las restricciones de Bean Validation.
3. El controlador consulta `ProjectService.buscarPorId(projectId)`. Si no existe el proyecto, lanza
   `ProjectNotFoundException`, que `GlobalExceptionHandler` convierte en 404.
4. El controlador llama a `TaskService.crear(request, projectId)`. `TaskMapper.aEntidadNueva` combina
   los datos del DTO con el identificador de proyecto de la ruta y crea la entidad mediante
   `Task.crear(...)`.
5. `TaskService` entrega la entidad a `TaskRepository.save`. Spring Data JPA usa la entidad `Task`
   para persistirla en la base de datos y devuelve la instancia con su identificador generado.
6. El controlador convierte el resultado con `TaskMapper.aResponse` y responde `201 Created`, con
   una cabecera `Location` que apunta a `/tasks/{id}` y un cuerpo `TaskResponse`.

Las clases principales de este recorrido están en
`src/main/java/com/taskflow/controller/TaskController.java`,
`src/main/java/com/taskflow/service/TaskService.java`,
`src/main/java/com/taskflow/mapper/TaskMapper.java`,
`src/main/java/com/taskflow/model/Task.java` y
`src/main/java/com/taskflow/repository/TaskRepository.java`. Los contratos de entrada y salida están
en `src/main/java/com/taskflow/dto/TaskRequest.java` y
`src/main/java/com/taskflow/dto/TaskResponse.java`.

## Reglas de negocio

Las reglas intrínsecas de una tarea viven en `Task`, no en el controlador ni duplicadas en el
servicio. `Task.crear(...)` inicia la tarea en `TODO` y rechaza una fecha de vencimiento pasada;
también valida las restricciones del título. El constructor público permite rehidratar una entidad
existente y puede aceptar fechas pasadas. Cambiar una tarea a `DONE` requiere que tenga responsable.
`Task.estaVencida()` considera vencida una tarea cuya fecha ya pasó, excepto si está en `DONE`.

`TaskService` orquesta los casos de uso y persiste sus resultados. Para cambiar el estado, delega la
regla a `Task.setStatus(...)`; si la regla impide el cambio, convierte `TaskValidationException` en
`TaskStateException`, que el manejador global expone como 422. Los errores de validación de la
creación se traducen a 400.

## Seguridad con JWT

`SecurityConfig` configura Spring Security sin sesiones (`STATELESS`) e instala
`JwtAuthenticationFilter` antes del filtro de autenticación de usuario y contraseña. Las rutas
`/auth/**`, `/info`, Swagger, la consola H2 y los recursos estáticos permitidos son públicos; el resto
requiere autenticación. La restricción de borrado de proyectos por propietario o por rol
`ADMIN` se aplica mediante `@PreAuthorize` y `ProjectSecurity`.

El cliente obtiene un token a través del flujo de autenticación gestionado por `AuthService` y lo
envía en la cabecera `Authorization: Bearer <token>`. `JwtService` firma los tokens y verifica su
firma y expiración; el filtro valida el token y establece la autenticación para la solicitud. El
token identifica al usuario mediante el `username` (claim `sub`); el claim de rol es informativo y
la autorización efectiva se basa en los datos de seguridad de la aplicación. La configuración de
seguridad y tokens se encuentra en `src/main/java/com/taskflow/config/SecurityConfig.java`,
`src/main/java/com/taskflow/security/JwtAuthenticationFilter.java` y
`src/main/java/com/taskflow/security/JwtService.java`.

## Organización de los tests

Los tests se agrupan por nivel bajo `src/test/java/com/taskflow/`:

- `unit`: pruebas de servicios y reglas de dominio, normalmente con JUnit 5 y Mockito, sin levantar
  Spring. Ejemplos: `src/test/java/com/taskflow/unit/TaskServiceTest.java` y
  `src/test/java/com/taskflow/unit/TaskValidationTest.java`.
- `slice`: pruebas acotadas a una capa. `@WebMvcTest` cubre controladores y `@DataJpaTest` cubre
  persistencia. Ejemplos: `src/test/java/com/taskflow/slice/TaskControllerTest.java`,
  `src/test/java/com/taskflow/slice/ProjectControllerTest.java` y
  `src/test/java/com/taskflow/slice/TaskRepositoryTest.java`.
- `integration`: pruebas de integración con `@SpringBootTest` y el perfil `test`; por ejemplo,
  `src/test/java/com/taskflow/integration/SecurityRulesTest.java`. Los archivos `*IT.java` usan
  Testcontainers y no forman parte de `mvn test` por defecto.

La suite habitual se ejecuta con `mvn -q test`. No se debe activar la ejecución de tests Docker
(`-Ddocker.tests=true`) si el entorno de desarrollo no está usando Docker.
