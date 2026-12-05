# Ticks

Ticks is a team collaboration application with workspaces, channels, messaging, and real-time updates. This is a portfolio project, separate from my work at Digital Harbor.

## Architecture

```mermaid
flowchart LR
  Client[Angular client] --> Gateway[API gateway]
  Gateway --> Services[Spring Boot services]
  Services --> Data[(PostgreSQL and Redis)]
  Services --> Events[Kafka and WebSocket]
  Events --> Client
```

The backend includes authentication, workspace, messaging, notification, and file services, plus service discovery and configuration. The frontend uses Angular 18 and NgRx Signals.

## Selected contribution

In the authentication service, password reset and MFA mail delivery was moved to run after the related database transaction commits. Mail retry behavior was covered by tests. See the [technical case study](https://sergiosanga.github.io/en/projects/ticks/) for a scoped explanation and original screen evidence.

## Explore and run

Follow the [backend setup](backend/README.md) for service dependencies, configuration, and tests, and the [frontend setup](frontend/README.md) for Angular scripts. The folders have separate prerequisites; the full stack does not start from one command.
