# ResumeScreen AI — Interview Demo Script

Keep it under 5 minutes live. Seeded demo logins are in the project README.

## The 60-second pitch

"ResumeScreen AI is a full-stack hiring platform I built with Spring Boot and
React. Students apply for jobs with their details; an explainable AI engine
scores each application against the job's required skills using TF-IDF-weighted
cosine similarity; recruiters review ranked applicants and send shortlist and
test-result notifications; shortlisted students unlock timed MCQ screening tests
that are auto-graded; and there's a full analytics layer for recruiters plus an
admin overview of the whole platform. It's secured throughout with JWT and
role-based access — students, recruiters and admins each see only what they're
entitled to."

## Live demo flow (in this order)

1. **Register as a student** — landing page is registration first ("Create student
   or recruiter account"). After signing up, you must log in (no auto-login).
2. **Browse + Apply** — job cards show an Apply button (no "not shortlisted"
   stamps). Apply asks for name, phone, email, CGPA, course, resume — pre-filled
   from the profile. Point out: merely uploading a resume never enters you into
   matching; only an explicit application does.
3. **Log in as recruiter** (seeded account) — rankings show ONLY applicants, with
   phone, email, CGPA, course, extracted skills, match % and threshold check.
   Point out: recruiters see only their own jobs (ownership enforced, 403
   otherwise).
4. **Send shortlist notifications** — recruiter reviews the ranked list, clicks
   send. Then log back in as the student: the 🔔 notification names the job and
   links straight to the assessment.
5. **Take the test** — timed MCQ, invisible until shortlisted. Submit →
   auto-graded instantly (8/8 in the demo test).
6. **Result message** — recruiter reviews the attempt, sends the long
   personalized pass/fail notification.
7. **Analytics** — recruiter per-job funnel (applied → shortlisted → attempted
   exam), score charts; admin overview (platform counters, funnel, conversion
   charts, student/recruiter/job tables).

## 30-second architecture answer

"Spring Boot 3 backend with Spring Data JPA over H2 (MySQL profile included),
Spring Security with JWT and BCrypt, role-based access enforced at the API layer.
Frontend is React 19 + Vite SPA. Resumes are parsed with Apache PDFBox; skills
are extracted against a ~95-skill curated dictionary with boundary-aware matching
(so 'Java' never matches 'JavaScript'); scoring is TF-IDF-weighted cosine
similarity between job skills and resume skills, times 100. Matching re-runs on
every application, resume update and job change."

## 5 questions interviewers will ask (and short answers)

1. **"How does your matching actually work?"**
   Skill dictionary (~95 tech skills, case-insensitive boundary-aware phrase
   matching) → TF-IDF-weighted vectors over the union of job and resume skills
   → cosine similarity × 100 = match %. Rare skills weigh more than ubiquitous
   ones. Shortlist flag is set iff score ≥ job threshold, in all three paths
   (apply, resume update, job create/update).

2. **"How did you secure it?"**
   JWT auth, BCrypt passwords, role-based access (ADMIN / RECRUITER / STUDENT)
   enforced server-side: recruiters are scoped to their own jobs and see only
   applicants; students never see thresholds or tests they haven't earned; nobody
   sees another student's data.

3. **"Why hide the threshold from students?"**
   Fairness-by-design: a student who only uploads a resume isn't in the funnel at
   all, and applicants see 'Applied ✓' / 'SHORTLISTED' states instead of a
   score they can't act on. The threshold is a recruiter-side business rule.

4. **"How do notifications work?"**
   Nothing is automatic — the recruiter reviews the ranked shortlist and clicks
   send (idempotent), and likewise reviews each attempt before sending the
   personalized result message. Shortlist notifications carry a deep link to the
   assessment.

5. **"What would you do differently at scale?"**
   Move matching to an async worker (queue) instead of synchronous scoring,
   cache the IDF corpus, paginate rankings, add rate-limiting and refresh-token
   rotation, and swap H2 for MySQL/Postgres in production (the profile is
   already in place).
