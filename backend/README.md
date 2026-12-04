# Enterprise LMS — Backend (Spring Boot 4.2.0)

Enterprise Learning Management System REST API built with **Spring Boot 4.2.0**, **Java 21+**, **Spring Security 7 (JWT + RBAC)**, **Spring Data JPA / Hibernate 7**, **Springdoc OpenAPI / Swagger UI**, **JUnit + Mockito**, and **JaCoCo (>= 95% coverage)**.

## Modules

1. **Authentication & Authorization (`modules/auth`, `security`)**: JWT access & refresh tokens, BCrypt password hashing, `/register`, `/login`, `/refresh`, `/logout`, `/me`, `/change-password`.
2. **User Management (`modules/users`)**: Admin user provisioning, search/filter by role/active status, role assignment (`ADMIN`, `TRAINER`, `LEARNER`), account activation/deactivation.
3. **Course Management (`modules/courses`)**: Course CRUD, levels (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`), lifecycle statuses (`DRAFT`, `PUBLISHED`, `ARCHIVED`), trainer ownership RBAC.
4. **Learner Management (`modules/learners`)**: Course enrollment, drop enrollment, lesson completion tracking, automatic progress percentage calculation.
5. **Content Management (`modules/content`)**: Course modules and lesson content items (`VIDEO`, `DOCUMENT`, `ARTICLE`, `SLIDES`).
6. **Assessments & Reporting (`modules/assessments`)**: Quiz/question authoring, automatic grading on submission, attempt history, platform/course/learner analytics reports.
7. **Administration (`modules/admin`)**: System dashboard telemetry (active profile, database product, entity counts), security & domain audit logs, dynamic system settings.

## Multi-Environment Database Configuration

| Environment | Spring Profile | Database | Config File |
|---|---|---|---|
| **Dev (Default)** | `dev` | H2 (in-memory + `/h2-console`) | `src/main/resources/application-dev.yml` |
| **Dev (File DB)** | `dev-sqlite` | SQLite (`./data/lms-dev.db`) | `src/main/resources/application-dev-sqlite.yml` |
| **Test** | `test` | MySQL 8.x (`lms_test`) | `src/main/resources/application-test.yml` |
| **Stage** | `stage` | PostgreSQL (`lms_stage`) | `src/main/resources/application-stage.yml` |
| **Prod** | `prod` | PostgreSQL (`lms_prod`) | `src/main/resources/application-prod.yml` |

## Running Locally

```bash
# Default dev profile (H2)
mvn spring-boot:run

# Dev with SQLite (ensure ./data directory exists or set SQLITE_DB_PATH)
mvn spring-boot:run -Dspring-boot.run.profiles=dev-sqlite

# Test profile (MySQL)
mvn spring-boot:run -Dspring-boot.run.profiles=test

# Stage / Prod profile (PostgreSQL)
mvn spring-boot:run -Dspring-boot.run.profiles=stage
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

## Swagger / OpenAPI Documentation

Once running on `http://localhost:8080`:
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

Click **Authorize** in Swagger UI and paste the `accessToken` from `POST /api/v1/auth/login` to test every secured endpoint from one place.

## Testing & 95%+ JaCoCo Coverage

```bash
mvn verify
```

`mvn verify` runs all JUnit + Mockito unit tests and Spring Boot MockMvc integration tests (including both H2 and SQLite profiles) and enforces a minimum **95% instruction and line coverage** via `jacoco-maven-plugin`. The HTML report is generated at `target/site/jacoco/index.html`.
