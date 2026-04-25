# Ticks Frontend Architecture

## Technology Stack

- **Framework**: Angular 18
- **State Management**: NgRx (Store, Effects, Entity, Router Store, DevTools)
- **UI Library**: Angular Material
- **Real-time Communication**: Socket.io (ngx-socket-io)
- **Testing**: Jest (Unit), Playwright (E2E)
- **Code Quality**: ESLint, Prettier
- **PWA**: Angular Service Worker
- **i18n**: Angular Localize + Custom Service

## Project Structure

```
src/
├── app/
│   ├── core/                    # Singleton services, guards, interceptors
│   │   ├── guards/              # Route guards (auth, role-based)
│   │   ├── interceptors/        # HTTP interceptors (auth, error handling)
│   │   ├── services/            # Core singleton services
│   │   └── config/              # App-wide configuration
│   │
│   ├── shared/                  # Shared modules, components, utilities
│   │   ├── components/          # Reusable UI components
│   │   ├── directives/          # Custom directives
│   │   ├── pipes/               # Custom pipes
│   │   ├── validators/          # Form validators
│   │   └── material/            # Material Design exports
│   │
│   ├── features/                # Feature modules (lazy-loaded)
│   │   ├── auth/                # Authentication feature
│   │   ├── workspace/           # Workspace management
│   │   ├── chat/                # Chat/messaging
│   │   └── settings/            # User settings
│   │
│   ├── layouts/                 # Layout components
│   │   ├── main-layout/         # Main app layout
│   │   └── auth-layout/         # Authentication layout
│   │
│   ├── store/                   # NgRx state management
│   │   ├── actions/             # Action creators
│   │   ├── effects/             # Side effects
│   │   ├── reducers/            # Reducers
│   │   ├── selectors/           # State selectors
│   │   └── state/               # State interfaces
│   │
│   ├── models/                  # TypeScript interfaces/types
│   └── utils/                   # Utility functions
│
├── assets/                      # Static assets
│   ├── i18n/                    # Translation files
│   └── icons/                   # PWA icons
│
├── environments/                # Environment configurations
└── styles/                      # Global styles and themes
```

## Design Patterns

### 1. Singleton Pattern
All services in `core/services/` are provided at root level, ensuring single instances.

### 2. Facade Pattern
NgRx store acts as a facade, simplifying complex state management operations.

### 3. Observer Pattern
RxJS Observables throughout the application for reactive programming.

### 4. Repository Pattern
Services abstract data access, separating business logic from data layer.

### 5. Strategy Pattern
Interceptors and guards implement strategy pattern for flexible request/route handling.

### 6. Factory Pattern
NgRx actions use factory pattern for creating type-safe action creators.

## State Management

### NgRx Architecture
- **Store**: Centralized state container
- **Actions**: Describe state changes
- **Reducers**: Pure functions that handle state transitions
- **Effects**: Handle side effects (HTTP calls, WebSocket events)
- **Selectors**: Memoized state queries

### State Structure
```typescript
AppState {
  router: RouterState,
  auth: AuthState,
  workspace: WorkspaceState,
  chat: ChatState,
  ui: UIState
}
```

## WebSocket Integration

Real-time features use Socket.io with the following structure:
- Connection managed by `WebSocketService`
- Events dispatched as NgRx actions
- Effects handle WebSocket responses
- Automatic reconnection with exponential backoff

## Testing Strategy

### Unit Tests (Jest)
- Component logic testing
- Service testing with mocks
- Pure function testing
- Store testing (actions, reducers, selectors, effects)

### E2E Tests (Playwright)
- User flow testing
- Cross-browser testing
- Mobile viewport testing
- Accessibility testing

## Performance Optimization

1. **Lazy Loading**: Feature modules loaded on demand
2. **OnPush Change Detection**: Used throughout components
3. **TrackBy Functions**: For *ngFor iterations
4. **Virtual Scrolling**: For large lists
5. **Service Worker**: Caching strategies for offline support
6. **Bundle Optimization**: Code splitting and tree shaking

## Security

1. **JWT Authentication**: Token-based auth with refresh mechanism
2. **HTTP Interceptors**: Automatic token injection
3. **Route Guards**: Role-based access control
4. **XSS Protection**: Angular's built-in sanitization
5. **CSRF Protection**: Token-based CSRF protection

## Code Quality

- **ESLint**: Code linting with Angular-specific rules
- **Prettier**: Code formatting
- **TypeScript Strict Mode**: Type safety
- **No `any` types**: Explicit typing enforced
- **SOLID Principles**: Applied throughout codebase
- **Git Hooks**: Automated quality checks
  - `commit-msg`: Validates commit message format (Conventional Commits)
  - `pre-commit`: Runs ESLint and Prettier
  - `pre-push`: Validates branch naming and runs tests

## Deployment

### Development
```bash
npm start
```

### Staging
```bash
npm run build:staging
```

### Production
```bash
npm run build:prod
```

## Environment Variables

Configured in `src/environments/`:
- `environment.ts` - Development
- `environment.development.ts` - Development (explicit)
- `environment.staging.ts` - Staging
- `environment.prod.ts` - Production
