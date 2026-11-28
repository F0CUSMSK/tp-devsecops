# Democyber — Production-Grade Spring Boot DevSecOps Project

`democyber` (`com.example:democyber`) is a hardened Spring Boot 3.3.0 (Java 17) REST API demonstrating an end-to-end **Shift-Left DevSecOps** lifecycle: secret scanning, SAST, SCA, container linting and scanning, DAST, SPDX SBOM generation, and Prometheus/Grafana observability.

## Architecture & Capabilities

- **Application (`Spring Boot 3.3.0`, `Java 17`, `Maven`):**
  - Public endpoints: `GET /` and `GET /actuator/health`.
  - Authenticated CRUD API (`/api/tasks` with `GET`, `POST`, `PUT`, `DELETE`) backed by **Spring Data JPA** and **H2** in-memory database, Bean Validation (`spring-boot-starter-validation`), and structured JSON error handling.
  - **Spring Security** with stateless HTTP Basic Auth (credentials injected exclusively via environment variables `APP_SECURITY_USERNAME` and `APP_SECURITY_PASSWORD`) and hardened HTTP response headers (`Content-Security-Policy`, `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`, `Permissions-Policy`, `Cross-Origin-*`).
  - **Testing & Coverage:** JUnit 5, Mockito, MockMvc integration tests, and **JaCoCo** XML coverage reporting.
- **Containerization:** Multi-stage, Hadolint-compliant `Dockerfile` using pinned Temurin JDK/JRE 17 images, non-root execution (`USER 1001`), and a built-in `HEALTHCHECK`.
- **Observability:** Spring Boot Actuator + Micrometer Prometheus metrics scraped by **Prometheus** and visualized in pre-provisioned **Grafana**.

## Shift-Left DevSecOps Pipeline

```mermaid
flowchart LR
    A["Push / PR / Weekly Schedule"] --> B["Job 1: Secret Scan<br/>(Gitleaks + SARIF)"]
    B --> C1["PR Dependency Review<br/>(High CVEs & Licenses)"]
    B --> C2["CodeQL SAST<br/>(Java Security-Extended)"]
    B --> C3["Build, Test, SAST & SCA/IaC<br/>(JDK 17, JaCoCo, SonarCloud, Trivy FS & Config)"]
    C2 --> D["Container Lint & Build<br/>(Hadolint + Docker Buildx)"]
    C3 --> D
    D --> E["Trivy Image Scan<br/>(CRITICAL/HIGH + SARIF)"]
    E --> F["Hardened DAST<br/>(Read-Only Container + OWASP ZAP)"]
    F --> G["SBOM<br/>(Syft SPDX Artifact)"]
    G --> H{"Push to main?"}
    H -- Yes --> I["Publish to Docker Hub<br/>(:sha, :latest) + SLSA Provenance"]
    H -- No --> J["Pipeline Complete"]
```

## Required GitHub Actions Secrets

Configure the following repository secrets under **Settings → Secrets and variables → Actions**:

| Secret Name | Purpose |
| --- | --- |
| `SONAR_TOKEN` | Authentication token for SonarCloud analysis |
| `SONAR_PROJECT_KEY` | SonarCloud project key |
| `SONAR_ORG` | SonarCloud organization key |
| `DOCKERHUB_USERNAME` | Docker Hub username for publishing images |
| `DOCKERHUB_TOKEN` | Docker Hub access token for publishing images |

## Running Locally

### 1. Run Unit & Integration Tests (with JaCoCo Coverage)

```bash
mvn -B test
```

The JaCoCo XML coverage report is generated at `target/site/jacoco/jacoco.xml`.

### 2. Run the Spring Boot Application Directly

Set the Basic Auth environment variables before starting the app:

**Linux / macOS:**
```bash
export APP_SECURITY_USERNAME=democyber
export APP_SECURITY_PASSWORD=change-me-local-secret
mvn spring-boot:run
```

**Windows (PowerShell):**
```powershell
$env:APP_SECURITY_USERNAME = "democyber"
$env:APP_SECURITY_PASSWORD = "change-me-local-secret"
mvn spring-boot:run
```

### 3. Run the Full Observability Stack (App + Prometheus + Grafana)

1. Copy `.env.example` to `.env` and set your local passwords:
   ```bash
   cp .env.example .env
   ```
2. Build and start all services:
   ```bash
   docker compose up --build
   ```
3. Access the services:
   - **Application Root (public):** `http://localhost:8080/`
   - **Health Check (public):** `http://localhost:8080/actuator/health`
   - **Tasks CRUD API (Basic Auth):** `http://localhost:8080/api/tasks`
   - **Prometheus Metrics (Basic Auth):** `http://localhost:8080/actuator/prometheus`
   - **Prometheus UI:** `http://localhost:9090`
   - **Grafana UI:** `http://localhost:3000` (Prometheus datasource is pre-provisioned as default)

### 4. Example API Calls

```bash
# Public health check
curl -i http://localhost:8080/actuator/health

# Create a task (authenticated)
curl -u "$APP_SECURITY_USERNAME:$APP_SECURITY_PASSWORD" \
  -H "Content-Type: application/json" \
  -d '{"title":"Verify ZAP scan","description":"Ensure security headers pass","status":"IN_PROGRESS"}' \
  http://localhost:8080/api/tasks

# List tasks
curl -u "$APP_SECURITY_USERNAME:$APP_SECURITY_PASSWORD" http://localhost:8080/api/tasks
```
