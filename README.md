# Green Explorer — AI Travel Studio

Personal travel planning web application built with Spring Boot, Vaadin, PostgreSQL, and an OpenAI-compatible API.

## Features

- Register, sign in, sign out, profile, BCrypt password hashing, and role-based access.
- Manage personal journeys: create, read, edit, delete, search, filter, and sort.
- Generate travel plans with AI, review and edit drafts before saving.
- Destination covers and profile photos with image preview and zoom.
- Read-only administrator directory and journey inspection.
- Interactive travel calendar, departure countdown, estimated budget dashboard, and persistent packing checklist.

AI outputs are suggestions, not live prices or bookings.

## Technology

Java 25 · Spring Boot 4.1.3 · Vaadin 25.3.4 · PostgreSQL · Maven Wrapper · JUnit · H2 2.5.250 (tests) · JaCoCo 0.8.14.

The application separates domain, use cases, adapters, configuration, and UI layers.

## Local setup (Windows PowerShell)

1. Install JDK 25 and PostgreSQL, and create the database `pbo2026_travelplanner`.
2. Copy `.env.example` to `.env` only if `.env` does not already exist. Set the actual database and administrator credentials locally. The administrator password must have at least 8 characters and at most 72 UTF-8 bytes; use a strong, unique password.
3. Set the permitted AI endpoint, key and model if using Generate AI. Manual journey management works without AI credentials.
4. Run:

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.servlet.multipart.max-file-size=2MB --spring.servlet.multipart.max-request-size=3MB"
```

Open `http://localhost:8080/`. Schema initialization creates required tables and the initial administrator. Existing passwords are not reset by changing `.env`.

## Tests and coverage

```powershell
.\mvnw.cmd clean verify
Start-Process ".\target\site\jacoco\index.html"
```

Local JaCoCo result recorded on 28 November 2026:

| Counter | Covered | Total | Coverage |
| --- | ---: | ---: | ---: |
| Instructions | 4279 | 4279 | 100% |
| Branches | 408 | 408 | 100% |
| Lines | 658 | 658 | 100% |
| Methods | 205 | 205 | 100% |
| Classes | 40 | 40 | 100% |

This is the configured JaCoCo scope, excluding `framework/view` and `framework/auth`. UI functional and access-control tests remain important. The result is not a guarantee of absence of defects. Reproduce the result with the coverage gate in `pom.xml`.

## CI/CD

`Jenkinsfile` provides a Linux CI pipeline (requires JDK 25, network access and Maven Wrapper). It executes tests and the configured coverage gate, optionally runs SonarQube analysis and quality gate, then builds the Vaadin production JAR. Enable `RUN_SONAR` only once the Jenkins SonarQube installation named `SonarQube` and its webhook are configured. Optional Trivy scanning requires the executable on the build agent.

This initial CI configuration does not publish or deploy an image. Deployment requires verified Delcom website configuration, registry credentials, persistent PostgreSQL and upload storage, and HTTPS. Never commit `.env`, tokens, real passwords, or personal uploaded images.
