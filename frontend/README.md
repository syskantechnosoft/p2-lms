# Enterprise LMS — Frontend (Next.js + TypeScript)

Modern TypeScript web portal built with **Next.js App Router**, **React 19**, **Jest + React Testing Library (>= 95% coverage)**, and **Playwright E2E tests**.

## Environment Configurations

| Environment | Env File | Default API Base URL |
|---|---|---|
| **Dev** | `.env.development` | `http://localhost:8080/api/v1` |
| **Test** | `.env.test` | `http://localhost:8080/api/v1` |
| **Stage** | `.env.staging` | `https://stage-api.enterpriselms.local/api/v1` |
| **Prod** | `.env.production` | `https://api.enterpriselms.local/api/v1` |

## Pages & Modules

- `/` — Public Enterprise LMS catalog landing page
- `/login` & `/register` — JWT authentication with quick-fill demo accounts (`ADMIN`, `TRAINER`, `LEARNER`)
- `/dashboard` — Role-tailored KPI dashboard
- `/courses` & `/courses/[id]` — Course catalog, creation/publishing (`ADMIN`/`TRAINER`), syllabus (modules & lessons), lesson completion (`LEARNER`)
- `/learners` — Personal enrollments, progress bars, drop course
- `/assessments` — Quiz authoring (`ADMIN`/`TRAINER`), interactive assessment runner with instant auto-grading, attempt history
- `/reports` — Platform and per-course analytics (`ADMIN`/`TRAINER`)
- `/users` — User provisioning, role assignment, account status (`ADMIN` only)
- `/admin` — Environment/DB telemetry, system settings, and security audit logs (`ADMIN` only)

## Running Locally

```bash
npm install
npm run dev
```

Open `http://localhost:3000`.

## Testing (Jest >= 95% Coverage & Playwright E2E)

```bash
# Run Jest unit/component tests with 95% threshold enforcement
npm test

# Production build check
npm run build

# Run Playwright E2E tests (requires backend on :8080 and frontend on :3000)
npx playwright install chromium
npm run test:e2e
```
