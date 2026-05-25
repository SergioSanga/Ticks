# Ticks Backend - Estándares de Arquitectura

## Arquitectura General

```
┌─────────────────────────────────────────────────────────────────────────┐
│                              CLIENTE                                     │
│                         (Web / Mobile)                                   │
└────────────────────────────────┬────────────────────────────────────────┘
                                 │
                                 ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                         API GATEWAY (:8080)                              │
│  • Punto único de entrada                                                │
│  • Validación JWT                                                        │
│  • Rate Limiting (Redis)                                                 │
│  • Ruteo a microservicios                                                │
│  • Circuit Breaker                                                       │
└────────────────────────────────┬────────────────────────────────────────┘
                                 │
              ┌──────────────────┼──────────────────┐
              │                  │                  │
              ▼                  ▼                  ▼
┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐
│  EUREKA SERVER  │  │      KAFKA      │  │      REDIS      │
│   (Discovery)   │  │  (Eventos Async)│  │     (Cache)     │
│     :8761       │  │      :9092      │  │     :6379       │
└─────────────────┘  └─────────────────┘  └─────────────────┘
              │                  │                  │
              └──────────────────┼──────────────────┘
                                 │
     ┌───────────────┬───────────┴───────────┬───────────────┐
     │               │                       │               │
     ▼               ▼                       ▼               ▼
┌─────────┐   ┌─────────────┐   ┌─────────────────┐   ┌──────────────┐
│  AUTH   │   │   MESSAGE   │   │   WORKSPACE     │   │ NOTIFICATION │
│ :8081   │   │    :8082    │   │     :8083       │   │    :8084     │
├─────────┤   ├─────────────┤   ├─────────────────┤   ├──────────────┤
│PostgreSQL│   │ PostgreSQL  │   │   PostgreSQL    │   │  PostgreSQL  │
│ticks_auth│   │ticks_messages│   │ticks_workspaces │   │ticks_notif   │
│  :5433  │   │    :5434    │   │     :5435       │   │    :5436     │
└─────────┘   └─────────────┘   └─────────────────┘   └──────────────┘
```

## Microservicios y Responsabilidades

| Servicio | Puerto | Base de Datos | Responsabilidad |
|----------|--------|---------------|-----------------|
| **api-gateway** | 8080 | - | Entrada única, JWT, rate limiting, ruteo |
| **eureka-server** | 8761 | - | Service discovery |
| **auth-service** | 8081 | ticks_auth (:5433) | Usuarios, autenticación, JWT, MFA |
| **message-service** | 8082 | ticks_messages (:5434) | Canales, mensajes, WebSocket, archivos |
| **workspace-service** | 8083 | ticks_workspaces (:5435) | Workspaces, tareas, eventos, miembros |
| **notification-service** | 8084 | ticks_notifications (:5436) | Notificaciones, preferencias |

## Estructura de Carpetas por Servicio

```
{service-name}/
├── src/
│   ├── main/
│   │   ├── java/com/ticks/{service}/
│   │   │   ├── {Service}Application.java      # Clase principal
│   │   │   │
│   │   │   ├── config/                        # Configuraciones
│   │   │   │   ├── SecurityConfig.java        # Seguridad Spring
│   │   │   │   ├── SecurityRoutes.java        # Rutas públicas
│   │   │   │   ├── OpenApiConfig.java         # Swagger/OpenAPI
│   │   │   │   └── JwtProperties.java         # Propiedades JWT
│   │   │   │
│   │   │   ├── controller/                    # REST Controllers
│   │   │   │   └── {Entity}Controller.java    # Endpoints HTTP
│   │   │   │
│   │   │   ├── service/                       # Lógica de negocio
│   │   │   │   └── {Entity}Service.java       # Servicios
│   │   │   │
│   │   │   ├── repository/                    # Acceso a datos
│   │   │   │   └── {Entity}Repository.java    # JPA Repositories
│   │   │   │
│   │   │   ├── entity/                        # Entidades JPA
│   │   │   │   └── {Entity}.java              # @Entity
│   │   │   │
│   │   │   ├── dto/                           # Data Transfer Objects
│   │   │   │   ├── request/                   # DTOs de entrada
│   │   │   │   │   └── {Action}Request.java
│   │   │   │   └── response/                  # DTOs de salida
│   │   │   │       └── {Entity}Response.java
│   │   │   │
│   │   │   ├── mapper/                        # Conversión Entity <-> DTO
│   │   │   │   └── {Entity}Mapper.java        # MapStruct
│   │   │   │
│   │   │   ├── exception/                     # Excepciones
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   └── {Custom}Exception.java
│   │   │   │
│   │   │   └── security/                      # Seguridad
│   │   │       ├── JwtService.java            # Manejo JWT
│   │   │       └── UserAuthenticationFilter.java
│   │   │
│   │   └── resources/
│   │       ├── application.yml                # Config principal
│   │       ├── application-dev.yml            # Config desarrollo
│   │       ├── application-prod.yml           # Config producción
│   │       └── application-h2.yml             # Config tests (H2)
│   │
│   └── test/
│       └── java/com/ticks/{service}/          # Tests unitarios
│
├── pom.xml                                    # Dependencias Maven
└── Dockerfile                                 # Imagen Docker
```

## Responsabilidad de cada Carpeta

| Carpeta | Responsabilidad | Ejemplo |
|---------|-----------------|---------|
| **config/** | Configuraciones de Spring | `SecurityConfig.java` |
| **controller/** | Endpoints REST, recibe HTTP, delega a Service | `@RestController`, `@GetMapping` |
| **service/** | Lógica de negocio, transacciones | `@Service`, `@Transactional` |
| **repository/** | Acceso a base de datos | `@Repository`, `extends JpaRepository` |
| **entity/** | Modelos de base de datos | `@Entity`, `@Table` |
| **dto/request/** | Datos que recibe el API | `record LoginRequest(...)` |
| **dto/response/** | Datos que devuelve el API | `record UserResponse(...)` |
| **mapper/** | Conversión Entity <-> DTO | MapStruct `@Mapper` |
| **exception/** | Excepciones personalizadas y handler global | `@ControllerAdvice` |
| **security/** | Filtros, JWT, autenticación | `OncePerRequestFilter` |

## Flujo de una Petición

```
1. Cliente envía: POST /api/users/me/username
                         │
2. API Gateway:          │
   • Valida JWT          │
   • Extrae userId       │
   • Agrega header       │
     X-User-Id: uuid     │
                         ▼
3. auth-service recibe la petición
                         │
                         ▼
4. UserAuthenticationFilter:
   • Lee header X-User-Id
   • Carga User de DB
   • Setea en SecurityContext
                         │
                         ▼
5. UserController:
   @PatchMapping("/me/username")
   public ResponseEntity<UserResponse> updateUsername(
       @AuthenticationPrincipal User user,  ← Usuario del contexto
       @RequestBody UpdateUsernameRequest request
   )
                         │
                         ▼
6. UserService:
   • Valida reglas de negocio
   • Actualiza en DB via Repository
   • Retorna UserResponse via Mapper
                         │
                         ▼
7. Respuesta JSON al cliente
```

## Patrones de Diseño Utilizados

| Patrón | Implementación | Propósito |
|--------|----------------|-----------|
| **Database per Service** | Cada servicio tiene su PostgreSQL | Independencia de datos |
| **API Gateway** | Spring Cloud Gateway | Punto único de entrada |
| **Service Discovery** | Eureka Server | Servicios se encuentran dinámicamente |
| **Circuit Breaker** | Resilience4j | Tolerancia a fallos |
| **Event-Driven** | Kafka | Comunicación asíncrona |
| **DTO Pattern** | request/response DTOs | Separar API de entidades |
| **Repository Pattern** | Spring Data JPA | Abstracción de acceso a datos |

## Comunicación entre Servicios

### Síncrona (HTTP/Feign)
Para consultas que necesitan respuesta inmediata:
```java
@FeignClient(name = "auth-service")
public interface AuthServiceClient {
    @GetMapping("/api/internal/users/{id}")
    UserDTO getUserById(@PathVariable UUID id);
}
```

### Asíncrona (Kafka)
Para eventos que no necesitan respuesta:
```
auth-service publica: USER_CREATED
notification-service consume: envía email de bienvenida
```

## Configuración JWT

Todos los servicios que validan JWT deben usar:

```java
// Decodificación Base64
Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret))

// Clave compartida (via variable de entorno)
application.security.jwt.secret-key: ${JWT_SECRET_KEY}
```

## Perfiles de Configuración

| Perfil | Uso | Eureka | Base de Datos |
|--------|-----|--------|---------------|
| **dev** | Desarrollo local individual | Deshabilitado | PostgreSQL local |
| **h2** | Tests unitarios | Deshabilitado | H2 en memoria |
| **prod** | Producción/Docker | Habilitado | PostgreSQL container |

### Ejecutar en desarrollo:
```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

### Ejecutar tests:
```bash
mvn test  # Usa perfil h2 automáticamente
```

## Convenciones de Código

### Nombrado
- **Clases**: PascalCase (`UserController`, `AuthService`)
- **Métodos/Variables**: camelCase (`getUserById`, `refreshToken`)
- **Constantes**: UPPER_SNAKE_CASE (`JWT_SECRET_KEY`)
- **Paquetes**: lowercase (`com.ticks.auth.service`)

### DTOs
- **Request**: `{Action}Request.java` → `LoginRequest`, `RegisterRequest`
- **Response**: `{Entity}Response.java` → `UserResponse`, `AuthResponse`
- Usar **records** de Java para DTOs inmutables

### Controllers
- Usar `ResponseEntity<T>` para control de status HTTP
- Validar con `@Valid` y anotaciones de Jakarta
- No lógica de negocio, solo delegar a Service

### Services
- `@Transactional` para operaciones de escritura
- `@Transactional(readOnly = true)` para lecturas
- Manejar excepciones de negocio

### Sin comentarios innecesarios
- El código debe ser autoexplicativo
- No comentar lo obvio
- Nombrar bien las variables y métodos

## Seguridad

### API Gateway
- Valida JWT en todas las rutas excepto `/api/auth/**`
- Agrega header `X-User-Id` con el userId del token
- Rate limiting por IP (100 req/s)

### Microservicios
- Leen `X-User-Id` del header (confían en Gateway)
- WebSockets validan JWT directamente (STOMP CONNECT)
- Rutas internas (`/api/internal/**`) solo accesibles entre servicios

## Docker

### Levantar todo:
```bash
docker-compose up -d
```

### Levantar solo infraestructura:
```bash
docker-compose up -d redis kafka zookeeper eureka-server auth-db
```

### Ver logs:
```bash
docker-compose logs -f auth-service
```
