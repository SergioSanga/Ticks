# Ticks Frontend

Professional team collaboration platform built with Angular 18.

## Features

- Real-time messaging with WebSocket
- State management with NgRx Signals
- Custom Syncro design system UI
- Progressive Web App (PWA)
- Multi-language support (i18n)
- Comprehensive testing (Jest + Playwright)
- Production-ready architecture

## Prerequisites

- Node.js >= 18.0.0
- npm >= 9.0.0

## Installation

```bash
npm install
```

## Git Hooks Setup

Install git hooks for code quality:

```bash
# Linux/Mac
./.githooks/setup.sh

# Windows
.githooks\setup.bat
```

See [.githooks/README.md](./.githooks/README.md) for details.

## Environment Setup

Copy `.env.example` to `.env`:

```bash
cp .env.example .env
```

See [ENV_SETUP.md](./ENV_SETUP.md) for detailed configuration.

## Development

Start development server with proxy configuration:

```bash
npm start
```

Application runs at `http://localhost:4200/`

## Available Scripts

| Script | Description |
|--------|-------------|
| `npm start` | Start dev server with proxy |
| `npm run build` | Build for development |
| `npm run build:prod` | Build for production |
| `npm run build:staging` | Build for staging |
| `npm test` | Run unit tests with Jest |
| `npm run test:watch` | Run tests in watch mode |
| `npm run test:coverage` | Generate coverage report |
| `npm run e2e` | Run E2E tests with Playwright |
| `npm run lint` | Lint code |
| `npm run lint:fix` | Lint and fix |
| `npm run format` | Format code with Prettier |
| `npm run format:check` | Check code formatting |

## Project Structure

See [ARCHITECTURE.md](./ARCHITECTURE.md) for detailed architecture documentation.

## Testing

### Unit Tests
```bash
npm test
```

### E2E Tests
```bash
npm run e2e
```

## Code Quality

Code is enforced with:
- ESLint for linting
- Prettier for formatting
- TypeScript strict mode
- No `any` types allowed

## Building for Production

```bash
npm run build:prod
```

Build artifacts stored in `dist/`

## Environment Configuration

Environment files located in `src/environments/`:
- `environment.ts` - Development
- `environment.staging.ts` - Staging
- `environment.prod.ts` - Production

## Tech Stack

- Angular 18
- NgRx Signals
- Syncro design system
- Socket.io
- Jest
- Playwright
- TypeScript
- SCSS

## License

Proprietary
