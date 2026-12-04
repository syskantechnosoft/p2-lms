# Enterprise Learning Management System (LMS)

An enterprise-grade, full-stack **Learning Management System (LMS)** built with **Spring Boot 4.2.0** (Java 21+, Spring Security 7 JWT RBAC, Spring Data JPA, Springdoc OpenAPI/Swagger) and a **Next.js / React TypeScript** frontend, supporting **multiple environments** (`dev`, `test`, `stage`, `prod`) with environment-specific databases (**H2 & SQLite** for `dev`, **MySQL** for `test`, **PostgreSQL** for `stage` and `prod`), **Test-Driven Development (TDD)**, **95%+ automated code coverage** across backend and frontend, and **Playwright** end-to-end tests.

---

## Table of Contents

1. [LMS Modules & RBAC Matrix](#lms-modules--rbac-matrix)
2. [Multi-Environment Configuration & Databases](#multi-environment-configuration--databases)
3. [Sample Data for Local Run](#sample-data-for-local-run)
4. [Quick Start (Local Run)](#quick-start-local-run)
5. [Swagger / OpenAPI Documentation](#swagger--openapi-documentation)
6. [Testing & 95%+ Code Coverage](#testing--95-code-coverage)
7. [Architecture Design](#architecture-design)
8. [UML Diagrams](#uml-diagrams)
   - [1. Deployment & System Architecture Diagram](#1-deployment--system-architecture-diagram)
   - [2. Use Case Diagram](#2-use-case-diagram)
   - [3. Domain Class Diagram](#3-domain-class-diagram)
   - [4. Entity Relationship Diagram (ERD)](#4-entity-relationship-diagram-erd)
   - [5. Component Diagram](#5-component-diagram)
   - [6. Sequence Diagrams](#6-sequence-diagrams)
   - [7. State & Activity Diagrams](#7-state--activity-diagrams)
9. [Module READMEs](#module-readmes)

---

## LMS Modules & RBAC Matrix

| Module | Backend Package | Frontend Route(s) | `ADMIN` | `TRAINER` | `LEARNER` |
|---|---|---|---|---|---|
| **1. Authentication & Authorization** | `modules.auth`, `security` | `/login`, `/register` | Full | Full | Full |
| **2. User Management** | `modules.users` | `/users` | Full CRUD, roles, status | List learners, self profile | Self profile only |
| **3. Course Management** | `modules.courses` | `/courses` | Full CRUD & publish all | Create & manage own courses | Browse published courses |
| **4. Learner Management** | `modules.learners` | `/learners` | View/manage all enrollments | View own course enrollments | Self-enroll, track progress, drop |
| **5. Content Management** | `modules.content` | `/courses/[id]` | Manage all modules/lessons | Manage own course content | View syllabus & mark complete |
| **6. Assessments & Reporting** | `modules.assessments` | `/assessments`, `/reports` | Full quizzes + platform reports | Author quizzes + course reports | Take quizzes + personal summary |
| **7. Administration** | `modules.admin` | `/admin` | Dashboard, audit logs, settings | Denied (`403`) | Denied (`403`) |

---

## Multi-Environment Configuration & Databases

| Environment | Backend Profile | Frontend Env File | Database Engine | Hibernate DDL |
|---|---|---|---|---|
| **Dev (In-Memory)** | `dev` (default) | `.env.development` | **H2** (`jdbc:h2:mem:lms_dev`) | `create-drop` |
| **Dev (File DB)** | `dev-sqlite` | `.env.development` | **SQLite** (`jdbc:sqlite:./data/lms-dev.db`) | `update` |
| **Test** | `test` | `.env.test` | **MySQL 8.x** (`jdbc:mysql://localhost:3306/lms_test`) | `update` |
| **Stage** | `stage` | `.env.staging` | **PostgreSQL** (`jdbc:postgresql://localhost:5432/lms_stage`) | `validate` |
| **Prod** | `prod` | `.env.production` | **PostgreSQL** (`jdbc:postgresql://localhost:5432/lms_prod`) | `validate` |

See `.env.example` and `docker-compose.yml` for MySQL and PostgreSQL container setup.

---

## Sample Data for Local Run

When `app.seed.enabled=true` (enabled by default in `dev`, `dev-sqlite`, `test`, `stage`; disabled in `prod`), `DataSeeder` automatically populates:

### Demo User Accounts

| Role | Username | Email | Password | Full Name |
|---|---|---|---|---|
| `ADMIN` | `admin` | `admin@enterpriselms.local` | `Admin@123` | Sarah Jenkins |
| `TRAINER` | `trainer` | `trainer@enterpriselms.local` | `Trainer@123` | Dr. Elena Vance |
| `LEARNER` | `learner` | `learner@enterpriselms.local` | `Learner@123` | Alex Rivera |
| `LEARNER` | `learner2` | `priya@enterpriselms.local` | `Learner@123` | Priya Nair |

### Seeded Domain Entities

- **Courses**:
  - `SPRING-401` — *Enterprise Spring Boot 4 Architecture* (`PUBLISHED`, `ADVANCED`, 18h)
  - `NEXT-301` — *Modern React & Next.js TypeScript* (`PUBLISHED`, `INTERMEDIATE`, 14h)
  - `CLOUD-201` — *Multi-Environment DevOps & PostgreSQL* (`DRAFT`, `BEGINNER`, 10h)
- **Modules & Lessons**: 2 modules and 3 lessons across `SPRING-401` and `NEXT-301`
- **Enrollments**: `learner` enrolled in `SPRING-401` (50% `IN_PROGRESS`), `learner2` enrolled in `NEXT-301` (`ENROLLED`)
- **Assessment**: *Spring Boot 4 & JWT Security Checkpoint* (2 questions, 100 pts, passing score 70%, 1 seeded passing attempt by `learner`)
- **System Settings**: `site.name`, `enrollment.selfEnrollEnabled`, `assessment.defaultPassingScore`, `security.jwtExpirationMinutes`

---

## Quick Start (Local Run)

### 1. Start the Backend (`http://localhost:8080`)

```bash
cd backend
# Default Dev (H2)
mvn spring-boot:run

# Or Dev with SQLite
mvn spring-boot:run -Dspring-boot.run.profiles=dev-sqlite

# Or Test (MySQL) / Stage (PostgreSQL) / Prod (PostgreSQL) after starting docker-compose up -d
mvn spring-boot:run -Dspring-boot.run.profiles=test
```

### 2. Start the Frontend (`http://localhost:3000`)

```bash
cd frontend
npm install
npm run dev
```

Visit **`http://localhost:3000`** and use the quick-fill demo buttons on `/login` (`Admin`, `Trainer`, `Learner`).

---

## Swagger / OpenAPI Documentation

All backend REST endpoints are documented and testable in one place via **Swagger UI**:

- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI 3 Spec**: `http://localhost:8080/v3/api-docs`

To test secured endpoints in Swagger UI:
1. Execute `POST /api/v1/auth/login` with demo credentials (`admin` / `Admin@123`).
2. Copy `data.accessToken` from the response.
3. Click **Authorize** at the top of Swagger UI and paste the token.

---

## Testing & 95%+ Code Coverage

### Backend (JUnit + Mockito + Spring Boot MockMvc + JaCoCo >= 95%)

```bash
cd backend
mvn verify
```

- Runs unit tests (`JwtService`, `CustomUserDetailsService`, `AuthService`, `UserService`, `CourseService`, `ContentService`, `EnrollmentService`, `AssessmentService`, `ReportingService`, `AdminService`, `GlobalExceptionHandler`) and full Spring Boot integration tests against **both H2 (`dev`) and SQLite (`dev-sqlite`)**.
- Enforces **>= 95% instruction and line coverage** via `jacoco-maven-plugin` (`target/site/jacoco/index.html`).

### Frontend (Jest + React Testing Library >= 95%)

```bash
cd frontend
npm test
```

- Runs Jest unit & component tests across all routes, feature views, `AuthContext`, `api.ts`, and `rbac.ts`, enforcing **>= 95% coverage** on statements, branches, functions, and lines.

### End-to-End (Playwright)

```bash
# Terminal 1: Start backend on :8080
cd backend && mvn spring-boot:run

# Terminal 2: Start frontend on :3000
cd frontend && npm run dev

# Terminal 3: Run Playwright suite
cd frontend
npx playwright install chromium
npm run test:e2e
```

---

## Architecture Design

1. **Modular Monolith Backend (`com.lms.enterprise`)**:
   - Clean separation into `common`, `config`, `security`, and 7 domain modules (`auth`, `users`, `courses`, `learners`, `content`, `assessments`, `admin`), each structured into `controller`, `service`, `repository`, `model`, and `dto` layers.
   - Standard `ApiResponse<T>` envelope and centralized `@RestControllerAdvice` (`GlobalExceptionHandler`) returning consistent HTTP status codes (`400`, `401`, `403`, `404`, `409`, `500`).
2. **Stateless JWT & RBAC Security**:
   - `JwtAuthenticationFilter` (`OncePerRequestFilter`) parses `Authorization: Bearer <token>`, validates HMAC-SHA256 signature, expiration, and `type="access"`, and populates `SecurityContextHolder`.
   - Spring Security 7 `@EnableMethodSecurity` (`@PreAuthorize`) plus service-level resource ownership assertions (`assertCanManageCourse`, self-profile vs `ADMIN` checks).
3. **Multi-Database Persistence**:
   - Vendor-neutral JPA mappings (`@GeneratedValue(strategy = GenerationType.IDENTITY)`, standard column lengths, `@PrePersist`/`@PreUpdate` auditing) compatible with **H2**, **SQLite** (`hibernate-community-dialects`), **MySQL**, and **PostgreSQL**.
4. **Typed Next.js TypeScript Frontend**:
   - App Router pages under `src/app/*`, domain views under `src/features/*`, centralized `lmsApi` client (`src/lib/api.ts`), `AuthContext`, and `ProtectedRoute` RBAC wrapper.

---

## UML Diagrams

### 1. Deployment & System Architecture Diagram

```mermaid
flowchart TB
    Browser["User Browser (Admin / Trainer / Learner)"] --> NextUI["Next.js 15 TypeScript UI (:3000)"]
    Browser --> Swagger["Swagger UI (/swagger-ui.html)"]
    NextUI -->|HTTPS / REST + JWT Bearer| SecFilter["Spring Security 7 + JwtAuthenticationFilter (:8080)"]
    Swagger -->|REST + JWT Bearer| SecFilter
    SecFilter --> Controllers["7 Modular REST Controllers"]
    Controllers --> Services["Domain Services + RBAC Guards"]
    Services --> JPA["Spring Data JPA / Hibernate 7"]
    JPA -->|dev| H2[("H2 In-Memory")]
    JPA -->|dev-sqlite| SQLite[("SQLite File DB")]
    JPA -->|test| MySQL[("MySQL 8")]
    JPA -->|stage / prod| Postgres[("PostgreSQL 17")]
```

### 2. Use Case Diagram

```mermaid
flowchart LR
    Admin(["Admin"])
    Trainer(["Trainer"])
    Learner(["Learner"])

    subgraph LMS["Enterprise LMS System"]
        UC1["Login / Register / Refresh JWT"]
        UC2["Manage Users, Roles & Status"]
        UC3["Create, Publish & Archive Courses"]
        UC4["Author Modules & Lesson Content"]
        UC5["Enroll & Track Lesson Progress"]
        UC6["Create & Auto-Grade Assessments"]
        UC7["View Platform & Course Reports"]
        UC8["Inspect Audit Logs & Settings"]
    end

    Admin --> UC1
    Admin --> UC2
    Admin --> UC3
    Admin --> UC4
    Admin --> UC5
    Admin --> UC6
    Admin --> UC7
    Admin --> UC8

    Trainer --> UC1
    Trainer --> UC3
    Trainer --> UC4
    Trainer --> UC6
    Trainer --> UC7

    Learner --> UC1
    Learner --> UC5
    Learner --> UC6
```

### 3. Domain Class Diagram

```mermaid
classDiagram
    class User {
        +Long id
        +String username
        +String email
        +String fullName
        +Role role
        +boolean active
    }
    class Course {
        +Long id
        +String code
        +String title
        +CourseLevel level
        +CourseStatus status
        +int durationHours
    }
    class CourseModule {
        +Long id
        +String title
        +int sortOrder
    }
    class LessonContent {
        +Long id
        +String title
        +ContentType contentType
        +int durationMinutes
    }
    class Enrollment {
        +Long id
        +EnrollmentStatus status
        +int progressPercent
    }
    class LessonProgress {
        +Long id
        +boolean completed
        +Instant completedAt
    }
    class Assessment {
        +Long id
        +String title
        +int passingScore
        +boolean published
    }
    class Question {
        +Long id
        +String prompt
        +String correctOption
        +int points
    }
    class AssessmentAttempt {
        +Long id
        +int scorePercent
        +boolean passed
    }
    class AuditLog {
        +Long id
        +String actorUsername
        +String action
        +String resourceType
    }
    class SystemSetting {
        +Long id
        +String settingKey
        +String settingValue
    }

    User "1" --> "0..*" Course : teaches
    Course "1" --> "0..*" CourseModule : contains
    CourseModule "1" --> "0..*" LessonContent : contains
    User "1" --> "0..*" Enrollment : enrolls
    Course "1" --> "0..*" Enrollment : has
    Enrollment "1" --> "0..*" LessonProgress : tracks
    LessonContent "1" --> "0..*" LessonProgress : completed_in
    Course "1" --> "0..*" Assessment : evaluates
    Assessment "1" --> "1..*" Question : has
    Assessment "1" --> "0..*" AssessmentAttempt : attempted_in
    User "1" --> "0..*" AssessmentAttempt : submits
```

### 4. Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    USERS ||--o{ COURSES : "trains (trainer_id)"
    USERS ||--o{ ENROLLMENTS : "enrolls (learner_id)"
    COURSES ||--o{ ENROLLMENTS : "has (course_id)"
    COURSES ||--o{ COURSE_MODULES : "contains (course_id)"
    COURSE_MODULES ||--o{ LESSON_CONTENTS : "contains (module_id)"
    ENROLLMENTS ||--o{ LESSON_PROGRESS : "records (enrollment_id)"
    LESSON_CONTENTS ||--o{ LESSON_PROGRESS : "tracks (lesson_id)"
    COURSES ||--o{ ASSESSMENTS : "has (course_id)"
    ASSESSMENTS ||--o{ QUESTIONS : "includes (assessment_id)"
    ASSESSMENTS ||--o{ ASSESSMENT_ATTEMPTS : "receives (assessment_id)"
    USERS ||--o{ ASSESSMENT_ATTEMPTS : "takes (learner_id)"
    AUDIT_LOGS {
        bigint id PK
        varchar actor_username
        varchar actor_role
        varchar action
        varchar resource_type
        varchar resource_id
    }
    SYSTEM_SETTINGS {
        bigint id PK
        varchar setting_key UK
        varchar setting_value
    }
```

### 5. Component Diagram

```mermaid
flowchart LR
    subgraph Frontend["Next.js TypeScript App"]
        Pages["App Router Pages"]
        Features["Module Feature Views"]
        AuthCtx["AuthContext & RBAC"]
        ApiClient["Typed API Client (lmsApi)"]
        Pages --> Features --> AuthCtx --> ApiClient
    end

    subgraph Backend["Spring Boot 4.2.0 Modular Monolith"]
        Security["JWT Security Filter & RBAC"]
        AuthMod["Auth Module"]
        UserMod["Users Module"]
        CourseMod["Courses & Content Modules"]
        LearnerMod["Learners Module"]
        AssessMod["Assessments & Reporting Module"]
        AdminMod["Administration Module"]
        Security --> AuthMod
        Security --> UserMod
        Security --> CourseMod
        Security --> LearnerMod
        Security --> AssessMod
        Security --> AdminMod
    end

    ApiClient -->|JSON / Bearer JWT| Security
```

### 6. Sequence Diagrams

#### 6a. JWT Authentication & RBAC Enforcement

```mermaid
sequenceDiagram
    actor User
    participant UI as Next.js Frontend
    participant Filter as JwtAuthenticationFilter
    participant Auth as AuthController / AuthService
    participant DB as Database

    User->>UI: Enter credentials & Sign In
    UI->>Auth: POST /api/v1/auth/login
    Auth->>DB: Load User & verify BCrypt hash
    DB-->>Auth: User + Role (ADMIN/TRAINER/LEARNER)
    Auth-->>UI: 200 OK { accessToken, refreshToken, user }
    UI->>UI: Store JWT & User in AuthContext
    UI->>Filter: GET /api/v1/admin/dashboard (Bearer token)
    Filter->>Filter: Validate JWT signature & expiry
    Filter->>Filter: Check @PreAuthorize("hasRole('ADMIN')")
    alt Authorized (ADMIN)
        Filter-->>UI: 200 OK { dashboard metrics }
    else Unauthorized Role (LEARNER)
        Filter-->>UI: 403 Forbidden { Access denied }
    end
```

#### 6b. Learning Lifecycle: Enrollment, Content Completion & Auto-Graded Assessment

```mermaid
sequenceDiagram
    actor Learner
    participant UI as Next.js UI
    participant Enroll as EnrollmentController
    participant Assess as AssessmentController
    participant DB as Database

    Learner->>UI: Click Enroll on Published Course
    UI->>Enroll: POST /api/v1/enrollments { courseId }
    Enroll->>DB: Save Enrollment (ENROLLED, 0%)
    Enroll-->>UI: 201 Created

    Learner->>UI: Mark Lesson Complete
    UI->>Enroll: POST /api/v1/enrollments/{id}/lessons/{lessonId}/complete
    Enroll->>DB: Save LessonProgress & recalculate progressPercent
    Enroll-->>UI: 200 OK { progressPercent: 100, status: COMPLETED }

    Learner->>UI: Submit Quiz Answers
    UI->>Assess: POST /api/v1/assessments/{id}/submit { answers }
    Assess->>DB: Grade against Question.correctOption & save Attempt
    Assess-->>UI: 201 Created { scorePercent: 100, passed: true }
```

### 7. State & Activity Diagrams

#### Course Lifecycle State Diagram

```mermaid
stateDiagram-v2
    [*] --> DRAFT : Trainer/Admin creates course
    DRAFT --> PUBLISHED : Publish course
    PUBLISHED --> ARCHIVED : Archive course
    ARCHIVED --> PUBLISHED : Re-publish course
```

#### Enrollment Lifecycle State Diagram

```mermaid
stateDiagram-v2
    [*] --> ENROLLED : Learner enrolls in published course
    ENROLLED --> IN_PROGRESS : First lesson completed (< 100%)
    IN_PROGRESS --> COMPLETED : All lessons completed (100%)
    ENROLLED --> COMPLETED : Single-lesson course completed (100%)
    ENROLLED --> DROPPED : Learner drops course
    IN_PROGRESS --> DROPPED : Learner drops course
```

---

## Module READMEs

- **Backend Documentation**: [backend/README.md](backend/README.md)
- **Frontend Documentation**: [frontend/README.md](frontend/README.md)
