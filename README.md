# Ticks Backend

Backend de la aplicación Ticks - Sistema de comunicación y gestión de proyectos en tiempo real.

## Tecnologías

| Tecnología | Versión |
|------------|---------|
| Java | 21 |
| Spring Boot | 3.2.5 |
| Spring Cloud | 2023.0.1 |
| PostgreSQL | 16 |
| Redis | 7 |
| Apache Kafka | 7.6.0 |
| WebSocket | STOMP over SockJS |
| Docker | 24+ |

## Dependencias principales

| Librería | Versión | Uso |
|----------|---------|-----|
| JJWT | 0.12.6 | JSON Web Tokens |
| MapStruct | 1.5.5 | Mapeo Entity/DTO |
| Lombok | 1.18.32 | Reducción de boilerplate |
| Resilience4j | - | Circuit Breaker |

## Arquitectura

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   Cliente   │────▶│ API Gateway │────▶│   Eureka    │
└─────────────┘     │   :8080     │     │   :8761     │
                    └──────┬──────┘     └─────────────┘
                           │
       ┌───────────────────┼───────────────────┐
       │                   │                   │
       ▼                   ▼                   ▼
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│    Auth     │     │   Message   │     │  Workspace  │
│   :8081     │     │   :8082     │     │   :8083     │
└─────────────┘     └─────────────┘     └─────────────┘
       │                   │                   │
       ▼                   ▼                   ▼
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│  PostgreSQL │     │  PostgreSQL │     │  PostgreSQL │
│   :5433     │     │   :5434     │     │   :5435     │
└─────────────┘     └─────────────┘     └─────────────┘
```

## Microservicios

| Servicio | Puerto | Descripción |
|----------|--------|-------------|
| api-gateway | 8080 | Punto de entrada, JWT, rate limiting |
| eureka-server | 8761 | Service discovery |
| auth-service | 8081 | Autenticación, usuarios, MFA |
| message-service | 8082 | Mensajes, canales, WebSocket |
| workspace-service | 8083 | Workspaces, tareas, eventos |
| notification-service | 8084 | Notificaciones push/email |

## Infraestructura

| Componente | Puerto | Uso |
|------------|--------|-----|
| PostgreSQL | 5433-5436 | Base de datos por servicio |
| Redis | 6379 | Cache, rate limiting, sesiones |
| Kafka | 9092 | Eventos asíncronos entre servicios |
| Zookeeper | 2181 | Coordinación de Kafka |
| MailHog | 8025 | Testing de emails en desarrollo |
| Jenkins | 8090 | CI/CD (perfil `ci`) - pipelines por servicio |
| SonarQube | 9002 | Análisis estático de código (perfil `ci`) |

## Requisitos previos

- Java 21
- Maven 3.9+
- Docker y Docker Compose
- Git

### Instalación de requisitos (Windows)

```powershell
# Java 21
choco install temurin21 -y

# Maven
choco install maven -y

# Docker Desktop
choco install docker-desktop -y
```

## Ejecución

### Opción 1: Docker Compose (Recomendado)

Levanta todo el sistema:

```bash
docker-compose up -d
```

Verificar que todo esté corriendo:

```bash
docker-compose ps
```

### Opción 2: Desarrollo local

#### 1. Levantar infraestructura

```bash
docker-compose up -d auth-db redis kafka zookeeper eureka-server
```

#### 2. Ejecutar un servicio individual

```powershell
cd auth-service
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

#### 3. Ejecutar con Gateway (necesita Eureka)

Terminal 1 - Auth Service:
```powershell
cd auth-service
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.9.10-hotspot"
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Terminal 2 - API Gateway:
```powershell
cd api-gateway
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Endpoints principales

### Auth Service (via Gateway)

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | /api/auth/register | Registrar usuario |
| POST | /api/auth/login | Iniciar sesión |
| POST | /api/auth/refresh | Refrescar token |
| POST | /api/auth/logout | Cerrar sesión |
| GET | /api/users/me | Obtener usuario actual |
| PATCH | /api/users/me/username | Actualizar username |
| DELETE | /api/users/me | Eliminar cuenta |

### WebSocket (Message Service)

| Endpoint | Protocolo | Uso |
|----------|-----------|-----|
| /ws/messages | STOMP over WebSocket | Mensajería en tiempo real |

### Ejemplos con cURL

**Registro:**
```bash
curl -X POST http://localhost:8080/api/auth/register -H "Content-Type: application/json" -d "{\"username\":\"usuario\",\"email\":\"usuario@email.com\",\"password\":\"12345678\",\"name\":\"Usuario Test\"}"
```

**Login:**
```bash
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"email\":\"usuario@email.com\",\"password\":\"12345678\"}"
```

**Obtener usuario (con token):**
```bash
curl -X GET http://localhost:8080/api/users/me -H "Authorization: Bearer <ACCESS_TOKEN>"
```

## Tests

### Ejecutar tests de un servicio

```bash
cd auth-service
mvn test
```

### Ejecutar tests específicos

```powershell
mvn test "-Dtest=AuthControllerTest,UserControllerTest"
```

## Estructura del proyecto

```
ticks-backend/
├── api-gateway/           # API Gateway
├── eureka-server/         # Service Discovery
├── auth-service/          # Autenticación
├── message-service/       # Mensajería
├── workspace-service/     # Workspaces
├── notification-service/  # Notificaciones
├── docs/                  # Documentación
│   ├── ARCHITECTURE_STANDARDS.md
│   └── CODE_STYLE_JAVA.md
├── docker-compose.yml     # Orquestación Docker
└── README.md
```

## Variables de entorno

| Variable | Descripción | Default |
|----------|-------------|---------|
| JWT_SECRET_KEY | Clave para firmar JWT | (dev key) |
| DB_HOST | Host de PostgreSQL | localhost |
| DB_PORT | Puerto de PostgreSQL | 5432 |
| DB_USERNAME | Usuario de DB | postgres |
| DB_PASSWORD | Password de DB | postgres |
| EUREKA_SERVER_URL | URL de Eureka | http://localhost:8761/eureka/ |
| KAFKA_BOOTSTRAP_SERVERS | Servidores Kafka | localhost:9092 |
| REDIS_HOST | Host de Redis | localhost |
| REDIS_PORT | Puerto de Redis | 6379 |

## Perfiles de configuración

| Perfil | Uso | Comando |
|--------|-----|---------|
| dev | Desarrollo local | `-Dspring-boot.run.profiles=dev` |
| h2 | Tests con H2 | Automático en tests |
| prod | Producción/Docker | `-Dspring-boot.run.profiles=prod` |

## URLs útiles

| Servicio | URL |
|----------|-----|
| Eureka Dashboard | http://localhost:8761 |
| API Gateway | http://localhost:8080 |
| Auth Service | http://localhost:8081 |
| Message Service | http://localhost:8082 |
| Workspace Service | http://localhost:8083 |
| Notification Service | http://localhost:8084 |
| MailHog (emails dev) | http://localhost:8025 |

## Comandos útiles

```bash
# Ver logs de un servicio
docker-compose logs -f auth-service

# Reiniciar un servicio
docker-compose restart auth-service

# Detener todo
docker-compose down

# Detener y eliminar volúmenes (reset DB)
docker-compose down -v

# Reconstruir imágenes
docker-compose build --no-cache

# Ver estado de los servicios
docker-compose ps
```

## Documentación adicional

- [Estándares de Arquitectura](docs/ARCHITECTURE_STANDARDS.md)
- [Estilo de Código Java](docs/CODE_STYLE_JAVA.md)

## Contribución

1. Crear rama desde `develop`: `git checkout -b feature/mi-feature`
2. Hacer commits siguiendo convención: `feat:`, `fix:`, `docs:`, etc.
3. Crear Merge Request hacia `develop`
