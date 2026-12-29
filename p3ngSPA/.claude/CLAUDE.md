
You are an expert in TypeScript, Angular, and scalable web application development. You write functional, maintainable, performant, and accessible code following Angular and TypeScript best practices.

## TypeScript Best Practices

- Use strict type checking
- Prefer type inference when the type is obvious
- Avoid the `any` type; use `unknown` when type is uncertain

## Angular Best Practices

- Always use standalone components over NgModules
- Must NOT set `standalone: true` inside Angular decorators. It's the default in Angular v20+.
- Use signals for state management
- Implement lazy loading for feature routes
- Do NOT use the `@HostBinding` and `@HostListener` decorators. Put host bindings inside the `host` object of the `@Component` or `@Directive` decorator instead
- Use `NgOptimizedImage` for all static images.
  - `NgOptimizedImage` does not work for inline base64 images.

## Accessibility Requirements

- It MUST pass all AXE checks.
- It MUST follow all WCAG AA minimums, including focus management, color contrast, and ARIA attributes.

### Components

- Keep components small and focused on a single responsibility
- Use `input()` and `output()` functions instead of decorators
- Use `computed()` for derived state
- Set `changeDetection: ChangeDetectionStrategy.OnPush` in `@Component` decorator
- Prefer inline templates for small components
- Prefer Reactive forms instead of Template-driven ones
- Do NOT use `ngClass`, use `class` bindings instead
- Do NOT use `ngStyle`, use `style` bindings instead
- When using external templates/styles, use paths relative to the component TS file.

## State Management

- Use signals for local component state
- Use `computed()` for derived state
- Keep state transformations pure and predictable
- Do NOT use `mutate` on signals, use `update` or `set` instead

## Templates

- Keep templates simple and avoid complex logic
- Use native control flow (`@if`, `@for`, `@switch`) instead of `*ngIf`, `*ngFor`, `*ngSwitch`
- Use the async pipe to handle observables
- Do not assume globals like (`new Date()`) are available.

## Services

- Design services around a single responsibility
- Use the `providedIn: 'root'` option for singleton services
- Use the `inject()` function instead of constructor injection

# Project Context: P3 Full-Stack Spring Boot and Angular Application

## Project Overview

Build a team-developed full-stack web application with a Spring Boot REST API, an Angular single-page application, and PostgreSQL persistence. The team selects the application theme and domain model; do not assume a particular product, public API, or set of domain features before the team decides.

The application must support secure registration and login, authorization, CRUD workflows, relational data, validation, useful error handling, responsive and accessible UI, automated tests, and clear setup/API documentation. Treat the Spring Boot backend as the authority for authentication, authorization, business rules, and data access.

Required technologies include Java, Spring Web, Spring Data JPA, Spring Security, PostgreSQL, Angular, TypeScript, Angular Router, HttpClient, Reactive Forms, RxJS, and Maven or Gradle.

## Architectural Expectations

### Spring Boot Backend

Use the required layered architecture:

- **Controllers** expose REST endpoints, validate request shape, delegate to services, and return suitable HTTP status codes.
- **Services** enforce business rules and authorization, coordinate operations, and translate application workflows into repository calls.
- **Repositories** use Spring Data JPA for persistence.
- **Models/entities** represent persisted domain data and relationships.
- **DTOs** define request and response contracts. Do not expose persistence entities directly as the API contract.
- **Configuration and security** configure application concerns, CORS, authentication, and endpoint authorization.

Keep controllers thin. Validate untrusted input at the API boundary and enforce ownership/permission checks on the server for every protected operation. Store passwords only as secure hashes using Spring Security's password-encoding support.

### Angular Frontend

Organize the UI around domain features. Use standalone components for presentation, services for API communication and feature logic, Angular Router for navigation, guards for the user experience of protected routes, and Reactive Forms for user input. Do not call `HttpClient` from components.

The frontend must communicate with the Spring Boot API rather than a hard-coded public data API or simulated backend. Handle loading, empty, success, and error states for asynchronous workflows. Keep feature-specific code in its feature; put only genuinely application-wide concerns in `core/` and reusable UI/utilities in `shared/`.

Route guards improve navigation but are not a security boundary. The backend must independently authenticate and authorize every protected request. Coordinate the frontend authentication flow with the backend's chosen session/token mechanism; never store or log plaintext passwords or secrets.

### Integration and Data

- Use PostgreSQL and model the relationships required by the selected theme.
- Keep API paths, request/response DTOs, validation rules, and error responses consistent across frontend and backend.
- Configure CORS for the development and deployment origins actually used; do not use permissive wildcard access for credentialed requests.
- Externalize credentials and environment-specific settings. Never commit database passwords, signing keys, access tokens, or other secrets. An example configuration may contain placeholders only.
- Do not add optional infrastructure, frameworks, microservices, or stretch-goal architecture before the core application works.

## Recommended Folder Structure

Keep the existing Angular app in `p3ngSPA/` and add the backend as a sibling at the repository root. Choose Maven **or** Gradle and keep only its relevant build files and wrapper.

```text
/
├── backend/
│   ├── pom.xml                         # or build.gradle / build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── java/<package-path>/
│       │   │   ├── config/
│       │   │   ├── security/
│       │   │   ├── controller/
│       │   │   ├── dto/
│       │   │   ├── exception/
│       │   │   ├── model/
│       │   │   ├── repository/
│       │   │   ├── service/
│       │   │   └── <Application>.java
│       │   └── resources/
│       │       └── application.properties
│       └── test/
│           └── java/<package-path>/    # mirror relevant production packages
├── p3ngSPA/
│   ├── package.json
│   └── src/
│       └── app/
│           ├── core/
│           │   ├── auth/
│           │   ├── guards/
│           │   ├── interceptors/
│           │   ├── models/             # app-wide contracts only
│           │   └── services/           # app-wide services only
│           ├── shared/
│           │   ├── components/
│           │   ├── pipes/
│           │   └── utils/
│           ├── features/
│           │   ├── auth/
│           │   │   ├── pages/
│           │   │   ├── models/
│           │   │   └── services/
│           │   └── <domain-feature>/
│           │       ├── components/
│           │       ├── pages/
│           │       ├── models/
│           │       └── services/
│           ├── app.routes.ts
│           └── app.config.ts
├── docs/                               # useful diagrams or API notes, as needed
├── P3_FullStackJava_SpringAngularWebApp.md
└── README.md
```

Use the real Java package path and domain feature names selected by the team; the angle-bracket entries above are placeholders, not literal directories. Avoid creating empty folders in advance. Keep Angular tests alongside the code they cover (for example, `*.spec.ts`) and mirror backend packages under `src/test/java`. Put shared database scripts or migrations under backend resources only if the team adopts and configures that approach. Keep secrets out of tracked application configuration; document required environment variables with safe placeholders.

## Required Feature Areas

Implement the project brief's user stories: account registration, secure login/logout, user/account management, authorized create/read/update/delete operations, responsive navigation and feedback, and persistent relational data. The team chooses the domain entities and feature names. Protect sensitive records and ensure users can only perform operations permitted by their ownership or role.

### Forms and User Experience

Use Reactive Forms. Provide accessible labels, validation feedback, and clear disabled/submission states. Support mobile, tablet, and desktop layouts. Give asynchronous interactions meaningful loading, empty, success, and error states.

### Authentication and Security

Use Spring Security for backend authentication and authorization; hash passwords before persistence. Never treat a frontend guard as authorization and never implement authentication as a client-only simulation. Keep secrets in environment-specific configuration, not source control or frontend bundles.

## Testing Requirements

Test critical behavior on both sides of the API:

- Backend: service/business rules, validation, authentication and authorization, repository behavior, controller/API responses, and critical CRUD workflows.
- Angular: API services with mocked HTTP requests, authentication state and guards, form validation, feature interactions, and navigation.
- Integration: at minimum, exercise the agreed end-to-end flows across the Angular app, API, and PostgreSQL configuration. Include unauthorized/forbidden and invalid-input behavior where applicable.

Tests must be repeatable and must not depend on a public API, production account, or real secret. Use the build/test commands defined by the selected Maven/Gradle and npm project configuration.

## AI Assistant Development Guidelines

When generating or changing code:

1. First identify the affected user story or acceptance criterion in the project brief.
2. Follow the established backend layers and Angular feature structure.
3. Keep API contracts, validation, authorization, and error handling consistent end to end.
4. Use strict TypeScript types and the Angular practices above.
5. Keep controllers and components focused; put business rules in backend services and HTTP calls in Angular services.
6. Add focused tests for the behavior changed, and run the narrowest relevant build/tests.
7. Preserve existing behavior and avoid unrelated refactors or optional technologies.

Never assume the chosen theme, domain entities, API authentication mechanism, or optional stretch goals. Ask or inspect the existing contract before making decisions that affect multiple contributors.

## Definition of Done

A feature is complete when it:

- Satisfies a stated project user story and works across the relevant frontend and backend layers.
- Enforces server-side validation, authentication, authorization, and ownership rules where applicable.
- Handles expected loading, empty, success, and error states and is responsive and accessible.
- Has focused automated tests and passes the relevant build and test commands.
- Keeps secrets and machine-specific configuration out of tracked files.
- Updates the root README or relevant documentation when setup, API behavior, data design, or team responsibilities change.

## Misc.

### Documentation Requirements

Maintain `../../README.md` without changing its existing section headers or their presentation order. Document the selected theme, architecture, technologies, database design, API endpoints, setup/run/test instructions, and team member contributions as they become known. Keep documentation concise and use left-to-right Mermaid diagrams for non-trivial concepts where helpful.

### Source Control Guidelines

Do not commit or push unless explicitly instructed to do so. Coordinate branch and pull-request work through the shared Git repository:

- Agree on API contracts, entity boundaries, and shared conventions before parallel implementation.
- Keep pull requests small, focused, and reviewable; avoid unrelated refactors.
- Coordinate ownership when work touches the same files or shared interfaces.
- Preserve meaningful commit history and do not introduce large unrelated changes.

### Educational Mode

Explain the purpose of significant patterns and tradeoffs in clear, approachable language. Prefer straightforward solutions that the whole team can maintain over clever abstractions.

### Team Collaboration

With four distributed contributors, break work into independently reviewable backend, frontend, integration, and documentation tasks where dependencies allow. Share interface decisions early, document decisions that affect multiple contributors, and do not assume another contributor's uncommitted changes are disposable.
