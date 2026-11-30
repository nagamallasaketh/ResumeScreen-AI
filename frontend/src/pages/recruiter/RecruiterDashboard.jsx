import { useEffect, useMemo, useState } from "react";
import { useAuth } from "../../AuthContext";
import CountUp from "../../components/CountUp";

const emptyJob = { title: "", companyName: "", description: "", requiredSkills: "", shortlistThreshold: 60, location: "", mapLink: "" };
const emptyTest = { jobId: "", title: "", durationMinutes: 20, cutoffMarks: 6, totalMarks: 10 };
const emptyQ = { text: "", optionA: "", optionB: "", optionC: "", optionD: "", correctOption: "A", marks: 1 };

/* ---------- small SVG charts ---------- */

function Donut({ value, total, size = 140 }) {
  const pct = total === 0 ? 0 : (value / total) * 100;
  const r = 54;
  const c = 2 * Math.PI * r;
  return (
    <svg width={size} height={size} viewBox="0 0 140 140" className="chart-anim">
      <circle cx="70" cy="70" r={r} fill="none" stroke="var(--slate-200)" strokeWidth="16" />
      <circle cx="70" cy="70" r={r} fill="none" stroke="url(#donutGrad)" strokeWidth="16"
        strokeLinecap="round" strokeDasharray={`${pct} 100`} pathLength="100"
        transform="rotate(-90 70 70)" className="donut-arc" />
      <defs>
        <linearGradient id="donutGrad" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stopColor="#6366f1" />
          <stop offset="100%" stopColor="#a855f7" />
        </linearGradient>
      </defs>
      <text x="70" y="66" textAnchor="middle" className="donut-num">{pct.toFixed(0)}%</text>
      <text x="70" y="86" textAnchor="middle" className="donut-lbl">shortlisted</text>
    </svg>
  );
}

function Histogram({ scores }) {
  const buckets = [0, 0, 0, 0, 0];
  scores.forEach((s) => {
    const i = Math.min(4, Math.floor(s / 20));
    buckets[i] += 1;
  });
  const max = Math.max(1, ...buckets);
  const labels = ["0–20", "20–40", "40–60", "60–80", "80–100"];
  return (
    <div className="hist">
      {buckets.map((n, i) => (
        <div className="hist-col" key={i}>
          <div className="hist-val">{n}</div>
          <div className="hist-bar-wrap">
            <div className="hist-bar" style={{ height: `${(n / max) * 100}%` }} />
          </div>
          <div className="hist-lbl">{labels[i]}</div>
        </div>
      ))}
    </div>
  );
}

/* ---------- dashboard ---------- */

export default function RecruiterDashboard() {
  const { authFetch } = useAuth();
  const [tab, setTab] = useState("jobs");
  const [jobs, setJobs] = useState([]);
  const [tests, setTests] = useState([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  // jobs
  const [jobForm, setJobForm] = useState(emptyJob);
  const [editingJob, setEditingJob] = useState(null);
  // rankings
  const [rankJobId, setRankJobId] = useState("");
  const [rankings, setRankings] = useState([]);
  const [jobStats, setJobStats] = useState(null);
  const [notifyMsg, setNotifyMsg] = useState("");
  const [notifyBusy, setNotifyBusy] = useState(false);
  // tests
  const [testForm, setTestForm] = useState(emptyTest);
  const [editingTest, setEditingTest] = useState(null);
  const [qTestId, setQTestId] = useState("");
  const [questions, setQuestions] = useState([]);
  const [qForm, setQForm] = useState(emptyQ);
  const [editingQ, setEditingQ] = useState(null);
  // results
  const [resTestId, setResTestId] = useState("");
  const [results, setResults] = useState([]);
  const [resNotifyBusy, setResNotifyBusy] = useState(null);

  const load = async () => {
    setLoading(true);
    try {
      const [j, t] = await Promise.all([
        authFetch("/recruiter/jobs"),
        authFetch("/recruiter/tests"),
      ]);
      setJobs(j);
      setTests(t);
      if (j.length > 0 && !rankJobId) setRankJobId(String(j[0].id));
    } catch (e) { setError(e.message); }
    finally { setLoading(false); }
  };

  useEffect(() => { load(); }, []);

  useEffect(() => {
    if (rankJobId) {
      setNotifyMsg("");
      Promise.all([
        authFetch(`/recruiter/jobs/${rankJobId}/rankings`),
        authFetch(`/recruiter/jobs/${rankJobId}/stats`),
      ]).then(([r, s]) => { setRankings(r); setJobStats(s); })
        .catch((e) => setError(e.message));
    }
  }, [rankJobId]);

  const selectedJob = useMemo(
    () => jobs.find((j) => String(j.id) === String(rankJobId)),
    [jobs, rankJobId]
  );

  const analytics = useMemo(() => {
    const scores = rankings.map((r) => r.matchScore);
    if (jobStats) {
      return {
        scores,
        shortlisted: jobStats.shortlisted,
        avg: jobStats.avgScore,
        total: jobStats.applied,
        attempted: jobStats.attempted,
      };
    }
    const shortlisted = rankings.filter((r) => r.shortlisted).length;
    const avg = scores.length ? scores.reduce((a, b) => a + b, 0) / scores.length : 0;
    return { scores, shortlisted, avg, total: rankings.length, attempted: 0 };
  }, [rankings, jobStats]);

  const loadQuestions = async (testId) => {
    setQTestId(String(testId));
    setEditingQ(null);
    setQForm(emptyQ);
    try {
      setQuestions(await authFetch(`/recruiter/tests/${testId}/questions`));
    } catch (e) { setError(e.message); }
  };

  const loadResults = async (testId) => {
    setResTestId(String(testId));
    try {
      setResults(await authFetch(`/recruiter/tests/${testId}/results`));
    } catch (e) { setError(e.message); }
  };

  // ---- job CRUD ----
  const submitJob = async (e) => {
    e.preventDefault();
    setError("");
    try {
      const payload = { ...jobForm, shortlistThreshold: parseFloat(jobForm.shortlistThreshold) || 60 };
      if (editingJob) {
        await authFetch(`/recruiter/jobs/${editingJob}`, { method: "PUT", body: payload });
      } else {
        await authFetch("/recruiter/jobs", { method: "POST", body: payload });
      }
      setJobForm(emptyJob); setEditingJob(null);
      const j = await authFetch("/recruiter/jobs"); setJobs(j);
      if (j.length > 0 && !rankJobId) setRankJobId(String(j[0].id));
    } catch (e2) { setError(e2.message); }
  };

  const deleteJob = async (id) => {
    if (!window.confirm("Delete this job posting?")) return;
    try {
      await authFetch(`/recruiter/jobs/${id}`, { method: "DELETE" });
      const j = jobs.filter((x) => x.id !== id);
      setJobs(j);
      if (String(rankJobId) === String(id)) {
        setRankJobId(j.length ? String(j[0].id) : "");
        setRankings([]);
      }
    } catch (e) { setError(e.message); }
  };

  // ---- notify shortlisted ----
  const sendShortlistNotifications = async () => {
    if (!rankJobId) return;
    const jobHasTest = tests.some((t) => String(t.jobId) === String(rankJobId));
    const confirmMsg = jobHasTest
      ? "Send the shortlist notification to every shortlisted candidate not yet notified?"
      : "⚠️ This job has NO assessment yet. Students will be told about a test that doesn't exist. Create the test first (Tests tab), or send anyway?";
    if (!window.confirm(confirmMsg)) return;
    setNotifyBusy(true);
    setNotifyMsg("");
    try {
      const r = await authFetch(`/recruiter/jobs/${rankJobId}/notify-shortlisted`, { method: "POST" });
      const noTestWarn = !r.hasTest
        ? " ⚠️ This job has no assessment yet — create one in the Tests tab so students have an exam to take."
        : "";
      setNotifyMsg(r.notified > 0
        ? `📩 Notifications sent to ${r.notified} candidate${r.notified === 1 ? "" : "s"}.${noTestWarn}`
        : `Everyone shortlisted has already been notified.${noTestWarn}`);
      setRankings(await authFetch(`/recruiter/jobs/${rankJobId}/rankings`));
    } catch (e) { setNotifyMsg("Error: " + e.message); }
    finally { setNotifyBusy(false); }
  };

  // ---- test CRUD ----
  const submitTest = async (e) => {
    e.preventDefault();
    setError("");
    try {
      const payload = {
        ...testForm,
        jobId: parseInt(testForm.jobId, 10),
        durationMinutes: parseInt(testForm.durationMinutes, 10),
        cutoffMarks: parseFloat(testForm.cutoffMarks),
        totalMarks: parseFloat(testForm.totalMarks),
      };
      if (editingTest) {
        await authFetch(`/recruiter/tests/${editingTest}`, { method: "PUT", body: payload });
      } else {
        await authFetch("/recruiter/tests", { method: "POST", body: payload });
      }
      setTestForm(emptyTest); setEditingTest(null);
      setTests(await authFetch("/recruiter/tests"));
    } catch (e2) { setError(e2.message); }
  };

  const deleteTest = async (id) => {
    if (!window.confirm("Delete this test and its questions?")) return;
    try {
      await authFetch(`/recruiter/tests/${id}`, { method: "DELETE" });
      setTests(tests.filter((t) => t.id !== id));
      if (qTestId === String(id)) { setQTestId(""); setQuestions([]); }
    } catch (e) { setError(e.message); }
  };

  // ---- question CRUD ----
  const submitQuestion = async (e) => {
    e.preventDefault();
    setError("");
    try {
      const payload = { ...qForm, marks: parseFloat(qForm.marks) || 1 };
      if (editingQ) {
        await authFetch(`/recruiter/questions/${editingQ}`, { method: "PUT", body: payload });
      } else {
        await authFetch(`/recruiter/tests/${qTestId}/questions`, { method: "POST", body: payload });
      }
      setQForm(emptyQ); setEditingQ(null);
      setQuestions(await authFetch(`/recruiter/tests/${qTestId}/questions`));
    } catch (e2) { setError(e2.message); }
  };

  const deleteQuestion = async (qid) => {
    if (!window.confirm("Delete this question?")) return;
    try {
      await authFetch(`/recruiter/questions/${qid}`, { method: "DELETE" });
      setQuestions(questions.filter((q) => q.id !== qid));
    } catch (e) { setError(e.message); }
  };

  // ---- notify test result ----
  const sendResultNotification = async (attemptId) => {
    setResNotifyBusy(attemptId);
    try {
      await authFetch(`/recruiter/attempts/${attemptId}/notify-result`, { method: "POST" });
      setResults(results.map((r) => (r.attemptId === attemptId ? { ...r, resultNotified: true } : r)));
    } catch (e) { setError(e.message); }
    finally { setResNotifyBusy(null); }
  };

  if (loading) return <div className="empty">Loading recruiter dashboard…</div>;

  const tabs = [
    ["jobs", "Job postings"],
    ["rankings", "Candidate rankings"],
    ["analytics", "Analytics"],
    ["tests", "Tests & questions"],
    ["results", "Test results"],
  ];

  return (
    <>
      <h1 className="page-title">Recruiter dashboard</h1>
      <p className="page-sub">Your jobs, your candidates — nothing from other recruiters appears here.</p>
      {error && <div className="api-error">{error}</div>}
      <div className="tabs">
        {tabs.map(([v, lbl]) => (
          <button key={v} className={`tab ${tab === v ? "active" : ""}`} onClick={() => setTab(v)}>
            {lbl}
          </button>
        ))}
      </div>

      {tab === "jobs" && (
        <div className="grid-2">
          <div className="card card-anim">
            <h3>{editingJob ? "Edit job posting" : "New job posting"}</h3>
            <form onSubmit={submitJob}>
              <div className="field"><label>Title</label>
                <input className="input" value={jobForm.title}
                  onChange={(e) => setJobForm({ ...jobForm, title: e.target.value })} required /></div>
              <div className="field"><label>Company name</label>
                <input className="input" value={jobForm.companyName}
                  onChange={(e) => setJobForm({ ...jobForm, companyName: e.target.value })}
                  placeholder="e.g. TechSolutions Pvt Ltd" required /></div>
              <div className="field"><label>Description</label>
                <textarea className="textarea" style={{ minHeight: 90 }} value={jobForm.description}
                  onChange={(e) => setJobForm({ ...jobForm, description: e.target.value })} /></div>
              <div className="field"><label>Required skills (comma separated)</label>
                <input className="input" value={jobForm.requiredSkills}
                  onChange={(e) => setJobForm({ ...jobForm, requiredSkills: e.target.value })}
                  placeholder="Java, Spring Boot, MySQL" required /></div>
              <div className="grid-2">
                <div className="field"><label>Shortlist threshold (%)</label>
                  <input className="input" type="number" min="0" max="100" step="0.1"
                    value={jobForm.shortlistThreshold}
                    onChange={(e) => setJobForm({ ...jobForm, shortlistThreshold: e.target.value })} /></div>
                <div className="field"><label>Location</label>
                  <input className="input" value={jobForm.location}
                    onChange={(e) => setJobForm({ ...jobForm, location: e.target.value })}
                    placeholder="Tech Solutions, near ORR, Nanakramguda, Hyderabad" /></div>
              </div>
              <div className="field"><label>Map link (exact location)</label>
                <input className="input" value={jobForm.mapLink}
                  onChange={(e) => setJobForm({ ...jobForm, mapLink: e.target.value })}
                  placeholder="https://www.google.com/maps/search/?api=1&query=…" /></div>
              <div className="btn-row">
                <button className="btn btn-primary">{editingJob ? "Update job" : "Create job"}</button>
                {editingJob && <button type="button" className="btn btn-secondary"
                  onClick={() => { setEditingJob(null); setJobForm(emptyJob); }}>Cancel</button>}
              </div>
            </form>
          </div>
          <div>
            {jobs.map((j, idx) => (
              <div className="card card-anim" key={j.id} style={{ animationDelay: `${idx * 60}ms` }}>
                <div className="row-between">
                  <h3 style={{ margin: 0 }}>{j.title}</h3>
                  <span className="badge badge-indigo">{j.shortlistThreshold}% threshold</span>
                </div>
                {j.companyName && <p className="muted" style={{ margin: "0.25rem 0", fontWeight: 600 }}>🏢 {j.companyName}</p>}
                <p className="muted">{j.requiredSkills}</p>
                {j.location && <p className="muted">📍 {j.location}</p>}
                <div className="btn-row">
                  <button className="btn btn-secondary btn-sm" onClick={() => {
                    setEditingJob(j.id);
                    setJobForm({
                      title: j.title, companyName: j.companyName || "",
                      description: j.description || "", requiredSkills: j.requiredSkills,
                      shortlistThreshold: j.shortlistThreshold,
                      location: j.location || "", mapLink: j.mapLink || "",
                    });
                  }}>Edit</button>
                  <button className="btn btn-danger btn-sm" onClick={() => deleteJob(j.id)}>Delete</button>
                  <button className="btn btn-secondary btn-sm" onClick={() => { setRankJobId(String(j.id)); setTab("rankings"); }}>
                    View rankings
                  </button>
                </div>
              </div>
            ))}
            {jobs.length === 0 && <div className="empty">No job postings yet — create one.</div>}
          </div>
        </div>
      )}

      {tab === "rankings" && (
        <div className="card card-anim">
          <div className="row-between">
            <div className="field" style={{ maxWidth: 400, marginBottom: 0 }}>
              <label>Job posting</label>
              <select className="select" value={rankJobId} onChange={(e) => setRankJobId(e.target.value)}>
                {jobs.map((j) => <option key={j.id} value={j.id}>{j.title}</option>)}
              </select>
            </div>
            <button className="btn btn-primary" disabled={notifyBusy || !rankJobId}
              onClick={sendShortlistNotifications}>
              {notifyBusy ? "Sending…" : "📩 Send shortlist notifications"}
            </button>
          </div>
          {notifyMsg && <p className="muted mt">{notifyMsg}</p>}
          <div className="table-wrap mt">
            <table className="data">
              <thead><tr><th>#</th><th>Applicant</th><th>Contact</th><th>Course · CGPA</th><th>Match %</th><th>Matched skills</th><th>Shortlist</th><th>Notified</th></tr></thead>
              <tbody>
                {rankings.map((r, i) => (
                  <tr key={r.studentId}>
                    <td>{i + 1}</td>
                    <td><strong>{r.applicantName || r.studentName}</strong>
                      <div className="muted">{r.college || "—"}</div></td>
                    <td className="muted">{r.applicantPhone || "—"}<br />{r.applicantEmail || ""}</td>
                    <td className="muted">{r.applicantCourse || "—"}{r.applicantCgpa != null ? ` · ${r.applicantCgpa}` : ""}</td>
                    <td><strong style={{ color: "var(--indigo-700)" }}>{r.matchScore.toFixed(1)}%</strong></td>
                    <td className="muted">{r.matchedSkills || "—"}</td>
                    <td>{r.shortlisted
                      ? <span className="badge badge-green">SHORTLISTED</span>
                      : <span className="badge badge-slate">—</span>}</td>
                    <td>{r.shortlistNotified
                      ? <span className="badge badge-indigo">Notified ✓</span>
                      : <span className="muted">—</span>}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {rankings.length === 0 && <div className="empty">No applications yet — rankings appear once students apply.</div>}
        </div>
      )}

      {tab === "analytics" && (
        <>
          <div className="card card-anim">
            <div className="field" style={{ maxWidth: 400, marginBottom: 0 }}>
              <label>Job posting</label>
              <select className="select" value={rankJobId} onChange={(e) => setRankJobId(e.target.value)}>
                {jobs.map((j) => <option key={j.id} value={j.id}>{j.title}</option>)}
              </select>
            </div>
          </div>
          {selectedJob ? (
            <>
              <div className="grid-3">
                <div className="stat card-anim"><div className="num"><CountUp value={analytics.total} /></div><div className="lbl">Applied</div></div>
                <div className="stat card-anim" style={{ animationDelay: "60ms" }}><div className="num"><CountUp value={analytics.shortlisted} /></div><div className="lbl">Shortlisted</div></div>
                <div className="stat card-anim" style={{ animationDelay: "120ms" }}><div className="num"><CountUp value={analytics.attempted} /></div><div className="lbl">Attempted exam</div></div>
              </div>
              <div className="grid-3">
                <div className="stat card-anim" style={{ animationDelay: "160ms" }}><div className="num">{analytics.avg.toFixed(1)}%</div><div className="lbl">Avg match score</div></div>
                <div className="stat card-anim" style={{ animationDelay: "200ms" }}><div className="num">{analytics.total ? ((analytics.shortlisted / analytics.total) * 100).toFixed(0) : 0}%</div><div className="lbl">Shortlist rate</div></div>
                <div className="stat card-anim" style={{ animationDelay: "240ms" }}><div className="num">{selectedJob.shortlistThreshold}%</div><div className="lbl">Threshold</div></div>
              </div>
              <div className="grid-2">
                <div className="card card-anim">
                  <h3>Shortlist share</h3>
                  <div style={{ display: "flex", justifyContent: "center" }}>
                    <Donut value={analytics.shortlisted} total={analytics.total} />
                  </div>
                  <p className="muted" style={{ textAlign: "center" }}>
                    {analytics.shortlisted} of {analytics.total} candidates at or above the {selectedJob.shortlistThreshold}% threshold
                  </p>
                </div>
                <div className="card card-anim" style={{ animationDelay: "80ms" }}>
                  <h3>Match-score distribution</h3>
                  <Histogram scores={analytics.scores} />
                </div>
              </div>
            </>
          ) : (
            <div className="empty">Create a job posting to see analytics.</div>
          )}
        </>
      )}

      {tab === "tests" && (
        <>
          <div className="grid-2">
            <div className="card card-anim">
              <h3>{editingTest ? "Edit test" : "New test"}</h3>
              <form onSubmit={submitTest}>
                <div className="field"><label>Linked job</label>
                  <select className="select" value={testForm.jobId}
                    onChange={(e) => setTestForm({ ...testForm, jobId: e.target.value })} required>
                    <option value="">Select a job…</option>
                    {jobs.map((j) => <option key={j.id} value={j.id}>{j.title}</option>)}
                  </select></div>
                <div className="field"><label>Title</label>
                  <input className="input" value={testForm.title}
                    onChange={(e) => setTestForm({ ...testForm, title: e.target.value })} required /></div>
                <div className="grid-3">
                  <div className="field"><label>Duration (min)</label>
                    <input className="input" type="number" min="1" value={testForm.durationMinutes}
                      onChange={(e) => setTestForm({ ...testForm, durationMinutes: e.target.value })} /></div>
                  <div className="field"><label>Cutoff marks</label>
                    <input className="input" type="number" step="0.5" value={testForm.cutoffMarks}
                      onChange={(e) => setTestForm({ ...testForm, cutoffMarks: e.target.value })} /></div>
                  <div className="field"><label>Total marks</label>
                    <input className="input" type="number" step="0.5" value={testForm.totalMarks}
                      onChange={(e) => setTestForm({ ...testForm, totalMarks: e.target.value })} /></div>
                </div>
                <div className="btn-row">
                  <button className="btn btn-primary">{editingTest ? "Update test" : "Create test"}</button>
                  {editingTest && <button type="button" className="btn btn-secondary"
                    onClick={() => { setEditingTest(null); setTestForm(emptyTest); }}>Cancel</button>}
                </div>
              </form>
            </div>
            <div>
              {tests.map((t) => (
                <div className="card card-anim" key={t.id}>
                  <div className="row-between">
                    <div>
                      <h3 style={{ margin: 0 }}>{t.title}</h3>
                      <div className="muted">{t.jobTitle} · {t.durationMinutes} min · cutoff {t.cutoffMarks}/{t.totalMarks}</div>
                    </div>
                  </div>
                  <div className="btn-row">
                    <button className="btn btn-secondary btn-sm" onClick={() => loadQuestions(t.id)}>Manage questions</button>
                    <button className="btn btn-secondary btn-sm" onClick={() => {
                      setEditingTest(t.id);
                      setTestForm({ jobId: String(t.jobId), title: t.title, durationMinutes: t.durationMinutes, cutoffMarks: t.cutoffMarks, totalMarks: t.totalMarks });
                    }}>Edit</button>
                    <button className="btn btn-danger btn-sm" onClick={() => deleteTest(t.id)}>Delete</button>
                    <button className="btn btn-secondary btn-sm" onClick={() => { loadResults(t.id); setTab("results"); }}>Results</button>
                  </div>
                </div>
              ))}
              {tests.length === 0 && <div className="empty">No tests yet — create one.</div>}
            </div>
          </div>

          {qTestId && (
            <div className="card mt card-anim">
              <h3>Questions — {tests.find((t) => String(t.id) === qTestId)?.title}</h3>
              <div className="table-wrap">
                <table className="data">
                  <thead><tr><th>#</th><th>Question</th><th>Options</th><th>Answer</th><th>Marks</th><th></th></tr></thead>
                  <tbody>
                    {questions.map((q, i) => (
                      <tr key={q.id}>
                        <td>{i + 1}</td>
                        <td>{q.text}</td>
                        <td className="muted">A) {q.optionA}<br />B) {q.optionB}<br />C) {q.optionC}<br />D) {q.optionD}</td>
                        <td><span className="badge badge-green">{q.correctOption}</span></td>
                        <td>{q.marks}</td>
                        <td style={{ whiteSpace: "nowrap" }}>
                          <button className="btn btn-secondary btn-sm" onClick={() => {
                            setEditingQ(q.id);
                            setQForm({ text: q.text, optionA: q.optionA, optionB: q.optionB, optionC: q.optionC, optionD: q.optionD, correctOption: q.correctOption, marks: q.marks });
                          }}>Edit</button>{" "}
                          <button className="btn btn-danger btn-sm" onClick={() => deleteQuestion(q.id)}>Delete</button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {questions.length === 0 && <div className="empty">No questions yet — add the first one below.</div>}
              <h3 className="mt">{editingQ ? "Edit question" : "Add question"}</h3>
              <form onSubmit={submitQuestion}>
                <div className="field"><label>Question text</label>
                  <textarea className="textarea" style={{ minHeight: 60 }} value={qForm.text}
                    onChange={(e) => setQForm({ ...qForm, text: e.target.value })} required /></div>
                <div className="grid-2">
                  {[["optionA", "Option A"], ["optionB", "Option B"], ["optionC", "Option C"], ["optionD", "Option D"]].map(([k, lbl]) => (
                    <div className="field" key={k}><label>{lbl}</label>
                      <input className="input" value={qForm[k]}
                        onChange={(e) => setQForm({ ...qForm, [k]: e.target.value })} required /></div>
                  ))}
                </div>
                <div className="grid-2">
                  <div className="field"><label>Correct option</label>
                    <select className="select" value={qForm.correctOption}
                      onChange={(e) => setQForm({ ...qForm, correctOption: e.target.value })}>
                      {["A", "B", "C", "D"].map((o) => <option key={o} value={o}>{o}</option>)}
                    </select></div>
                  <div className="field"><label>Marks</label>
                    <input className="input" type="number" step="0.5" min="0.5" value={qForm.marks}
                      onChange={(e) => setQForm({ ...qForm, marks: e.target.value })} /></div>
                </div>
                <div className="btn-row">
                  <button className="btn btn-primary">{editingQ ? "Update question" : "Add question"}</button>
                  {editingQ && <button type="button" className="btn btn-secondary"
                    onClick={() => { setEditingQ(null); setQForm(emptyQ); }}>Cancel</button>}
                </div>
              </form>
            </div>
          )}
        </>
      )}

      {tab === "results" && (
        <div className="card card-anim">
          <div className="field" style={{ maxWidth: 400 }}>
            <label>Test</label>
            <select className="select" value={resTestId} onChange={(e) => loadResults(e.target.value)}>
              <option value="">Select a test…</option>
              {tests.map((t) => <option key={t.id} value={t.id}>{t.title} ({t.jobTitle})</option>)}
            </select>
          </div>
          {resTestId && (
            <div className="table-wrap">
              <table className="data">
                <thead><tr><th>Student</th><th>Score</th><th>Cutoff</th><th>Status</th><th>Result message</th></tr></thead>
                <tbody>
                  {results.map((r) => (
                    <tr key={r.attemptId}>
                      <td><strong>{r.studentName}</strong></td>
                      <td><strong>{r.score} / {r.totalMarks}</strong></td>
                      <td className="muted">{r.cutoffMarks}</td>
                      <td>{r.passed
                        ? <span className="badge badge-green">PASSED</span>
                        : <span className="badge badge-amber">NOT PASSED</span>}</td>
                      <td>
                        {r.resultNotified
                          ? <span className="badge badge-indigo">Sent ✓</span>
                          : <button className="btn btn-primary btn-sm"
                              disabled={resNotifyBusy === r.attemptId}
                              onClick={() => sendResultNotification(r.attemptId)}>
                              {resNotifyBusy === r.attemptId ? "Sending…" : "📩 Send result"}
                            </button>}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {results.length === 0 && <div className="empty">No submissions yet for this test.</div>}
            </div>
          )}
        </div>
      )}
    </>
  );
}
