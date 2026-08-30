# Project Plan: JobPilot

**JobPilot** is an AI-powered job application and resume intelligence platform designed for software engineering placement candidates and career switchers. It streamlines the job hunt by extracting text from resumes, performing structured AI resume analyses, computing semantic and keyword match scores against target job descriptions, identifying skill gaps, and managing application pipelines through an interactive status workflow and analytics dashboard.

---

## 1. Product Purpose and Target User

### 1.1 Product Purpose
Job hunting is often disorganized, opaque, and inefficient. Candidates apply to dozens of jobs using generic resumes without knowing how well their profile matches the requirements, where their skill gaps lie, or how their application pipeline is progressing.

JobPilot solves this by providing:
- **Centralized Resume Intelligence:** Parsing PDF and DOCX resumes, identifying key competencies, skills, and areas of improvement.
- **Precision Job-Resume Matching:** Comparing candidate resumes against target job descriptions to produce match scores, matched skills, missing skills, and tailored suggestions.
- **Application Workflow & Kanban Tracking:** Managing the application lifecycle from *Wishlist* to *Offer* with status timelines and interview logs.
- **Actionable Analytics:** Surfacing conversion funnel metrics, velocity, and skill demand distributions to optimize candidate strategies.

### 1.2 Target User Persona
- **Primary Persona:** Software engineering placement candidates, computer science students, and entry-to-mid-level developers seeking structured job application management and AI-guided resume optimization.
- **Key Needs:**
  - Automated analysis of resume strengths and weaknesses against tech industry standards.
  - Objective comparison between their resume and specific job postings.
  - Single pane of glass to track applications across multiple portals (LinkedIn, Indeed, Company Careers).
  - Clear metrics on interview conversion rates and top missing skills.

---

## 2. Complete User Journeys

```mermaid
flowchart TD
    A[User Registration / Login] --> B[Upload Resume PDF/DOCX]
    B --> C[Resume Text Extraction & AI Analysis]
    C --> D[Create / Import Job Description]
    D --> E[Run Resume-to-Job Match & Gap Analysis]
    E --> F[Create Job Application Entry]
    F --> G[Track Status: Wishlist -> Applied -> Screening -> Interview -> Offer]
    G --> H[View Analytics & Pipeline Dashboard]
```

### Journey 1: Onboarding & Authentication
1. User navigates to the JobPilot web app and registers with email, password, and name.
2. The backend hashes the password using BCrypt and stores the user in PostgreSQL.
3. User logs in; backend returns a JWT access token and sets a secure refresh token.
4. Frontend stores the access token in memory and initializes the user session.

### Journey 2: Resume Ingestion & Intelligence
1. User navigates to **Resumes** and uploads a resume file (`.pdf` or `.docx`).
2. Backend validates MIME type, file size, and magic bytes, storing the file securely in local storage.
3. Backend extracts raw text using Apache PDFBox (PDF) or Apache POI (DOCX).
4. The text is passed to the AI provider abstraction to extract structured JSON data: candidate summary, skills taxonomy (Languages, Frameworks, Databases, Tools), work experience highlights, and improvement suggestions.
5. User views the parsed resume and structured breakdown, and can mark it as their **Primary Resume**.

### Journey 3: Job Description & Resume Matching
1. User navigates to **Jobs** and creates a target job record (Title, Company, Location, Work Mode, Job Description text).
2. User triggers **Analyze Match** against their primary (or chosen) resume.
3. The matching engine computes a deterministic skill overlap and invokes the AI abstraction for contextual semantic matching.
4. User receives:
   - **Match Score (0–100%)**
   - **Matched Skills** (skills found in both resume and job)
   - **Missing Skills** (critical requirements missing from the resume)
   - **Actionable Resume Bullet Suggestions** to improve alignment.

### Journey 4: Application Lifecycle & Tracking
1. From a matched job (or directly), user creates an **Application** (initial status: `WISHLIST` or `APPLIED`).
2. User updates application status through the pipeline: `WISHLIST` $\rightarrow$ `APPLIED` $\rightarrow$ `SCREENING` $\rightarrow$ `INTERVIEWING` $\rightarrow$ `OFFER` (or `REJECTED` / `WITHDRAWN`).
3. Each transition generates an immutable `ApplicationTimeline` audit event with optional notes.
4. When entering `INTERVIEWING`, the user logs interview schedules, round types (Technical, System Design, HR), interviewer names, and notes.

### Journey 5: Pipeline Analytics & Insights
1. User opens the **Analytics & Dashboard** page.
2. System computes pipeline conversion metrics (Applied $\rightarrow$ Screening $\rightarrow$ Interview $\rightarrow$ Offer rates).
3. System aggregates top required skills across all tracked jobs versus user's skill set.
4. User identifies bottlenecks in their job hunt and refines applications accordingly.

---

## 3. Functional Requirements

### 3.1 User & Authentication Management
- User registration with email, password, first name, last name.
- User login with JWT generation.
- Token refresh endpoint with token rotation.
- User profile retrieval and password update.

### 3.2 Resume Management
- Upload resume files (`.pdf`, `.docx`, maximum 5MB).
- Server-side text extraction preserving document reading order.
- Structured AI extraction:
  - Professional summary
  - Categorized skills (Languages, Frameworks, Cloud/DevOps, Databases, Tools)
  - Extracted experience bullet points
  - General resume critique (strengths and areas to improve)
- List, view, download original file, and delete resumes.
- Set/toggle primary resume indicator.

### 3.3 Target Job Management
- Create, read, update, delete (CRUD) target job postings.
- Store job metadata: Title, Company, Location, Employment Type (Full-time, Internship, Contract), Work Mode (Remote, Hybrid, Onsite), Salary Range, Job URL, Raw Job Description text.
- Filter and search jobs by company, title, work mode, and created date.

### 3.4 Resume-Job Matching & Skill-Gap Analysis
- Compute match score (0–100) between any uploaded resume and any job description.
- Identify exact matched skills and missing critical/nice-to-have skills.
- Generate AI-driven tailoring recommendations (e.g., how to rephrase experience to highlight required keywords).
- Persist match history so users can review previous analyses without re-querying the AI provider.

### 3.5 Application Pipeline Tracking
- Link an Application to a User, a Job, and an optional Resume snapshot.
- Status management supporting: `WISHLIST`, `APPLIED`, `SCREENING`, `INTERVIEWING`, `OFFER`, `ACCEPTED`, `REJECTED`, `WITHDRAWN`.
- Track key dates: applied date, deadline, status change timestamp.
- Application timeline logging every status transition with user notes.
- Interview logging: schedule date/time, interview round type, interviewer info, feedback/notes.

### 3.6 Analytics & Metrics
- Funnel conversion rates across all application stages.
- Status breakdown (counts and percentages).
- Response time analytics (average days from `APPLIED` to `SCREENING` / `INTERVIEWING`).
- Skill frequency counter across saved jobs vs user's skills.
- Active application velocity (applications submitted per week/month).

### 3.7 Dashboard
- High-level metric cards: Total Applications, Active Interviews, Offers, Overall Match Avg.
- Upcoming interview calendar/list.
- Recent application activity feed.
- Quick-action shortcuts (Add Job, Upload Resume, New Application).

---

## 4. Backend Architecture

The backend is built as a clean, modular monolith with Spring Boot 3 on Java 21 following Domain-Driven Layered Architecture principles.

```
+---------------------------------------------------------------+
|                       API / Web Layer                         |
|     REST Controllers, OpenAPI/Swagger, Request Validation     |
+---------------------------------------------------------------+
                               |
+---------------------------------------------------------------+
|                    Security & Filter Layer                    |
|       Spring Security 6, JwtAuthenticationFilter, CORS        |
+---------------------------------------------------------------+
                               |
+---------------------------------------------------------------+
|                        Service Layer                          |
|  Business Logic, Workflow Management, Transaction Boundaries  |
+---------------------------------------------------------------+
         |                     |                    |
+-----------------+   +------------------+   +------------------+
| AI Integration  |   | File Extraction  |   |  Caching Layer   |
| AiClient (Mock, |   | Apache PDFBox /  |   |  RedisTemplate,  |
| OpenAI, Gemini) |   | Apache POI       |   |  @Cacheable      |
+-----------------+   +------------------+   +------------------+
                               |
+---------------------------------------------------------------+
|                   Data Access / Persistence                   |
|           Spring Data JPA, Hibernate, Flyway Migrations       |
+---------------------------------------------------------------+
                               |
+---------------------------------------------------------------+
|                      PostgreSQL Database                      |
+---------------------------------------------------------------+
```

### Architectural Principles:
1. **Layered Separation of Concerns:**
   - `controller`: Purely handles HTTP request mapping, parameter binding, and response status codes.
   - `dto`: Request and Response records (`java.lang.Record`) with Jakarta Bean Validation annotations.
   - `service`: Encapsulates business logic, transactional boundaries (`@Transactional`), security checks, and cross-module workflows.
   - `repository`: Spring Data JPA interfaces for database operations.
   - `model`: JPA entities with audit metadata (`@CreatedDate`, `@LastModifiedDate`).
2. **Provider Decoupling:** AI services and file storage implementations reside behind clean Java interfaces (`AiClient`, `FileStorageService`).
3. **Database Migration Control:** All schema changes are versioned via Flyway SQL scripts (`db/migration/V1__...sql`).
4. **Stateless Operations:** Application nodes maintain zero session state in memory; all authentication tokens are validated statelessly against cryptographic signatures or Redis revocations.

---

## 5. Frontend Architecture

The frontend is a single-page application built with **React 18**, **TypeScript**, and **Vite**, styled with **Tailwind CSS**.

```
frontend/
├── src/
│   ├── assets/              # Static images, icons, fonts
│   ├── components/          # Reusable UI component library
│   │   ├── common/          # Button, Modal, Input, Badge, Dropdown, Table
│   │   ├── layout/          # Navbar, Sidebar, PageHeader, AppShell
│   │   ├── resumes/         # ResumeUploadModal, ResumeCard, SkillBadge
│   │   ├── jobs/            # JobCard, JobFormModal, JobFilterBar
│   │   ├── applications/    # KanbanBoard, KanbanColumn, ApplicationCard, TimelineView
│   │   └── analytics/       # MetricCard, FunnelChart, SkillGapChart
│   ├── context/             # AuthContext, ToastContext
│   ├── hooks/               # useAuth, useResumes, useJobs, useApplications, useAnalytics
│   ├── pages/               # DashboardPage, ResumesPage, JobsPage, ApplicationsPage, AnalyticsPage, LoginPage, RegisterPage
│   ├── services/            # Axios API client modules (authService, resumeService, jobService, etc.)
│   ├── types/               # TypeScript interfaces matching backend DTOs
│   ├── utils/               # Date formatters, validation helpers, constants
│   ├── App.tsx              # Application root with routing configuration
│   └── main.tsx             # React DOM entry point
```

### Key Frontend Patterns:
- **Server-State Management:** TanStack Query (React Query) for caching, background revalidation, query invalidation on mutations, and optimistic UI updates.
- **Client Auth State:** `AuthContext` holding the current user profile and in-memory access token, backed by silent token refresh on page reload.
- **HTTP Interceptor:** Axios instance automatically attaching `Authorization: Bearer <token>` to outbound requests and handling 401 Unauthorized by executing a token refresh or redirecting to `/login`.
- **Responsive Layout:** Desktop sidebar with mobile drawer navigation, supporting responsive table/Kanban views.

---

## 6. PostgreSQL Database Schema and Relationships

```mermaid
erDiagram
    USERS ||--o{ RESUMES : "owns"
    USERS ||--o{ JOBS : "creates"
    USERS ||--o{ APPLICATIONS : "manages"
    RESUMES ||--o{ RESUME_JOB_MATCHES : "evaluated in"
    JOBS ||--o{ RESUME_JOB_MATCHES : "matched against"
    JOBS ||--o{ APPLICATIONS : "applied to"
    RESUMES ||--o{ APPLICATIONS : "submitted with"
    APPLICATIONS ||--o{ APPLICATION_TIMELINE : "has history"
    APPLICATIONS ||--o{ INTERVIEWS : "schedules"

    USERS {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar first_name
        varchar last_name
        varchar role
        timestamp created_at
        timestamp updated_at
    }

    RESUMES {
        uuid id PK
        uuid user_id FK
        varchar file_name
        varchar file_type
        bigint file_size
        varchar storage_path
        text raw_text
        jsonb parsed_data
        boolean is_primary
        timestamp created_at
        timestamp updated_at
    }

    JOBS {
        uuid id PK
        uuid user_id FK
        varchar title
        varchar company
        varchar location
        varchar employment_type
        varchar work_mode
        varchar salary_range
        varchar job_url
        text raw_description
        jsonb parsed_skills
        timestamp created_at
        timestamp updated_at
    }

    RESUME_JOB_MATCHES {
        uuid id PK
        uuid resume_id FK
        uuid job_id FK
        integer match_score
        jsonb matched_skills
        jsonb missing_skills
        jsonb suggestions
        timestamp created_at
    }

    APPLICATIONS {
        uuid id PK
        uuid user_id FK
        uuid job_id FK
        uuid resume_id FK
        varchar status
        date applied_date
        varchar salary_offered
        text notes
        timestamp created_at
        timestamp updated_at
    }

    APPLICATION_TIMELINE {
        uuid id PK
        uuid application_id FK
        varchar previous_status
        varchar new_status
        text note
        timestamp event_date
        timestamp created_at
    }

    INTERVIEWS {
        uuid id PK
        uuid application_id FK
        varchar round_name
        varchar interview_type
        timestamp scheduled_at
        integer duration_minutes
        varchar interviewer_names
        varchar meeting_link
        text notes
        timestamp created_at
        timestamp updated_at
    }
```

### Table Definitions & Constraints

#### 1. `users`
- `id` UUID PRIMARY KEY DEFAULT gen_random_uuid()
- `email` VARCHAR(255) NOT NULL UNIQUE
- `password_hash` VARCHAR(255) NOT NULL
- `first_name` VARCHAR(100) NOT NULL
- `last_name` VARCHAR(100) NOT NULL
- `role` VARCHAR(50) NOT NULL DEFAULT 'ROLE_USER'
- `created_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `updated_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()

#### 2. `resumes`
- `id` UUID PRIMARY KEY DEFAULT gen_random_uuid()
- `user_id` UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE
- `file_name` VARCHAR(255) NOT NULL
- `file_type` VARCHAR(50) NOT NULL
- `file_size` BIGINT NOT NULL
- `storage_path` VARCHAR(500) NOT NULL
- `raw_text` TEXT NOT NULL
- `parsed_data` JSONB DEFAULT '{}'::jsonb
- `is_primary` BOOLEAN NOT NULL DEFAULT FALSE
- `created_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `updated_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- **Indexes:** `idx_resumes_user_id (user_id)`, `idx_resumes_user_primary (user_id, is_primary)`

#### 3. `jobs`
- `id` UUID PRIMARY KEY DEFAULT gen_random_uuid()
- `user_id` UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE
- `title` VARCHAR(255) NOT NULL
- `company` VARCHAR(255) NOT NULL
- `location` VARCHAR(255)
- `employment_type` VARCHAR(50) DEFAULT 'FULL_TIME'
- `work_mode` VARCHAR(50) DEFAULT 'REMOTE'
- `salary_range` VARCHAR(100)
- `job_url` VARCHAR(500)
- `raw_description` TEXT NOT NULL
- `parsed_skills` JSONB DEFAULT '[]'::jsonb
- `created_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `updated_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- **Indexes:** `idx_jobs_user_id (user_id)`, `idx_jobs_company_title (user_id, company, title)`

#### 4. `resume_job_matches`
- `id` UUID PRIMARY KEY DEFAULT gen_random_uuid()
- `resume_id` UUID NOT NULL REFERENCES resumes(id) ON DELETE CASCADE
- `job_id` UUID NOT NULL REFERENCES jobs(id) ON DELETE CASCADE
- `match_score` INT NOT NULL
- `matched_skills` JSONB DEFAULT '[]'::jsonb
- `missing_skills` JSONB DEFAULT '[]'::jsonb
- `suggestions` JSONB DEFAULT '[]'::jsonb
- `created_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- **Indexes:** `idx_matches_resume_job (resume_id, job_id)`

#### 5. `applications`
- `id` UUID PRIMARY KEY DEFAULT gen_random_uuid()
- `user_id` UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE
- `job_id` UUID NOT NULL REFERENCES jobs(id) ON DELETE CASCADE
- `resume_id` UUID REFERENCES resumes(id) ON DELETE SET NULL
- `status` VARCHAR(50) NOT NULL DEFAULT 'WISHLIST'
- `applied_date` DATE
- `salary_offered` VARCHAR(100)
- `notes` TEXT
- `created_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `updated_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- **Indexes:** `idx_applications_user_status (user_id, status)`, `idx_applications_job (job_id)`

#### 6. `application_timeline`
- `id` UUID PRIMARY KEY DEFAULT gen_random_uuid()
- `application_id` UUID NOT NULL REFERENCES applications(id) ON DELETE CASCADE
- `previous_status` VARCHAR(50)
- `new_status` VARCHAR(50) NOT NULL
- `note` TEXT
- `event_date` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `created_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- **Indexes:** `idx_timeline_application (application_id, created_at)`

#### 7. `interviews`
- `id` UUID PRIMARY KEY DEFAULT gen_random_uuid()
- `application_id` UUID NOT NULL REFERENCES applications(id) ON DELETE CASCADE
- `round_name` VARCHAR(100) NOT NULL
- `interview_type` VARCHAR(50) NOT NULL DEFAULT 'TECHNICAL'
- `scheduled_at` TIMESTAMP WITH TIME ZONE NOT NULL
- `duration_minutes` INT DEFAULT 60
- `interviewer_names` VARCHAR(255)
- `meeting_link` VARCHAR(500)
- `notes` TEXT
- `created_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- `updated_at` TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
- **Indexes:** `idx_interviews_application (application_id, scheduled_at)`

---

## 7. REST API Contract

All endpoints follow RESTful naming conventions and are rooted under `/api/v1`.

### 7.1 Authentication & Profile (`/api/v1/auth`)
| Method | Endpoint | Description | Request Body | Response | Auth Required |
|---|---|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Register a new user | `RegisterRequest` (email, password, firstName, lastName) | `201 Created` (`AuthResponse`: token, user) | No |
| `POST` | `/api/v1/auth/login` | Login user | `LoginRequest` (email, password) | `200 OK` (`AuthResponse`: token, user) | No |
| `POST` | `/api/v1/auth/refresh` | Refresh access token | `RefreshTokenRequest` (refreshToken) | `200 OK` (`TokenResponse`: accessToken) | No |
| `POST` | `/api/v1/auth/logout` | Invalidate token | Empty | `204 No Content` | Yes |
| `GET` | `/api/v1/auth/me` | Get current user profile | None | `200 OK` (`UserProfileResponse`) | Yes |

### 7.2 Resumes (`/api/v1/resumes`)
| Method | Endpoint | Description | Request Body / Params | Response | Auth Required |
|---|---|---|---|---|---|
| `POST` | `/api/v1/resumes/upload` | Upload & extract resume | `multipart/form-data` (`file`) | `201 Created` (`ResumeResponse`) | Yes |
| `GET` | `/api/v1/resumes` | List user resumes | Query: `page`, `size` | `200 OK` (`Page<ResumeSummaryResponse>`) | Yes |
| `GET` | `/api/v1/resumes/{id}` | Get detailed resume with parsed AI analysis | Path: `id` | `200 OK` (`ResumeDetailResponse`) | Yes |
| `POST` | `/api/v1/resumes/{id}/reanalyze` | Re-run AI analysis on existing resume | Path: `id` | `200 OK` (`ResumeDetailResponse`) | Yes |
| `PATCH` | `/api/v1/resumes/{id}/primary` | Mark resume as primary | Path: `id` | `200 OK` (`ResumeResponse`) | Yes |
| `GET` | `/api/v1/resumes/{id}/download` | Download original resume file | Path: `id` | `200 OK` (`Resource` stream) | Yes |
| `DELETE`| `/api/v1/resumes/{id}` | Delete resume and file | Path: `id` | `204 No Content` | Yes |

### 7.3 Jobs (`/api/v1/jobs`)
| Method | Endpoint | Description | Request Body / Params | Response | Auth Required |
|---|---|---|---|---|---|
| `POST` | `/api/v1/jobs` | Create a job posting | `CreateJobRequest` (title, company, description, etc.) | `201 Created` (`JobResponse`) | Yes |
| `GET` | `/api/v1/jobs` | Search & filter jobs | Query: `query`, `workMode`, `employmentType`, `page`, `size` | `200 OK` (`Page<JobResponse>`) | Yes |
| `GET` | `/api/v1/jobs/{id}` | Get job details | Path: `id` | `200 OK` (`JobResponse`) | Yes |
| `PUT` | `/api/v1/jobs/{id}` | Update job posting | `UpdateJobRequest` | `200 OK` (`JobResponse`) | Yes |
| `DELETE`| `/api/v1/jobs/{id}` | Delete job posting | Path: `id` | `204 No Content` | Yes |

### 7.4 Resume-Job Matching (`/api/v1/matches`)
| Method | Endpoint | Description | Request Body / Params | Response | Auth Required |
|---|---|---|---|---|---|
| `POST` | `/api/v1/matches/analyze` | Run match analysis | `MatchAnalysisRequest` (resumeId, jobId) | `200 OK` (`MatchDetailResponse`) | Yes |
| `GET` | `/api/v1/matches` | Get match history | Query: `jobId`, `resumeId` | `200 OK` (`List<MatchDetailResponse>`) | Yes |
| `GET` | `/api/v1/matches/{id}` | Get specific match result | Path: `id` | `200 OK` (`MatchDetailResponse`) | Yes |

### 7.5 Applications (`/api/v1/applications`)
| Method | Endpoint | Description | Request Body / Params | Response | Auth Required |
|---|---|---|---|---|---|
| `POST` | `/api/v1/applications` | Create job application | `CreateApplicationRequest` (jobId, resumeId, status, appliedDate, notes) | `201 Created` (`ApplicationResponse`) | Yes |
| `GET` | `/api/v1/applications` | List applications (for Kanban/List) | Query: `status`, `page`, `size` | `200 OK` (`List<ApplicationResponse>` or `Page`) | Yes |
| `GET` | `/api/v1/applications/{id}` | Get application detail with timeline | Path: `id` | `200 OK` (`ApplicationDetailResponse`) | Yes |
| `PATCH` | `/api/v1/applications/{id}/status`| Update status (triggers timeline entry) | `UpdateStatusRequest` (newStatus, note, eventDate) | `200 OK` (`ApplicationResponse`) | Yes |
| `PUT` | `/api/v1/applications/{id}` | Update application details | `UpdateApplicationRequest` (notes, salaryOffered, appliedDate) | `200 OK` (`ApplicationResponse`) | Yes |
| `DELETE`| `/api/v1/applications/{id}` | Delete application | Path: `id` | `204 No Content` | Yes |

### 7.6 Interviews (`/api/v1/applications/{appId}/interviews`)
| Method | Endpoint | Description | Request Body | Response | Auth Required |
|---|---|---|---|---|---|
| `POST` | `/api/v1/applications/{appId}/interviews` | Schedule an interview round | `CreateInterviewRequest` | `201 Created` (`InterviewResponse`) | Yes |
| `GET` | `/api/v1/applications/{appId}/interviews` | List interview rounds | None | `200 OK` (`List<InterviewResponse>`) | Yes |
| `PUT` | `/api/v1/interviews/{interviewId}` | Update interview details | `UpdateInterviewRequest` | `200 OK` (`InterviewResponse`) | Yes |
| `DELETE`| `/api/v1/interviews/{interviewId}` | Delete interview round | None | `204 No Content` | Yes |

### 7.7 Analytics & Dashboard (`/api/v1/analytics`, `/api/v1/dashboard`)
| Method | Endpoint | Description | Request Body | Response | Auth Required |
|---|---|---|---|---|---|
| `GET` | `/api/v1/dashboard/summary` | Aggregated dashboard summary | None | `200 OK` (`DashboardSummaryResponse`) | Yes |
| `GET` | `/api/v1/analytics/funnel` | Application conversion funnel stats | None | `200 OK` (`FunnelStatsResponse`) | Yes |
| `GET` | `/api/v1/analytics/skills` | Skill-gap demand frequency metrics | None | `200 OK` (`SkillAnalyticsResponse`) | Yes |
| `GET` | `/api/v1/analytics/velocity` | Weekly/Monthly application counts | Query: `timeframe` | `200 OK` (`VelocityResponse`) | Yes |

---

## 8. Authentication and Authorization Design

### 8.1 JWT Token Architecture
- **Access Token:**
  - Standard JSON Web Token signed with HMAC-SHA256 (`HS256`).
  - Lifespan: 15 minutes.
  - Claims payload: `sub` (user UUID), `email`, `role`, `iat`, `exp`.
- **Refresh Token:**
  - Secure random UUID string stored in Redis with 7-day TTL (`Key: refresh_token:{token} -> Value: userId`).
  - Supports token revocation on logout and automatic token rotation on refresh.

### 8.2 Security Filter Chain Configuration
1. `JwtAuthenticationFilter` intercepts all incoming requests:
   - Reads `Authorization: Bearer <jwt>` header.
   - Validates token signature, expiration, and user identity.
   - Populates `SecurityContextHolder` with `UsernamePasswordAuthenticationToken`.
2. Public Endpoints:
   - `/api/v1/auth/register`, `/api/v1/auth/login`, `/api/v1/auth/refresh`
   - `/swagger-ui/**`, `/v3/api-docs/**`, `/actuator/health`
3. Protected Endpoints:
   - All other endpoints require valid authenticated session (`hasAuthority('ROLE_USER')`).
4. Resource Ownership Verification:
   - Queries strictly filter records by `user_id = authenticatedUser.getId()`.
   - Direct ID lookups verify the retrieved entity's `user_id` matches the calling user, returning `404 Not Found` (or `403 Forbidden`) upon mismatch.

---

## 9. Resume Upload and Text-Extraction Flow

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Frontend
    participant Controller as ResumeController
    participant Service as ResumeService
    participant Validator as FileValidator
    participant Extractor as TextExtractorService
    participant Storage as FileStorageService
    participant AI as AiClient
    participant DB as PostgreSQL

    User->>Frontend: Selects resume (PDF/DOCX) & clicks Upload
    Frontend->>Controller: POST /api/v1/resumes/upload (Multipart)
    Controller->>Service: processUpload(file, userId)
    Service->>Validator: validateFile(file)
    Note over Validator: Check file size (<=5MB)<br/>Validate magic bytes & extension
    Validator-->>Service: OK
    Service->>Storage: saveFile(file, userId)
    Storage-->>Service: storagePath
    Service->>Extractor: extractText(fileStream, fileType)
    alt is PDF
        Extractor->>Extractor: Apache PDFBox PDFTextStripper
    else is DOCX
        Extractor->>Extractor: Apache POI XWPFDocument
    end
    Extractor-->>Service: rawText (Cleaned & Normalized)
    Service->>AI: analyzeResume(rawText)
    AI-->>Service: ResumeAnalysisResult (JSON)
    Service->>DB: INSERT into resumes (metadata, rawText, parsed_data)
    DB-->>Service: ResumeEntity
    Service-->>Controller: ResumeResponse
    Controller-->>Frontend: 201 Created (Resume JSON)
    Frontend-->>User: Display parsed resume cards & skill tags
```

### Text Cleaning & Normalization Rules:
- Remove non-printable control characters (`[\p{Cntrl}&&[^\r\n\t]]`).
- Standardize multi-line whitespace and line-endings (`\r\n` $\rightarrow$ `\n`).
- Remove excessive blank lines (> 2 consecutive newlines replaced with 2 newlines).
- Retain bullet structure and line breaks for accurate AI semantic parsing.

---

## 10. AI Analysis Architecture and Provider Abstraction

### 10.1 Provider Abstraction Interface
The system relies on a strictly decoupled interface:

```java
public interface AiClient {
    ResumeAnalysisResult analyzeResume(String rawResumeText);
    JobRequirementsResult extractJobRequirements(String rawJobDescription);
    JobMatchResult matchResumeToJob(String rawResumeText, String rawJobDescription);
}
```

### 10.2 Supported Implementations
1. `MockAiClientImpl`:
   - Deterministic, rule-based NLP extraction using regex, skill taxonomy dictionaries, and heuristic scoring.
   - Enabled by default for local development, unit tests, and integration test suites.
   - **Zero cost, zero external API keys needed.**
2. `OpenAiClientImpl`:
   - Uses OpenAI Chat Completions API (`gpt-4o-mini` or compatible models).
   - Enforces JSON Schema mode (`response_format: { type: "json_object" }`).
   - Configured via `JOBPILOT_AI_OPENAI_API_KEY` and `JOBPILOT_AI_OPENAI_MODEL`.
3. `GeminiAiClientImpl`:
   - Uses Google Gemini REST API (`gemini-1.5-flash`).
   - Structured JSON output with `responseMimeType: application/json`.
   - Configured via `JOBPILOT_AI_GEMINI_API_KEY` and `JOBPILOT_AI_GEMINI_MODEL`.

### 10.3 Configuration-Driven Selection (`application.yml`)
```yaml
jobpilot:
  ai:
    provider: ${JOBPILOT_AI_PROVIDER:mock} # mock | openai | gemini
    openai:
      api-key: ${JOBPILOT_AI_OPENAI_API_KEY:}
      model: ${JOBPILOT_AI_OPENAI_MODEL:gpt-4o-mini}
      base-url: https://api.openai.com/v1
    gemini:
      api-key: ${JOBPILOT_AI_GEMINI_API_KEY:}
      model: ${JOBPILOT_AI_GEMINI_MODEL:gemini-1.5-flash}
      base-url: https://generativelanguage.googleapis.com/v1beta
```

### 10.4 Structured AI Output Schemas

#### Resume Analysis Schema (`ResumeAnalysisResult`):
```json
{
  "summary": "Full Stack Java & React Developer with 2+ years of experience...",
  "skills": {
    "languages": ["Java", "TypeScript", "SQL"],
    "frameworks": ["Spring Boot", "React", "Node.js"],
    "databases": ["PostgreSQL", "Redis"],
    "toolsAndCloud": ["Docker", "Git", "AWS (S3, EC2)", "Maven"]
  },
  "experienceHighlights": [
    "Built RESTful microservices processing 10k requests/min",
    "Developed responsive React dashboard with Vite and Tailwind CSS"
  ],
  "strengths": [
    "Solid backend foundation with Spring Boot and relational databases",
    "Hands-on containerization and CI/CD exposure"
  ],
  "improvementAreas": [
    "Add more quantifiable business impact metrics to project bullets",
    "Explicitly mention testing frameworks like JUnit and Mockito"
  ]
}
```

#### Job Match Schema (`JobMatchResult`):
```json
{
  "overallScore": 82,
  "matchGrade": "STRONG",
  "matchedSkills": ["Java", "Spring Boot", "PostgreSQL", "REST APIs", "Docker"],
  "missingSkills": ["Kafka", "Kubernetes", "AWS DynamoDB"],
  "experienceRelevanceScore": 85,
  "skillScore": 80,
  "tailoringSuggestions": [
    "Highlight experience with asynchronous processing or messaging patterns to address Kafka gap.",
    "Mention container orchestration or Docker Compose workflows in the project section."
  ]
}
```

---

## 11. Resume-to-Job Matching Algorithm

JobPilot employs a **Hybrid Matching Algorithm** combining deterministic keyword taxonomy extraction with AI semantic contextual analysis.

```
+-------------------------------------------------------------------------------+
|                             Hybrid Matching Model                             |
|                                                                               |
|   +---------------------------------------+                                   |
|   | Stage 1: Deterministic Skill Analysis |  ---> Skill Overlap Score (50%)   |
|   | (Jaccard / Weighted Keyword Vector)   |                                   |
|   +---------------------------------------+                                   |
|                                                                               |
|   +---------------------------------------+                                   |
|   | Stage 2: AI Semantic Context Analysis |  ---> Context Score (35%)         |
|   | (Project relevance, domain alignment) |                                   |
|   +---------------------------------------+                                   |
|                                                                               |
|   +---------------------------------------+                                   |
|   | Stage 3: Experience & Education Fit   |  ---> Seniority/Edu Score (15%)   |
|   | (Years of experience, degree match)   |                                   |
|   +---------------------------------------+                                   |
|                                       |                                       |
|                                       v                                       |
|                  Final Match Score = 0.50(S) + 0.35(C) + 0.15(E)              |
+-------------------------------------------------------------------------------+
```

### Algorithm Steps:
1. **Skill Taxonomy Extraction:**
   - Canonicalize skill names (e.g., `SpringBoot` $\rightarrow$ `Spring Boot`, `Postgres` $\rightarrow$ `PostgreSQL`, `TS` $\rightarrow$ `TypeScript`).
   - Extract required skills ($S_{req}$) and nice-to-have skills ($S_{nice}$) from Job Description.
   - Extract candidate skills ($S_{cand}$) from Resume.
2. **Deterministic Overlap ($S$):**
   $$S_{overlap} = \frac{|S_{cand} \cap S_{req}|}{|S_{req}|} \times 100$$
   - Critical missing skills ($S_{req} \setminus S_{cand}$) are cataloged as `missingSkills`.
   - Common skills ($S_{cand} \cap S_{req}$) are cataloged as `matchedSkills`.
3. **AI Semantic Evaluation ($C$ & $E$):**
   - The AI evaluates how deeply matched skills were applied in real projects versus merely listed.
   - Produces `ContextScore` ($0-100$) and `SeniorityFitScore` ($0-100$).
4. **Final Weighted Score Calculation:**
   $$\text{MatchScore} = \text{round}(0.50 \times S_{overlap} + 0.35 \times C + 0.15 \times E)$$
5. **Grade Categorization:**
   - $85 - 100$: **Excellent Match** (High interview likelihood)
   - $70 - 84$: **Strong Match** (Minor skill gaps, easily addressable)
   - $50 - 69$: **Moderate Match** (Requires resume tailoring / skill brush-up)
   - $< 50$: **Weak Match** (Significant prerequisite gaps)

---

## 12. Redis Caching Strategy

Redis 7 is used as the high-speed caching and token storage tier.

### 12.1 Cache Names and Policies
| Cache Name | Key Pattern | TTL | Eviction Strategy / Invalidation Trigger |
|---|---|---|---|
| `ai_resume_analysis` | `resume:ai:{sha256(rawText)}` | 24 Hours | Evicted when resume is deleted or reanalyzed |
| `ai_job_analysis` | `job:ai:{sha256(rawDescription)}` | 24 Hours | Evicted when job description is updated |
| `match_results` | `match:r:{resumeId}:j:{jobId}` | 12 Hours | Evicted if resume or job is modified |
| `dashboard_summary` | `user:{userId}:dashboard` | 5 Minutes | Evicted immediately on application status update |
| `refresh_tokens` | `refresh_token:{uuid}` | 7 Days | Evicted on logout or token rotation |

### 12.2 Cache Annotations in Spring Services
- `@Cacheable(value = "ai_resume_analysis", key = "#textHash")` on AI extraction calls to prevent redundant AI API invocations.
- `@CacheEvict(value = "dashboard_summary", key = "#userId")` triggered whenever an application status changes or a new application is added.

---

## 13. Application Tracking Workflow

### 13.1 Finite State Machine

```mermaid
stateDiagram-v2
    [*] --> WISHLIST
    [*] --> APPLIED

    WISHLIST --> APPLIED : Submit Application
    WISHLIST --> WITHDRAWN : Cancel Interest

    APPLIED --> SCREENING : Recruiter Contact
    APPLIED --> REJECTED : Initial Screening Rejection
    APPLIED --> WITHDRAWN : Candidate Drops Out

    SCREENING --> INTERVIEWING : Passed Recruiter Screen
    SCREENING --> REJECTED : Screen Failed
    SCREENING --> WITHDRAWN

    INTERVIEWING --> OFFER : Interview Rounds Cleared
    INTERVIEWING --> REJECTED : Interview Failed
    INTERVIEWING --> WITHDRAWN

    OFFER --> ACCEPTED : Offer Accepted
    OFFER --> REJECTED : Offer Declined
    OFFER --> WITHDRAWN

    ACCEPTED --> [*]
    REJECTED --> [*]
    WITHDRAWN --> [*]
```

### 13.2 State Transition Rules:
- Any transition records an immutable row in `application_timeline` containing:
  - `previous_status`, `new_status`, `note`, `event_date`, `created_at`.
- Updating status to `INTERVIEWING` displays a prompt to add scheduled interview rounds.
- Terminal statuses: `ACCEPTED`, `REJECTED`, `WITHDRAWN`.

---

## 14. Analytics Calculations

### 14.1 Key Performance Indicators (KPIs)
1. **Total Active Applications:**
   $$\text{Active} = \text{Count}(\text{status} \in \{\text{APPLIED}, \text{SCREENING}, \text{INTERVIEWING}, \text{OFFER}\})$$
2. **Funnel Conversion Rates:**
   - **Screening Rate:** $(\text{Count}(\text{Reached SCREENING or beyond}) / \text{Total Applied}) \times 100$
   - **Interview Rate:** $(\text{Count}(\text{Reached INTERVIEWING or beyond}) / \text{Reached SCREENING}) \times 100$
   - **Offer Rate:** $(\text{Count}(\text{OFFER}) / \text{Total Applied}) \times 100$
3. **Average Response Time:**
   - Computed as the average days elapsed between `APPLIED` timeline event and the subsequent status transition.
4. **Skill Demand vs Competency Frequency:**
   - Aggregates top 10 most demanded skills across all saved jobs against skills present in the user's primary resume.

---

## 15. Error Handling Strategy

### 15.1 Standardized API Error Response
All errors adhere to a consistent RFC 7807-compatible structure:

```json
{
  "timestamp": "2026-08-29T10:15:30Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed for one or more fields",
  "path": "/api/v1/jobs",
  "fieldErrors": [
    {
      "field": "title",
      "message": "Job title cannot be blank"
    }
  ]
}
```

### 15.2 Exception Hierarchy & Global Exception Handler
A centralized `@RestControllerAdvice` (`GlobalExceptionHandler`) intercepts and handles:
- `MethodArgumentNotValidException` $\rightarrow$ `400 Bad Request` with detailed `fieldErrors`.
- `ResourceNotFoundException` $\rightarrow$ `404 Not Found` with specific entity name and ID.
- `DuplicateResourceException` $\rightarrow$ `409 Conflict` (e.g., duplicate email registration).
- `InvalidFileException` $\rightarrow$ `400 Bad Request` (unsupported file format, corrupt file, >5MB).
- `AiServiceException` $\rightarrow$ `502 Bad Gateway` / `503 Service Unavailable` with friendly message and automatic fallback to rule-based analysis.
- `BadCredentialsException` $\rightarrow$ `401 Unauthorized`.
- `AccessDeniedException` $\rightarrow$ `403 Forbidden`.
- `Exception` (catch-all) $\rightarrow$ `500 Internal Server Error` (logs full stack trace securely on the server, returns generic message).

---

## 16. Security Considerations

1. **Password Security:** Passwords hashed using `BCryptPasswordEncoder` with strength factor 12.
2. **Stateless JWT Security:** Secret key with minimum 256-bit entropy; short expiration (15 mins); refresh tokens rotated and revocable.
3. **File Upload Hardening:**
   - File size restricted to 5MB (`spring.servlet.multipart.max-file-size=5MB`).
   - Strict MIME type verification (`application/pdf`, `application/vnd.openxmlformats-officedocument.wordprocessingml.document`).
   - Magic bytes header inspection (PDF: `%PDF-`, DOCX: `PK\x03\x04`).
   - Stored filenames sanitized with UUIDs to prevent path traversal attacks (`FilenameUtils.getName()`).
4. **Data Isolation (Multi-Tenancy by User):** Every database query and modification is scoped to the authenticated user ID.
5. **Rate Limiting:** Rate limiting configured on auth and AI endpoints to prevent brute-force attacks and resource exhaustion.
6. **CORS & Headers:** Explicit CORS configuration allowing frontend origin only; secure HTTP headers via Spring Security defaults.
7. **Secret Hygiene:** All credentials loaded via environment variables; zero hardcoded secrets in repository.

---

## 17. Testing Strategy

```
+-------------------------------------------------------------+
|                      Testing Pyramid                        |
|                                                             |
|                   /-------------------\                     |
|                  /     E2E / UI        \                    |
|                 /   (Vitest + RTL)      \                   |
|                +-------------------------+                  |
|               /    Integration Tests      \                 |
|              / (MockMvc + Testcontainers)  \                |
|             +-------------------------------+               |
|            /           Unit Tests            \              |
|           /  (JUnit 5, Mockito, AssertJ)      \             |
|          +-------------------------------------+            |
+-------------------------------------------------------------+
```

### 17.1 Unit Testing (Backend & Frontend)
- **Backend:** JUnit 5, Mockito, and AssertJ.
  - Tests for `MatchingService`, `TextExtractorService`, `JwtTokenProvider`, `ResumeService`, `JobService`.
  - Mock AI Client verification ensuring all structured parsing handles edge cases (empty text, malformed JSON).
- **Frontend:** Vitest + React Testing Library.
  - Component rendering tests for `KanbanBoard`, `ResumeCard`, `MetricCard`, `MatchScoreBadge`.

### 17.2 Integration Testing (Backend)
- `@SpringBootTest` with `@AutoConfigureMockMvc`.
- **Testcontainers** running real PostgreSQL and Redis containers for true database and caching validation.
- Migration verification: Flyway migrations run automatically against Testcontainers during test execution.

---

## 18. Docker and Docker Compose Architecture

A unified `docker-compose.yml` orchestrates the complete stack locally with zero external dependencies.

```yaml
version: '3.8'

services:
  postgres:
    image: postgres:16-alpine
    container_name: jobpilot-postgres
    environment:
      POSTGRES_DB: jobpilot_db
      POSTGRES_USER: jobpilot_user
      POSTGRES_PASSWORD: jobpilot_password
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U jobpilot_user -d jobpilot_db"]
      interval: 5s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7-alpine
    container_name: jobpilot-redis
    ports:
      - "6379:6379"
    volumes:
      - redis_data:/data
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 5s
      timeout: 5s
      retries: 5

  backend:
    build:
      context: ./backend
      dockerfile: Dockerfile
    container_name: jobpilot-backend
    environment:
      SPRING_PROFILES_ACTIVE: docker
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/jobpilot_db
      SPRING_DATASOURCE_USERNAME: jobpilot_user
      SPRING_DATASOURCE_PASSWORD: jobpilot_password
      SPRING_DATA_REDIS_HOST: redis
      SPRING_DATA_REDIS_PORT: 6379
      JOBPILOT_JWT_SECRET: c2VjdXJlLWpvYnBpbG90LWp3dC1zZWNyZXQta2V5LTIwMjYtYXVndXN0LXBsYWNlbWVudA==
      JOBPILOT_AI_PROVIDER: mock
    ports:
      - "8080:8080"
    depends_on:
      postgres:
        condition: service_healthy
      redis:
        condition: service_healthy

  frontend:
    build:
      context: ./frontend
      dockerfile: Dockerfile
    container_name: jobpilot-frontend
    ports:
      - "3000:80"
    depends_on:
      - backend

volumes:
  postgres_data:
  redis_data:
```

---

## 19. Environment Variables and Secret Management

### 19.1 Backend Environment Variables (`backend/.env.example`)
```bash
# Server
PORT=8080
SPRING_PROFILES_ACTIVE=local

# Database
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/jobpilot_db
SPRING_DATASOURCE_USERNAME=jobpilot_user
SPRING_DATASOURCE_PASSWORD=jobpilot_password

# Redis
SPRING_DATA_REDIS_HOST=localhost
SPRING_DATA_REDIS_PORT=6379

# JWT Security
JOBPILOT_JWT_SECRET=c2VjdXJlLWpvYnBpbG90LWp3dC1zZWNyZXQta2V5LTIwMjYtYXVndXN0LXBsYWNlbWVudA==
JOBPILOT_JWT_ACCESS_EXPIRATION_MS=900000 # 15 minutes
JOBPILOT_JWT_REFRESH_EXPIRATION_MS=604800000 # 7 days

# File Storage
JOBPILOT_STORAGE_UPLOAD_DIR=./uploads

# AI Configuration (mock | openai | gemini)
JOBPILOT_AI_PROVIDER=mock
JOBPILOT_AI_OPENAI_API_KEY=
JOBPILOT_AI_OPENAI_MODEL=gpt-4o-mini
JOBPILOT_AI_GEMINI_API_KEY=
JOBPILOT_AI_GEMINI_MODEL=gemini-1.5-flash
```

### 19.2 Frontend Environment Variables (`frontend/.env.example`)
```bash
VITE_API_BASE_URL=http://localhost:8080/api/v1
```

---

## 20. Project Folder Structure

```
02-jobpilot/
├── PLAN.md
├── README.md
├── docker-compose.yml
├── .gitignore
├── backend/
│   ├── pom.xml
│   ├── Dockerfile
│   ├── .env.example
│   └── src/
│       ├── main/
│       │   ├── java/com/jobpilot/
│       │   │   ├── JobPilotApplication.java
│       │   │   ├── config/            # SecurityConfig, RedisConfig, CorsConfig, SwaggerConfig, StorageConfig
│       │   │   ├── controller/        # AuthController, ResumeController, JobController, MatchController, ApplicationController, AnalyticsController
│       │   │   ├── dto/               # Request & Response records with Bean Validation
│       │   │   │   ├── auth/
│       │   │   │   ├── resume/
│       │   │   │   ├── job/
│       │   │   │   ├── match/
│       │   │   │   ├── application/
│       │   │   │   └── analytics/
│       │   │   ├── model/             # JPA Entities (User, Resume, Job, ResumeJobMatch, Application, ApplicationTimeline, Interview)
│       │   │   ├── repository/        # Spring Data JPA Repositories
│       │   │   ├── service/           # Business Services & Interfaces
│       │   │   │   ├── AuthService.java
│       │   │   │   ├── ResumeService.java
│       │   │   │   ├── JobService.java
│       │   │   │   ├── MatchingService.java
│       │   │   │   ├── ApplicationService.java
│       │   │   │   ├── AnalyticsService.java
│       │   │   │   └── FileStorageService.java
│       │   │   ├── extractor/         # Resume text extraction (PdfTextExtractor, DocxTextExtractor)
│       │   │   ├── ai/                # AI abstraction
│       │   │   │   ├── AiClient.java
│       │   │   │   ├── MockAiClientImpl.java
│       │   │   │   ├── OpenAiClientImpl.java
│       │   │   │   ├── GeminiAiClientImpl.java
│       │   │   │   └── AiClientFactory.java
│       │   │   ├── security/          # JwtTokenProvider, JwtAuthenticationFilter, UserDetailsServiceImpl
│       │   │   ├── exception/         # Custom exceptions & GlobalExceptionHandler
│       │   │   └── util/              # TextUtils, HashUtils
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-local.yml
│       │       ├── application-docker.yml
│       │       └── db/migration/      # Flyway SQL migrations (V1__init_schema.sql, etc.)
│       └── test/
│           ├── java/com/jobpilot/
│           │   ├── controller/
│           │   ├── service/
│           │   ├── extractor/
│           │   ├── matching/
│           │   └── integration/
│           └── resources/
│               └── application-test.yml
├── frontend/
│   ├── package.json
│   ├── tsconfig.json
│   ├── vite.config.ts
│   ├── tailwind.config.js
│   ├── postcss.config.js
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── .env.example
│   ├── index.html
│   └── src/
│       ├── main.tsx
│       ├── App.tsx
│       ├── index.css
│       ├── components/
│       ├── context/
│       ├── hooks/
│       ├── pages/
│       ├── services/
│       ├── types/
│       └── utils/
```

---

## 21. Development Milestones

```mermaid
gantt
    title JobPilot Development Roadmap
    dateFormat  YYYY-MM-DD
    section Backend Foundation
    Milestone 1: Project Setup & DB Schema       :m1, 2026-08-29, 1d
    Milestone 2: Auth & Security (JWT)           :m2, after m1, 1d
    Milestone 3: Resume Upload & Text Extraction :m3, after m2, 1d
    section AI & Intelligence
    Milestone 4: AI Provider Abstraction         :m4, after m3, 1d
    Milestone 5: Job Management & Matching       :m5, after m4, 1d
    section Core Workflows
    Milestone 6: Application Tracking Pipeline   :m6, after m5, 1d
    Milestone 7: Analytics & Redis Caching       :m7, after m6, 1d
    section Frontend & Delivery
    Milestone 8: Frontend Shell & Auth UI        :m8, after m7, 1d
    Milestone 9: Frontend Features & Dashboard   :m9, after m8, 2d
    Milestone 10: E2E Integration & Docker Stack :m10, after m9, 1d
```

---

## 22. Acceptance Criteria for Every Milestone

### Milestone 1: Project Setup, Docker Infra & Database Schema
- [ ] Maven `pom.xml` configured with Java 21, Spring Boot 3.3+, Spring Data JPA, Spring Security, Flyway, PostgreSQL driver, Redis, Apache PDFBox, Apache POI, and OpenAPI.
- [ ] Docker Compose file initiates PostgreSQL 16 and Redis 7 with healthchecks.
- [ ] Flyway migration `V1__init_schema.sql` executes cleanly and builds all tables (`users`, `resumes`, `jobs`, `resume_job_matches`, `applications`, `application_timeline`, `interviews`) with foreign keys and indexes.
- [ ] Testcontainers integration test verifies DB connection and schema creation.

### Milestone 2: Authentication & Security Subsystem
- [ ] User registration endpoint (`POST /api/v1/auth/register`) creates users with BCrypt password hashing.
- [ ] Login endpoint (`POST /api/v1/auth/login`) issues valid JWT access tokens and Redis-backed refresh tokens.
- [ ] Protected endpoints reject unauthenticated or expired tokens with `401 Unauthorized`.
- [ ] Token refresh endpoint (`POST /api/v1/auth/refresh`) implements token rotation and invalidates revoked tokens.
- [ ] Comprehensive unit and integration tests covering registration, login, token validation, and error states.

### Milestone 3: Resume Management & Document Text Extraction
- [ ] File upload endpoint accepts `.pdf` and `.docx` files up to 5MB and stores files securely in the local upload directory.
- [ ] Magic byte and MIME type validation reject invalid/tampered files with clear error messages.
- [ ] Text extraction engines accurately extract raw text from standard PDF resumes (PDFBox) and DOCX resumes (Apache POI).
- [ ] Users can list, view, download, mark primary, and delete their own resumes.
- [ ] Data isolation strictly enforced (users cannot view/download other users' resumes).

### Milestone 4: AI Provider Architecture & Resume Analysis
- [ ] `AiClient` interface defines methods for resume analysis, job parsing, and matching.
- [ ] `MockAiClientImpl` delivers deterministic, rule-based extraction for zero-cost offline testing.
- [ ] `OpenAiClientImpl` and `GeminiAiClientImpl` handle real external calls with structured JSON mapping and graceful error fallback.
- [ ] Resume analysis generates structured JSON containing summary, categorized skills (languages, frameworks, tools, databases), experience highlights, strengths, and improvement suggestions.
- [ ] Redis caching prevents re-analyzing identical resume text hashes.

### Milestone 5: Target Job Management & Resume-Job Matching Engine
- [ ] Job CRUD endpoints allow creating, updating, searching, and deleting job postings.
- [ ] Hybrid matching algorithm calculates overall match score (0–100), matched skills list, missing skills list, and tailored suggestions.
- [ ] Match results are persisted in `resume_job_matches` and cached in Redis.
- [ ] Match history can be queried per resume or job without re-triggering AI calls.

### Milestone 6: Application Tracking & Status Workflow Subsystem
- [ ] Application creation links a user, job, and resume.
- [ ] Status updates trigger automatic creation of `application_timeline` audit entries.
- [ ] Invalid state transitions (e.g., from `OFFER` back to `WISHLIST`) are validated and rejected.
- [ ] Interview scheduling sub-resource allows logging round types, scheduled timestamps, interviewer names, and notes.

### Milestone 7: Analytics Engine & Redis Caching
- [ ] Analytics service calculates conversion funnel metrics (Applied $\rightarrow$ Screening $\rightarrow$ Interview $\rightarrow$ Offer rates).
- [ ] Skill demand frequency query aggregates the most requested skills across all saved jobs vs primary resume.
- [ ] Average response time and application velocity metrics compute accurately.
- [ ] Redis caching on dashboard summary endpoint evicts reliably upon application status updates.

### Milestone 8: Frontend Application Setup & UI Shell
- [ ] React 18 + TypeScript + Vite project initialized with Tailwind CSS.
- [ ] Responsive UI shell with Sidebar, Navbar, breadcrumbs, and dark/light friendly styling.
- [ ] Axios client configured with JWT interceptor and automatic token refresh.
- [ ] Auth pages (Login, Register) with form validation and error handling.
- [ ] Protected route wrapper safeguarding internal pages.

### Milestone 9: Frontend Feature Implementation & Dashboard
- [ ] **Resumes Page:** Drag-and-drop file upload, parsed skill badge display, resume preview, and primary toggle.
- [ ] **Jobs Page:** Job creation modal with auto-extraction, search/filtering, and quick "Match with Primary Resume" action.
- [ ] **Match Analysis Modal:** Detailed visual match report showing circular score meter, matched/missing skill badges, and bullet improvements.
- [ ] **Applications Kanban Board:** Interactive multi-column board with drag-and-drop or status selector, interview scheduler modal, and timeline history.
- [ ] **Analytics Dashboard:** Visual KPI metric cards, funnel conversion chart, and top skill-gap bar chart.

### Milestone 10: End-to-End Integration, Dockerization & Polishing
- [ ] Multi-stage Dockerfiles for backend (Temurin JDK 21 $\rightarrow$ JRE 21) and frontend (Node 20 $\rightarrow$ Nginx).
- [ ] `docker compose up -d` boots the entire stack (PostgreSQL, Redis, Backend, Frontend) with zero manual intervention.
- [ ] OpenAPI / Swagger documentation accessible at `/swagger-ui/index.html` with interactive API testing.
- [ ] Clean, comprehensive `README.md` detailing architecture, setup steps, environment variables, and interview talking points.
- [ ] End-to-end user journey verified from signup to match analysis and application status tracking.
