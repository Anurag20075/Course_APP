# LMS Backend — Development Guidelines

## Technology Stack

- Java 21
- Spring Boot
- Spring Security and JWT
- Spring Data JPA
- MySQL
- Maven

## Development Strategy

- Follow feature-first development.
- Maintain a modular monolith architecture.
- Implement features incrementally.
- Avoid unnecessary architectural complexity.
- Do not introduce dependencies without justification.

## Coding Standards

- Maintain controller, service and repository separation.
- Prefer constructor-based dependency injection.
- Use request and response DTOs for new APIs.
- Validate incoming requests.
- Use appropriate HTTP status codes.
- Enforce business rules in the service layer.
- Use transactions for multi-step database writes.

## Security

- Never expose or commit credentials.
- Never allow public administrator registration.
- Enforce role-based and resource-level authorization.
- Derive resource ownership from authenticated users.
- Do not trust client-supplied user identities.

## Database

- Preserve existing data.
- Use appropriate foreign keys and constraints.
- Avoid unnecessary eager loading.
- Prevent duplicate records at database level.
- Obtain approval before destructive schema changes.

## Testing

- Add focused tests for new business logic.
- Run relevant tests after implementation.
- Report failed tests and environmental blockers.
- Never claim tests passed unless executed successfully.

## Workflow

- Analyze existing code before modifying it.
- Explain significant architectural decisions.
- Avoid unrelated refactoring.
- Preserve existing API contracts where possible.
- Do not automatically commit or push changes.
- Summarize changed files and remaining issues.

## AI Integration

- AI integration is a later development phase.
- Do not introduce AI dependencies prematurely.
- Prefer reusing the existing NeuroStack RAG service.
- Mock external AI providers during automated testing.
- Do not consume Groq or Gemini API quotas without approval.
