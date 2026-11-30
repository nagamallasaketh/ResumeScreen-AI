# ResumeScreen AI — AI Resume Screening Platform

A full-stack hiring platform: students apply for jobs with their details, an
honest explainable AI engine scores each application against the job's required
skills, recruiters review applicants and send shortlist / test-result
notifications, shortlisted students unlock timed MCQ screening tests that are
auto-graded, and admins get platform-wide analytics.

Built as a portfolio project demonstrating a production-style Spring Boot backend,
a React SPA frontend, JWT security, and a real (non-mock) matching algorithm.

## How it works (the full journey)

1. **Register** — the app opens on registration ("Create student or recruiter
   account"); after registering you verify by signing in on the login page.
2. **Student applies** — the student fills their profile (phone, college,
   course, CGPA, graduation year, resume) and browses jobs. Each job card has an
   **Apply** button; applying asks for name, phone, email, CGPA, course and
   resume (pre-filled from the profile). Only applications enter the matching
   funnel — merely uploading a resume does not.
3. **AI matching** — on apply, the backend extracts skills from the resume and
   scores the application with TF-IDF-weighted cosine similarity. Applicants at
   or above the job's shortlist threshold are flagged shortlisted. Students see
   "Applied ✓" (and "SHORTLISTED" when earned) — never the threshold.
4. **Recruiter review** — the recruiter sees only their own jobs and only the
   students who applied, with full applicant data (contact, CGPA, course, skills,
   match %). They review the ranked list and click **Send shortlist
   notifications**.
5. **Notifications** — shortlisted students get an in-app 🔔 notification naming
   the job with a direct link to the assessment. Tests stay invisible until a
   student is shortlisted.
6. **Assessment** — the student takes the timed MCQ test; the backend auto-grades
   it (correct vs wrong counted per question) against the cutoff.
7. **Result messages** — the recruiter reviews each attempt and sends a detailed
   pass ("Congratulations…") or fail ("Thank you for your time…") notification.
8. **Analytics** — recruiters see per-job funnel stats (applied → shortlisted →
   attempted exam) plus score charts; admins see platform-wide analytics.

## Features

**For students**
- Student/recruiter registration, login (JWT), profile with CGPA
- Resume upload as `.pdf` (parsed with Apache PDFBox) or `.txt`, or paste resume text
- Browse jobs (location + map link, no threshold shown) and apply with details
- My applications: how many jobs applied, shortlisted status
- In-app notification bell (shortlisted / test passed / test failed) with deep links
- Timed MCQ tests unlocked only after shortlisting; auto-graded; attempt history

**For recruiters**
- Full CRUD on job postings (title, description, required skills, shortlist
  threshold, location, map link) — only their own jobs are visible
- Applicant rankings per job with contact/academic snapshot and threshold check
- One-click shortlist notifications (names the job, links the assessment)
- Test builder: CRUD tests linked to jobs, CRUD MCQ questions
- Per-student test results with pass/fail and one-click detailed result messages
- Analytics dashboard: applied / shortlisted / attempted funnel + score charts

**For admins**
- Platform overview with animated counters and charts (hiring funnel, conversion)
- Full tables: all students (profile + funnel counts), all recruiters (jobs posted),
  all jobs (recruiter, location, applied, shortlisted)

**Matching engine (honest explanation — no black box)**
1. `SkillExtractorService` scans resume text against a curated dictionary of ~95 tech
   skills using case-insensitive, boundary-aware phrase matching (so "Java" never
   matches "JavaScript", and "C++"/"CI/CD" tokenize correctly).
2. `MatchScoringService` builds a vocabulary from the union of the job's required
   skills and the resume's extracted skills, then creates TF-IDF-weighted vectors for
   both sides. TF = how often the skill phrase appears in the document; IDF =
   log-smoothed rarity of the skill across a background corpus of all job
   descriptions + all student resumes in the system (rare skills like "Kubernetes"
   weigh more than ubiquitous ones like "Git").
3. Cosine similarity of the two vectors × 100 = the match %.
4. Applicants scoring ≥ the job's `shortlistThreshold` are flagged `shortlisted`
   (re-scored whenever an application is submitted, a resume is updated, or a job
   is created/updated). Students never see the threshold — only recruiters do.

## Tech stack

| Layer    | Technology |
|----------|------------|
| Backend  | Java 21, Spring Boot 3.2.5, Spring Data JPA, Spring Security, Bean Validation |
| Auth     | JWT (jjwt 0.12.6), BCrypt password hashing, role-based access (ADMIN / RECRUITER / STUDENT) |
| Database | H2 (embedded, default) · MySQL profile included |
| Parsing  | Apache PDFBox (resume PDF text extraction) |
| Frontend | React 19 + Vite, react-router-dom, plain CSS design system (indigo/slate) |
| Build    | Maven 3.9, npm |

## How to run

### Backend (port 8080)

Requirements: **JDK 21** installed and on your PATH (check with `java -version`).
No Maven install needed — the project ships the Maven wrapper.

Windows (cmd):

```bat
cd backend
mvnw.cmd spring-boot:run
```

macOS / Linux:

```bash
cd backend
./mvnw spring-boot:run
```

The first run downloads Maven and all libraries (a few minutes). When you see
`Started AiResumeScreeningApplication` and `Tomcat started on port 8080`, the
backend is up. It uses an in-memory H2 database, so nothing else needs installing.

For MySQL instead of H2:

```bash
# create database + set credentials in src/main/resources/application-mysql.properties
mvnw.cmd spring-boot:run -Dspring.profiles.active=mysql
```

### Frontend (port 5173)

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 — the app talks to the backend at `http://localhost:8080/api`.
(CORS is already enabled on the backend, so the browser will allow these calls.)

Tip: a prebuilt copy of the frontend also ships in `frontend/dist` — you can serve
that folder with any static file server instead of running the dev server.

## Demo credentials (seeded on first startup)

| Role      | Email               | Password  |
|-----------|---------------------|-----------|
| Admin     | admin@demo.com      | admin123  |
| Recruiter | recruiter1@demo.com | rec123    |
| Recruiter | recruiter2@demo.com | rec123    |
| Student   | student1@demo.com   | stu123    |
| Student   | student2@demo.com   | stu123    |
| Student   | student3@demo.com   | stu123    |
| Student   | student4@demo.com   | stu123    |
| Student   | student5@demo.com   | stu123    |

Students can also self-register — registration always creates STUDENT accounts
(recruiter/admin accounts are seeded).

Seeded content: 3 job postings (Java Backend, React Frontend, Python/AI — each with
required skills + 60% shortlist threshold) and 1 MCQ screening test (8 questions)
linked to the Java Backend job.

## API overview

All endpoints are prefixed with `/api`. Auth endpoints are public; everything else
needs `Authorization: Bearer <JWT>`.

**Auth** — `POST /api/auth/register` (student only) · `POST /api/auth/login` → `{token, role, name, email}`

**Student** (`/api/students`, role STUDENT)
- `GET /me` · `PUT /me` — profile
- `POST /me/resume` — save pasted resume text · `POST /me/resume/file` — upload .pdf/.txt
- `POST /me/analyze/{jobId}` → `{matchScore, matchedSkills[], missingSkills[]}`
- `GET /jobs` — all jobs with my match %
- `GET /tests` · `GET /tests/job/{jobId}` — available tests
- `POST /tests/{id}/start` → `{attemptId, questions[] (no answers), endsAt}`
- `POST /attempts/{id}/submit` `{answers: {questionId: "A"}}` → `{score, passed}` (auto-graded, duration enforced)
- `GET /me/attempts` — my attempt history

**Recruiter** (`/api/recruiter`, roles RECRUITER/ADMIN)
- `GET|POST /jobs` · `GET|PUT|DELETE /jobs/{id}` — job CRUD (re-ranks candidates on change)
- `GET /jobs/{id}/rankings` — candidates sorted by match score with shortlist flags
- `GET|POST /tests` · `PUT|DELETE /tests/{id}` — test CRUD
- `GET|POST /tests/{id}/questions` · `PUT|DELETE /questions/{qid}` — question CRUD
- `GET /tests/{id}/results` — submitted attempts with pass/fail

**Admin** (`/api/admin`, role ADMIN)
- `GET /users` · `GET /overview`

Errors always return `{timestamp, status, error, message, path}` with proper HTTP codes.

## Project structure

```
ai-resume-screening/
├── backend/                          # Spring Boot 3.2 / Java 21 / Maven
│   └── src/main/java/com/resumescreening/
│       ├── entity/                   # User, StudentProfile, JobPosting, SkillMatch, Test, Question, TestAttempt
│       ├── repository/               # Spring Data JPA repositories
│       ├── service/                  # SkillExtractorService, MatchScoringService, UserService,
│       │                             # JobService, StudentService, TestService, ResumeParserService, DataSeeder
│       ├── controller/               # Auth, Student, Recruiter, Admin REST controllers
│       ├── security/                 # JwtUtil, JwtAuthFilter, SecurityConfig
│       ├── dto/                      # Request/response records with Bean Validation
│       └── exception/                # GlobalExceptionHandler, ResourceNotFoundException
├── frontend/                         # Vite + React 19 + react-router-dom
│   └── src/
│       ├── api.js                    # fetch wrapper (JWT header, error handling)
│       ├── AuthContext.jsx           # auth state + role info
│       ├── components/Layout.jsx     # navbar, ProtectedRoute, role home redirect
│       └── pages/                    # Login, Register, student/, recruiter/, admin/
└── README.md
```

## Screenshots

### Login
*(screenshot placeholder)*

### Student dashboard — job matches with % bars
*(screenshot placeholder)*

### Skill-gap analysis — matched vs missing skills
*(screenshot placeholder)*

### Recruiter — candidate rankings
*(screenshot placeholder)*

### Recruiter — test builder
*(screenshot placeholder)*

### Test taking with countdown timer
*(screenshot placeholder)*

### Admin overview
*(screenshot placeholder)*
