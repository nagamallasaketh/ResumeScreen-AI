import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../../AuthContext";

const emptyApply = { name: "", phone: "", email: "", cgpa: "", course: "", resumeText: "" };

function firstSentences(text, n) {
  if (!text) return "";
  const parts = text.split(/(?<=[.!?])\s+/);
  if (parts.length <= n) return text;
  return parts.slice(0, n).join(" ");
}

function JobCard({ j, idx, applied, tests, openApply }) {
  const [expanded, setExpanded] = useState(false);
  const preview = firstSentences(j.description, 4);
  const isTruncated = preview.length < (j.description || "").length;
  return (
    <div className="card card-anim" key={j.jobId} style={{ animationDelay: `${idx * 60}ms` }}>
      <div className="row-between">
        <h3 style={{ margin: 0 }}>{j.title}</h3>
        {applied && <span className="badge badge-indigo">Applied ✓</span>}
      </div>
      {j.companyName && (
        <p className="muted" style={{ margin: "0.25rem 0", fontWeight: 600 }}>🏢 {j.companyName}</p>
      )}
      <p className="muted" style={{ whiteSpace: "pre-wrap" }}>
        {expanded ? j.description : preview}
      </p>
      {isTruncated && (
        <button className="btn btn-secondary btn-sm" style={{ marginBottom: "0.5rem" }}
          onClick={() => setExpanded(!expanded)}>
          {expanded ? "Show less" : "Read more"}
        </button>
      )}
      {expanded && (
        <>
          <div className="muted" style={{ marginBottom: "0.5rem" }}>
            <strong>Required skills:</strong> {j.requiredSkills}
          </div>
        </>
      )}
      {(j.location || j.mapLink) && (
        <div className="muted" style={{ marginBottom: "0.5rem" }}>
          📍 {j.location}
          {j.mapLink && (
            <> · <a href={j.mapLink} target="_blank" rel="noreferrer">View map</a></>
          )}
        </div>
      )}
      {!expanded && (
        <div className="muted" style={{ marginBottom: "0.5rem" }}>
          Required: {j.requiredSkills}
        </div>
      )}
      {applied ? (
        <div className="btn-row">
          {tests.filter((t) => t.jobId === j.jobId).map((t) => (
            <Link key={t.id} className="btn btn-primary btn-sm" style={{ textDecoration: "none" }}
              to={`/student/test/${t.id}`}>
              Take test: {t.title}
            </Link>
          ))}
        </div>
      ) : (
        <div className="btn-row">
          <button className="btn btn-primary btn-sm" onClick={() => openApply(j)}>
            Apply for this job
          </button>
        </div>
      )}
    </div>
  );
}

export default function StudentDashboard() {
  const { authFetch, user } = useAuth();
  const [tab, setTab] = useState("jobs");
  const [jobs, setJobs] = useState([]);
  const [profile, setProfile] = useState(null);
  const [tests, setTests] = useState([]);
  const [attempts, setAttempts] = useState([]);
  const [applications, setApplications] = useState([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  // profile form
  const [form, setForm] = useState({ phone: "", college: "", degree: "", graduationYear: "", cgpa: "" });
  // resume
  const [resumeText, setResumeText] = useState("");
  const [resumeBusy, setResumeBusy] = useState(false);
  const [resumeMsg, setResumeMsg] = useState("");
  // apply modal
  const [applyJob, setApplyJob] = useState(null);
  const [applyForm, setApplyForm] = useState(emptyApply);
  const [applyFile, setApplyFile] = useState(null);
  const [applyBusy, setApplyBusy] = useState(false);
  const [applyError, setApplyError] = useState("");

  const load = async () => {
    setLoading(true);
    setError("");
    try {
      const [j, p, t, a, apps] = await Promise.all([
        authFetch("/students/jobs"),
        authFetch("/students/me"),
        authFetch("/students/tests"),
        authFetch("/students/me/attempts"),
        authFetch("/students/me/applications"),
      ]);
      setJobs(j);
      setProfile(p);
      setForm({
        phone: p.phone || "", college: p.college || "",
        degree: p.degree || "", graduationYear: p.graduationYear || "",
        cgpa: p.cgpa ?? "",
      });
      setTests(t);
      setAttempts(a);
      setApplications(apps);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const refreshJobs = async () => {
    const [j, apps] = await Promise.all([
      authFetch("/students/jobs"),
      authFetch("/students/me/applications"),
    ]);
    setJobs(j);
    setApplications(apps);
  };

  const saveProfile = async (e) => {
    e.preventDefault();
    setError("");
    try {
      const p = await authFetch("/students/me", {
        method: "PUT",
        body: {
          phone: form.phone || null,
          college: form.college || null,
          degree: form.degree || null,
          graduationYear: form.graduationYear ? parseInt(form.graduationYear, 10) : null,
          cgpa: form.cgpa === "" ? null : parseFloat(form.cgpa),
        },
      });
      setProfile(p);
      setResumeMsg("Profile saved.");
    } catch (e2) { setError(e2.message); }
  };

  const saveResumeText = async () => {
    if (!resumeText.trim()) { setResumeMsg("Paste your resume text first."); return; }
    setResumeBusy(true);
    setResumeMsg("");
    try {
      const p = await authFetch("/students/me/resume", {
        method: "POST", body: { resumeText },
      });
      setProfile(p);
      setResumeText("");
      setResumeMsg(`Resume saved — ${p.extractedSkills.length} skills detected. Applied jobs re-scored.`);
      await refreshJobs();
    } catch (e) { setResumeMsg("Error: " + e.message); }
    finally { setResumeBusy(false); }
  };

  const uploadResumeFile = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const fd = new FormData();
    fd.append("file", file);
    setResumeBusy(true);
    setResumeMsg("");
    try {
      const p = await authFetch("/students/me/resume/file", { method: "POST", formData: fd });
      setProfile(p);
      setResumeMsg(`File parsed — ${p.extractedSkills.length} skills detected. Applied jobs re-scored.`);
      await refreshJobs();
    } catch (err) { setResumeMsg("Error: " + err.message); }
    finally { setResumeBusy(false); e.target.value = ""; }
  };

  // ---- apply flow ----
  const openApply = (job) => {
    setApplyForm({
      name: user?.name || profile?.name || "",
      phone: profile?.phone || "",
      email: user?.email || "",
      cgpa: profile?.cgpa ?? "",
      course: profile?.degree || "",
      resumeText: "",
    });
    setApplyFile(null);
    setApplyError("");
    setApplyJob(job);
  };

  const submitApply = async (e) => {
    e.preventDefault();
    setApplyError("");
    if (!applyForm.name.trim() || !applyForm.phone.trim() || !applyForm.email.trim()) {
      setApplyError("Name, phone and email are required.");
      return;
    }
    const hasSavedResume = !!profile?.resumePresent;
    const hasPastedResume = !!applyForm.resumeText.trim();
    if (!hasSavedResume && !hasPastedResume && !applyFile) {
      setApplyError("Please attach your resume to apply for this job.");
      return;
    }
    setApplyBusy(true);
    try {
      // If a file was chosen in the dialog, upload it to the profile first.
      if (applyFile) {
        const fd = new FormData();
        fd.append("file", applyFile);
        const p = await authFetch("/students/me/resume/file", { method: "POST", formData: fd });
        setProfile(p);
      }
      await authFetch(`/students/jobs/${applyJob.jobId}/apply`, {
        method: "POST",
        body: {
          name: applyForm.name.trim(),
          phone: applyForm.phone.trim(),
          email: applyForm.email.trim(),
          cgpa: applyForm.cgpa === "" ? null : parseFloat(applyForm.cgpa),
          course: applyForm.course.trim() || null,
          resumeText: applyForm.resumeText.trim() || null,
        },
      });
      setApplyJob(null);
      setApplyForm(emptyApply);
      setApplyFile(null);
      await refreshJobs();
      const p = await authFetch("/students/me");
      setProfile(p);
      setTab("applications");
    } catch (err) { setApplyError(err.message); }
    finally { setApplyBusy(false); }
  };

  if (loading) return <div className="empty">Loading your dashboard…</div>;

  // Tests stay invisible until the student is shortlisted for at least one job with a test.
  const showTestsTab = tests.length > 0;
  const baseTabs = ["jobs", "applications", "profile", "results"];
  const tabs = showTestsTab
    ? ["jobs", "applications", "profile", "tests", "results"]
    : baseTabs;
  const activeTab = tabs.includes(tab) ? tab : "jobs";
  const tabLabel = (t) =>
    t === "jobs" ? "Browse jobs"
    : t === "applications" ? `My applications (${applications.length})`
    : t === "profile" ? "Profile & resume"
    : t === "tests" ? "Tests" : "My results";

  return (
    <>
      <h1 className="page-title">Student dashboard</h1>
      {error && <div className="api-error">{error}</div>}

      <div className="tabs">
        {tabs.map((t) => (
          <button key={t} className={`tab ${activeTab === t ? "active" : ""}`} onClick={() => setTab(t)}>
            {tabLabel(t)}
          </button>
        ))}
      </div>

      {activeTab === "jobs" && (
        <>
          {!profile?.resumePresent && (
            <div className="card card-anim">
              <strong>Upload your resume</strong> to get AI match scores after you apply — head to the{" "}
              <button className="btn btn-secondary btn-sm" onClick={() => setTab("profile")}>
                Profile &amp; resume
              </button>{" "}tab.
            </div>
          )}
          {jobs.length === 0 && <div className="empty">No job postings yet.</div>}
          {jobs.map((j, idx) => (
            <JobCard key={j.jobId} j={j} idx={idx} applied={j.applied} tests={tests} openApply={openApply} />
          ))}
        </>
      )}

      {activeTab === "applications" && (
        <>
          <div className="grid-3">
            <div className="stat card-anim"><div className="num">{applications.length}</div><div className="lbl">Jobs applied</div></div>
            <div className="stat card-anim" style={{ animationDelay: "60ms" }}>
              <div className="num">{tests.length}</div><div className="lbl">Tests unlocked</div>
            </div>
            <div className="stat card-anim" style={{ animationDelay: "120ms" }}>
              <div className="num">{attempts.filter((a) => a.submitted).length}</div><div className="lbl">Tests taken</div>
            </div>
          </div>
          {applications.length === 0 && (
            <div className="empty">You haven't applied for any job yet — browse jobs and hit Apply.</div>
          )}
          {applications.map((a) => (
            <div className="card card-anim" key={a.jobId}>
              <div className="row-between">
                <h3 style={{ margin: 0 }}>{a.jobTitle}</h3>
                <span className="badge badge-indigo">Applied ✓</span>
              </div>
              <div className="muted">
                Applied {a.appliedAt ? new Date(a.appliedAt).toLocaleString() : ""}
              </div>
            </div>
          ))}
        </>
      )}

      {activeTab === "profile" && (
        <div className="grid-2">
          <div className="card card-anim">
            <h3>Profile</h3>
            <form onSubmit={saveProfile}>
              <div className="field"><label>Phone</label>
                <input className="input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></div>
              <div className="field"><label>College</label>
                <input className="input" value={form.college} onChange={(e) => setForm({ ...form, college: e.target.value })} /></div>
              <div className="field"><label>Course / Degree</label>
                <input className="input" value={form.degree} onChange={(e) => setForm({ ...form, degree: e.target.value })} /></div>
              <div className="grid-2">
                <div className="field"><label>Graduation year</label>
                  <input className="input" type="number" value={form.graduationYear}
                    onChange={(e) => setForm({ ...form, graduationYear: e.target.value })} /></div>
                <div className="field"><label>CGPA</label>
                  <input className="input" type="number" step="0.01" min="0" max="10" value={form.cgpa}
                    onChange={(e) => setForm({ ...form, cgpa: e.target.value })} placeholder="8.4" /></div>
              </div>
              <button className="btn btn-primary">Save profile</button>
            </form>
          </div>
          <div>
            <div className="card card-anim" style={{ animationDelay: "60ms" }}>
              <h3>Resume</h3>
              <div className="field">
                <label>Upload file (.pdf or .txt)</label>
                <input type="file" accept=".pdf,.txt" onChange={uploadResumeFile} disabled={resumeBusy} />
              </div>
              <div className="field">
                <label>Or paste resume text</label>
                <textarea className="textarea" value={resumeText}
                  onChange={(e) => setResumeText(e.target.value)}
                  placeholder="Paste your full resume text here…" />
              </div>
              <button className="btn btn-primary" onClick={saveResumeText} disabled={resumeBusy}>
                {resumeBusy ? "Saving…" : "Save pasted resume"}
              </button>
              {resumeMsg && <p className="muted mt">{resumeMsg}</p>}
            </div>
            <div className="card card-anim" style={{ animationDelay: "120ms" }}>
              <h3>Detected skills ({profile?.extractedSkills?.length || 0})</h3>
              {(profile?.extractedSkills || []).map((s) => <span key={s} className="skill-chip">{s}</span>)}
              {(!profile?.extractedSkills || profile.extractedSkills.length === 0) &&
                <p className="muted">No resume saved yet.</p>}
            </div>
          </div>
        </div>
      )}

      {activeTab === "tests" && (
        <>
          {tests.length === 0 && <div className="empty">No tests unlocked yet — get shortlisted first.</div>}
          {tests.map((t) => {
            const attempted = attempts.some((a) => a.testId === t.id);
            return (
              <div className="card card-anim" key={t.id}>
                <div className="row-between">
                  <div>
                    <h3 style={{ margin: 0 }}>{t.title}</h3>
                    <div className="muted">{t.jobTitle} · {t.durationMinutes} min</div>
                  </div>
                  {attempted
                    ? <span className="badge badge-slate">Attempted ✓</span>
                    : <Link className="btn btn-primary" style={{ textDecoration: "none" }} to={`/student/test/${t.id}`}>
                        Start test
                      </Link>}
                </div>
              </div>
            );
          })}
        </>
      )}

      {activeTab === "results" && (
        <>
          {attempts.length === 0 && <div className="empty">You haven't taken any tests yet.</div>}
          <div className="card table-wrap card-anim">
            <table className="data">
              <thead><tr><th>Test</th><th>Attempted</th><th>Status</th><th>Submitted</th></tr></thead>
              <tbody>
                {attempts.map((a) => (
                  <tr key={a.attemptId}>
                    <td>{a.testTitle}</td>
                    <td>{a.submitted ? `${a.answeredQuestions} / ${a.totalQuestions}` : "in progress"}</td>
                    <td>{a.submitted
                      ? <span className="badge badge-slate">Submitted ✓</span>
                      : <span className="badge badge-slate">open</span>}</td>
                    <td className="muted">{a.submittedAt ? new Date(a.submittedAt).toLocaleString() : "—"}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}

      {applyJob && (
        <div className="modal-overlay" onClick={() => setApplyJob(null)}>
          <div className="modal card-anim" onClick={(e) => e.stopPropagation()}>
            <div className="row-between">
              <h3 style={{ margin: 0 }}>Apply — {applyJob.title}</h3>
              <button className="btn btn-secondary btn-sm" onClick={() => setApplyJob(null)}>✕</button>
            </div>
            <p className="muted">Confirm your details and attach your resume. Your application goes to the company only when you submit.</p>
            {applyError && <div className="api-error">{applyError}</div>}
            <form onSubmit={submitApply}>
              <div className="grid-2">
                <div className="field"><label>Full name</label>
                  <input className="input" value={applyForm.name}
                    onChange={(e) => setApplyForm({ ...applyForm, name: e.target.value })} required /></div>
                <div className="field"><label>Phone number</label>
                  <input className="input" value={applyForm.phone}
                    onChange={(e) => setApplyForm({ ...applyForm, phone: e.target.value })} required /></div>
              </div>
              <div className="field"><label>Email</label>
                <input className="input" type="email" value={applyForm.email}
                  onChange={(e) => setApplyForm({ ...applyForm, email: e.target.value })} required /></div>
              <div className="grid-2">
                <div className="field"><label>CGPA</label>
                  <input className="input" type="number" step="0.01" min="0" max="10" value={applyForm.cgpa}
                    onChange={(e) => setApplyForm({ ...applyForm, cgpa: e.target.value })} placeholder="8.4" /></div>
                <div className="field"><label>Course</label>
                  <input className="input" value={applyForm.course}
                    onChange={(e) => setApplyForm({ ...applyForm, course: e.target.value })}
                    placeholder="B.Tech Data Science" /></div>
              </div>
              <div className="field"><label>Resume (required)</label>
                {profile?.resumePresent && !applyFile && !applyForm.resumeText.trim() && (
                  <p className="muted" style={{ margin: "0 0 0.5rem" }}>✓ Your saved resume will be attached.</p>
                )}
                <input type="file" accept=".pdf,.txt"
                  onChange={(e) => setApplyFile(e.target.files?.[0] || null)} />
                <textarea className="textarea mt" style={{ minHeight: 90 }} value={applyForm.resumeText}
                  onChange={(e) => setApplyForm({ ...applyForm, resumeText: e.target.value })}
                  placeholder="Or paste resume text here (replaces the saved one)…" />
              </div>
              <div className="btn-row">
                <button className="btn btn-primary" disabled={applyBusy}>
                  {applyBusy ? "Applying…" : "Submit application"}
                </button>
                <button type="button" className="btn btn-secondary" onClick={() => setApplyJob(null)}>Cancel</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </>
  );
}
