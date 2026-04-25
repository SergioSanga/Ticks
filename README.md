# Ticks API

Real-time communication platform backend (Slack/Teams clone).

## Tech Stack

- Java 21
- Spring Boot 3.5
- MySQL 8
- Redis
- WebSocket (STOMP)
- JWT Authentication

## Requirements

- Java 21+
- Maven 3.9+
- Docker & Docker Compose

## Quick Start

### Option A: Development (recommended)

```bash
# 1. Start infrastructure only
docker-compose up -d

# 2. Run app locally (hot reload, fast iteration)
./mvnw spring-boot:run
```

### Option B: Full Docker

```bash
# Start everything (infra + app)
docker-compose --profile full up -d

# Stop everything
docker-compose --profile full down
```

### 3. Access

- API: http://localhost:8080/api
- Swagger UI: http://localhost:8080/api/swagger-ui.html
- H2 Console (dev): http://localhost:8080/api/h2-console

## Environment Variables

Copy `.env.example` to `.env` and configure:

```bash
cp .env.example .env
```

## Project Structure

```
src/main/java/com/ticks/
├── config/                 # Spring configurations
├── shared/                 # Shared kernel
│   ├── domain/            # Base classes, exceptions, events
│   └── infrastructure/    # Security, persistence, web
└── modules/               # Feature modules (DDD)
    ├── auth/
    ├── user/
    ├── workspace/
    ├── channel/
    ├── message/
    ├── thread/
    ├── reaction/
    ├── notification/
    ├── task/
    └── search/
```
