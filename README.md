# JobPilot

> **JobPilot** is an AI-powered job application tracking and resume intelligence platform designed for software engineering candidates, new graduates, and career transitioners. It streamlines the job hunt by parsing resumes, extracting structured skill taxonomies, computing hybrid semantic and deterministic match scores against target job descriptions, identifying critical skill gaps, and managing recruitment pipelines via an interactive status workflow and analytics dashboard.

---

## Architecture Overview

```mermaid
flowchart TD
    subgraph Client["Client Tier"]
        Browser["Web Browser"]
    end

    subgraph ReverseProxy["Edge / Reverse Proxy Tier"]
        Nginx["Nginx Web Server\n(Port 3000 / Internal 80)\n- Serves React SPA\n- Gzip Compression\n- client_max_body_size 10M"]
    end

    subgraph AppTier["Application Tier"]
        Backend["Spring Boot 3.3 Backend Monolith\n(Port 8080 - Java 21 Temurin)\n- Stateless JWT Security (BCrypt + Secret Key)\n- Document Extraction (PDFBox, Apache POI)\n- State Machine & Workflow Management\n- Actuator & OpenAPI / Swagger"]
    end

    subgraph AIService["AI & Intelligence Subsystem"]
        AiFacade["AiClient Abstraction\n(AiClientFactory)"]
        MockAI["MockAiClient\n(Offline Deterministic)"]
        OpenAI["OpenAiClient\n(gpt-4o-mini)"]
        Gemini["GeminiAiClient\n(gemini-1.5-flash)"]
        AiFacade --> MockAI
        AiFacade --> OpenAI
        AiFacade --> Gemini
    end

    subgraph DataTier["Data & Cache Tier"]
        Postgres[("PostgreSQL 16\n(Port 5432 / DB: jobpilot_db)\n- Flyway Migrations\n- JSONB Schemas & Indexes")]
        RedisCache[("Redis 7 Cache\n(Port 6379)\n- Token Revocation Blacklist\n- AI Match & Extraction Cache")]
        UploadVolume[("Persistent File Volume\n(/app/uploads)")]
    end

    Browser -->|HTTP Requests| Nginx
    Nginx -->|Static Assets & SPA Routing| Browser
    Nginx -->|/api/* & /actuator/*| Backend
    Backend -->|CRUD & Auditing| Postgres
    Backend -->|Caching & Revocations| RedisCache
    Backend -->|Binary Resume Storage| UploadVolume
    Backend -->|AI Parsing & Matching| AiFacade
```

---

## Key Features

1. **Intelligent Resume Ingestion & Parsing:**
   - Supports `.pdf` and `.docx` document formats up to 5MB.
   - Rigorous MIME-type and magic byte inspection (`%PDF-`, `PK\x03\x04`).
   - Server-side document text extraction using **Apache PDFBox** and **Apache POI**.
   - Structured AI classification into Categorized Skills (Languages, Frameworks, Databases, Cloud/DevOps, Tools), Experience Highlights, Strengths, and Actionable Areas for Improvement.
   - Primary resume designation and direct binary resume download.

2. **Target Job Management & Auto-Extraction:**
   - Complete CRUD tracking of job postings with title, company, location, work mode (Remote/Hybrid/Onsite), employment type, salary ranges, and job URLs.
   - Automated skill requirement extraction from raw job descriptions.

3. **Hybrid Resume-to-Job Matching Engine:**
   - Computes deterministic skill overlap (50%), AI contextual analysis (35%), and experience/seniority fit (15%).
   - Surfaces overall match score (0–100%), qualitative grade (`EXCELLENT`, `STRONG`, `MODERATE`, `WEAK`), matched skill badges, missing skill badges, and bullet optimization suggestions.
   - Persistent match history cached in Redis and PostgreSQL.

4. **Interactive Application Kanban Pipeline:**
   - Multi-stage pipeline: `WISHLIST` $\rightarrow$ `APPLIED` $\rightarrow$ `SCREENING` $\rightarrow$ `INTERVIEWING` $\rightarrow$ `OFFER` / `ACCEPTED` / `REJECTED` / `WITHDRAWN`.
   - Immutable audit logging on status transitions via `ApplicationTimeline`.
   - Multi-round interview scheduler supporting Technical, System Design, Behavioral, and HR loops.

5. **Analytics & Funnel Dashboard:**
   - Real-time conversion funnel metrics and stage drop-off analysis.
   - Aggregated skill demand frequency counter across saved jobs vs primary resume.
   - Application submission velocity trends over weekly and monthly periods.
   - Actionable KPI cards and upcoming interview schedule feed.

6. **Multi-Tenant Security & Isolation:**
   - Stateless JWT authentication with short-lived access tokens (15 minutes) and Redis-backed refresh token rotation (7 days).
   - Strict data isolation ensuring every resume, job, application, interview, and analytics query is scoped strictly to the authenticated `user_id`.

---

## Technology Stack

| Layer | Technologies |
|---|---|
| **Backend Framework** | Java 21, Spring Boot 3.3.5, Spring Data JPA, Spring Security 6, Spring Validation |
| **Database & Cache** | PostgreSQL 16 Alpine, Redis 7 Alpine, Flyway Database Migrations |
| **Document Processing** | Apache PDFBox 3.0.3, Apache POI 5.3.0 |
| **AI Integration** | Pluggable `AiClient` (Mock, OpenAI GPT-4o-mini, Google Gemini 1.5 Flash) |
| **API & Documentation** | Springdoc OpenAPI 2.6.0 (Swagger UI), Spring Boot Actuator |
| **Frontend SPA** | React 18, TypeScript 5.6, Vite 5.4, Tailwind CSS 3.4, Lucide React |
| **Testing** | JUnit 5, Mockito, AssertJ, Testcontainers, Vitest, React Testing Library |
| **Containerization** | Docker, Docker Compose, Multi-stage Dockerfiles, Nginx 1.27 Alpine |

---

## Directory Structure

```
02-jobpilot/
├── docker-compose.yml           # Unified multi-container orchestration definition
├── PLAN.md                      # Comprehensive project plan and milestone specifications
├── README.md                    # System documentation and architecture guide
├── .gitignore                   # Workspace git ignore configuration
├── backend/
│   ├── Dockerfile               # Multi-stage Eclipse Temurin JDK/JRE 21 Dockerfile
│   ├── .dockerignore            # Docker build context exclusions
│   ├── .env.example             # Backend environment variable template
│   ├── pom.xml                  # Maven build configuration
│   └── src/
│       ├── main/
│       │   ├── java/com/jobpilot/
│       │   │   ├── JobPilotApplication.java
│       │   │   ├── config/      # Security, Redis, OpenAPI, Auditing, Storage
│       │   │   ├── controller/  # Auth, Resume, Job, Match, Application, Interview, Dashboard, Analytics
│       │   │   ├── dto/         # Type-safe Request and Response records
│       │   │   ├── model/       # JPA Entities (User, Resume, Job, Application, etc.)
│       │   │   ├── repository/  # Spring Data JPA interfaces
│       │   │   ├── service/     # Business logic, state machines, storage services
│       │   │   ├── extractor/   # PDF and DOCX text extraction engines
│       │   │   ├── ai/          # AI client abstraction and provider implementations
│       │   │   ├── security/    # JWT token provider, filters, user details
│       │   │   └── util/        # Skill taxonomy, file validation, text utilities
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-local.yml
│       │       ├── application-docker.yml
│       │       └── db/migration/V1__init_schema.sql
│       └── test/                # Unit and Testcontainers integration test suites (206 tests)
└── frontend/
    ├── Dockerfile               # Multi-stage Node 20 / Nginx Alpine Dockerfile
    ├── nginx.conf               # Production Nginx reverse proxy and SPA routing
    ├── .dockerignore            # Frontend Docker build exclusions
    ├── .env.example             # Frontend environment variable template
    ├── package.json             # NPM dependencies and scripts
    ├── tsconfig.json            # TypeScript compiler configuration
    ├── vite.config.ts           # Vite dev server and proxy configuration
    ├── tailwind.config.js       # Tailwind CSS styling configuration
    └── src/
        ├── components/          # Reusable UI components (auth, common, layout, resumes, jobs, kanban, analytics)
        ├── context/             # AuthContext with silent token refresh
        ├── pages/               # DashboardPage, ResumesPage, JobsPage, ApplicationsPage, AnalyticsPage, etc.
        ├── services/            # Axios API clients with request/response interceptors
        ├── types/               # TypeScript interfaces matching backend DTOs
        └── test/                # Vitest and React Testing Library test suites (24 tests)
```

---

## Prerequisites

Before running JobPilot, ensure your system has the following tools installed:

- **Docker Desktop** (version 24.0+ or Docker Engine with Docker Compose v2+)
- **Java Development Kit (JDK) 21** (optional, for local backend development)
- **Node.js 20+ & npm 10+** (optional, for local frontend development)
- **Maven 3.9+** (optional, for standalone backend packaging)

---

## Quick Start (One-Command Docker Startup)

To build and start the entire JobPilot stack (PostgreSQL, Redis, Spring Boot Backend, and React Frontend) with zero manual configuration:

```bash
docker compose up -d --build
```

### Accessing the Services

- **Web Application UI:** [http://localhost:3000](http://localhost:3000)
- **Interactive Swagger UI:** [http://localhost:3000/swagger-ui.html](http://localhost:3000/swagger-ui.html)
- **OpenAPI JSON Docs:** [http://localhost:3000/v3/api-docs](http://localhost:3000/v3/api-docs)
- **Spring Boot Actuator Health:** [http://localhost:3000/actuator/health](http://localhost:3000/actuator/health)
- **PostgreSQL Database:** `localhost:5432` (DB: `jobpilot_db`, User: `jobpilot_user`, Pass: `jobpilot_password`)
- **Redis Cache:** `localhost:6379`

### Stopping the Stack

```bash
# Stop and remove all containers and networks (persisting volumes)
docker compose down

# Stop and remove all containers, networks, and named volumes
docker compose down -v
```

---

## Local Standalone Development

### 1. Start Backing Infrastructure (PostgreSQL & Redis)
```bash
docker compose up -d postgres redis
```

### 2. Run the Spring Boot Backend
```bash
cd backend
mvn spring-boot:run
```
*Backend runs on `http://localhost:8080` with the `local` profile active.*

### 3. Run the React Frontend
```bash
cd frontend
npm install
npm run dev
```
*Frontend dev server starts on `http://localhost:5173` and automatically proxies `/api` and `/actuator` calls to `http://localhost:8080`.*

---

## Environment Variables & Secret Hygiene

All secrets and configurable parameters are externalized through environment variables. **Never commit actual API keys, passwords, or JWT secrets into source control.**

### Backend Environment Reference (`backend/.env.example`)

| Variable | Default Value | Description |
|---|---|---|
| `SERVER_PORT` | `8080` | HTTP port for the Spring Boot server |
| `SPRING_PROFILES_ACTIVE` | `local` | Active Spring profile (`local` or `docker`) |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/jobpilot_db` | PostgreSQL JDBC connection URL |
| `SPRING_DATASOURCE_USERNAME` | `jobpilot_user` | PostgreSQL username |
| `SPRING_DATASOURCE_PASSWORD` | `jobpilot_password` | PostgreSQL password |
| `SPRING_DATA_REDIS_HOST` | `localhost` | Redis host |
| `SPRING_DATA_REDIS_PORT` | `6379` | Redis port |
| `JOBPILOT_JWT_SECRET` | *(256-bit Base64 string)* | Secret key for signing and validating JWT tokens |
| `JOBPILOT_JWT_ACCESS_EXPIRATION_MS` | `900000` (15 mins) | Access token lifespan in milliseconds |
| `JOBPILOT_JWT_REFRESH_EXPIRATION_MS` | `604800000` (7 days) | Refresh token lifespan in milliseconds |
| `JOBPILOT_STORAGE_UPLOAD_DIR` | `./uploads` | Local directory for storing binary resume uploads |
| `JOBPILOT_AI_PROVIDER` | `mock` | Active AI provider (`mock`, `openai`, `gemini`) |
| `JOBPILOT_AI_OPENAI_API_KEY` | *(empty)* | OpenAI API key (required when provider is `openai`) |
| `JOBPILOT_AI_OPENAI_MODEL` | `gpt-4o-mini` | OpenAI model name |
| `JOBPILOT_AI_GEMINI_API_KEY` | *(empty)* | Google Gemini API key (required when provider is `gemini`) |
| `JOBPILOT_AI_GEMINI_MODEL` | `gemini-1.5-flash` | Gemini model name |

### Frontend Environment Reference (`frontend/.env.example`)

| Variable | Default Value | Description |
|---|---|---|
| `VITE_API_BASE_URL` | `/api/v1` | Relative API path handled transparently by Vite proxy (dev) and Nginx reverse proxy (prod) |

---

## AI Provider Architecture

JobPilot uses a clean strategy pattern with the `AiClient` interface and `AiClientFactory`:

```
                    +-------------------+
                    |     AiClient      |
                    |    (Interface)    |
                    +-------------------+
                              ^
            +-----------------+-----------------+
            |                 |                 |
+-----------------------+ +-----------------------+ +-----------------------+
|   MockAiClientImpl    | |   OpenAiClientImpl    | |  GeminiAiClientImpl   |
| (Zero-Cost Offline)   | |  (OpenAI REST API)    | |  (Gemini REST API)    |
+-----------------------+ +-----------------------+ +-----------------------+
```

- **Mock Provider (`mock`):** Built-in deterministic parser extracting skills via regex and pre-compiled skill dictionaries. Zero external network calls or API costs. Ideal for testing and standard offline deployments.
- **OpenAI Provider (`openai`):** Calls OpenAI chat completion endpoints with structured JSON schemas.
- **Gemini Provider (`gemini`):** Calls Google Gemini Generative Language APIs with JSON mode.
- **Caching Layer:** Analysis outputs are SHA-256 hashed and cached in Redis (`resume:analysis:{hash}`, `match:r:{id}:j:{id}`) to eliminate redundant LLM calls.

---

## API Endpoint Catalog

### Authentication (`/api/v1/auth`)
- `POST /api/v1/auth/register` — Register new user account.
- `POST /api/v1/auth/login` — Authenticate user and receive JWT access + refresh tokens.
- `POST /api/v1/auth/refresh` — Rotate refresh token and issue new access token.
- `POST /api/v1/auth/logout` — Revoke active refresh token in Redis.
- `GET /api/v1/auth/me` — Retrieve authenticated user profile.

### Resume Management (`/api/v1/resumes`)
- `POST /api/v1/resumes/upload` — Upload PDF/DOCX resume file (max 5MB) and extract text.
- `GET /api/v1/resumes` — List user resumes (paginated).
- `GET /api/v1/resumes/{id}` — Retrieve resume details including parsed JSON taxonomy.
- `GET /api/v1/resumes/{id}/download` — Download original binary resume file.
- `PATCH /api/v1/resumes/{id}/primary` — Set resume as primary active profile.
- `POST /api/v1/resumes/{id}/reanalyze` — Re-trigger AI analysis on parsed text.
- `DELETE /api/v1/resumes/{id}` — Delete resume entity and associated disk storage.

### Target Jobs (`/api/v1/jobs`)
- `POST /api/v1/jobs` — Create target job posting with automated skill extraction.
- `GET /api/v1/jobs` — List jobs with keyword search and filtering.
- `GET /api/v1/jobs/{id}` — Get job details.
- `PUT /api/v1/jobs/{id}` — Update job posting.
- `DELETE /api/v1/jobs/{id}` — Delete job posting.

### Hybrid Matching Engine (`/api/v1/matches`)
- `POST /api/v1/matches/analyze` — Run hybrid matching algorithm between resume and job.
- `GET /api/v1/matches` — Query match analysis history (filter by `resumeId` or `jobId`).
- `GET /api/v1/matches/{id}` — Retrieve specific match evaluation record.

### Application Pipeline (`/api/v1/applications`)
- `POST /api/v1/applications` — Create job application record.
- `GET /api/v1/applications` — List applications (supports status filtering).
- `GET /api/v1/applications/{id}` — Get application details with timeline and interviews.
- `PATCH /api/v1/applications/{id}/status` — Update application status with timeline audit note.
- `PUT /api/v1/applications/{id}` — Update application metadata.
- `DELETE /api/v1/applications/{id}` — Delete application record.

### Interview Management (`/api/v1/applications/{appId}/interviews`)
- `POST /api/v1/applications/{appId}/interviews` — Schedule interview round.
- `GET /api/v1/applications/{appId}/interviews` — List interviews for an application.
- `PUT /api/v1/interviews/{interviewId}` — Update scheduled interview details.
- `DELETE /api/v1/interviews/{interviewId}` — Cancel/delete interview round.

### Analytics & Dashboard (`/api/v1/dashboard` & `/api/v1/analytics`)
- `GET /api/v1/dashboard/summary` — High-level KPI metrics, active interviews, recent activity.
- `GET /api/v1/analytics/funnel` — Conversion funnel counts and stage transition rates.
- `GET /api/v1/analytics/skills` — Aggregated top in-demand skills vs candidate competencies.
- `GET /api/v1/analytics/velocity` — Application submission velocity over time.

---

## Testing Commands

### Backend Test Suite (JUnit 5 + Testcontainers)
```bash
cd backend
mvn clean test
```
*Executes all 206 backend unit, service, controller, and Testcontainers integration tests.*

### Frontend Test Suite (Vitest + React Testing Library)
```bash
cd frontend
npm run test
npm run type-check
npm run build
```
*Runs all 24 frontend component/context tests, TypeScript static checks, and production build.*

---

## System Design & Interview Talking Points

1. **Why a Hybrid Matching Engine?**
   - Pure keyword matching fails on semantic synonyms (e.g., "Postgres" vs "PostgreSQL", "React.js" vs "React").
   - Pure LLM matching is costly, non-deterministic, and slow.
   - JobPilot combines deterministic set operations (50%), semantic AI analysis (35%), and experience relevance (15%) to produce fast, reproducible, and context-rich evaluations with Redis caching.

2. **Defense-in-Depth File Upload Security:**
   - Client-side size checks + Spring multipart limits (5MB) + Nginx buffer limits (10MB).
   - Magic byte header inspection (`%PDF-`, `PK\x03\x04`) preventing MIME-spoofing attacks.
   - Storage isolation: files renamed with UUIDs and scoped to `uploads/{user_id}/` directories to prevent directory traversal (`../`) vulnerabilities.

3. **Multi-Tenancy & Authorization Model:**
   - Zero trusting of client-supplied IDs. Every query is filtered by `@AuthenticationPrincipal UserPrincipal` deriving `user_id` from cryptographically signed JWTs.
   - Revoked tokens are tracked in Redis with TTLs matching token lifespan.

4. **Production Container Optimization:**
   - Multi-stage Docker builds reduce the backend image footprint to ~240MB (JRE 21 Alpine runtime) and frontend to ~25MB (Nginx Alpine).
   - Non-root user execution (`jobpilot`) in backend container to mitigate container breakout risks.
   - Nginx handles static file compression, SPA routing fallbacks, and internal DNS resolution to backend containers.
