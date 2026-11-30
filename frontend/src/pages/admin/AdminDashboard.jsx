import { useEffect, useMemo, useState } from "react";
import { useAuth } from "../../AuthContext";
import CountUp from "../../components/CountUp";

function Donut({ value, total, label, size = 150 }) {
  const pct = total === 0 ? 0 : (value / total) * 100;
  const r = 54;
  return (
    <svg width={size} height={size} viewBox="0 0 140 140" className="chart-anim">
      <circle cx="70" cy="70" r={r} fill="none" stroke="var(--slate-200)" strokeWidth="16" />
      <circle cx="70" cy="70" r={r} fill="none" stroke="url(#adminDonut)" strokeWidth="16"
        strokeLinecap="round" strokeDasharray={`${pct} 100`} pathLength="100"
        transform="rotate(-90 70 70)" className="donut-arc" />
      <defs>
        <linearGradient id="adminDonut" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stopColor="#6366f1" />
          <stop offset="100%" stopColor="#d946ef" />
        </linearGradient>
      </defs>
      <text x="70" y="66" textAnchor="middle" className="donut-num">{pct.toFixed(0)}%</text>
      <text x="70" y="86" textAnchor="middle" className="donut-lbl">{label}</text>
    </svg>
  );
}

function Funnel({ steps }) {
  const max = Math.max(1, ...steps.map((s) => s.value));
  return (
    <div className="funnel">
      {steps.map((s, i) => (
        <div className="funnel-row" key={s.label}>
          <div className="funnel-lbl">{s.label}</div>
          <div className="funnel-track">
            <div className="funnel-fill" style={{ width: `${(s.value / max) * 100}%`, animationDelay: `${i * 90}ms` }}>
              <span className="funnel-val">{s.value}</span>
            </div>
          </div>
        </div>
      ))}
    </div>
  );
}

export default function AdminDashboard() {
  const { authFetch } = useAuth();
  const [tab, setTab] = useState("overview");
  const [stats, setStats] = useState(null);
  const [students, setStudents] = useState([]);
  const [recruiters, setRecruiters] = useState([]);
  const [jobs, setJobs] = useState([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    (async () => {
      try {
        const [s, st, r, j] = await Promise.all([
          authFetch("/admin/overview"),
          authFetch("/admin/students"),
          authFetch("/admin/recruiters"),
          authFetch("/admin/jobs"),
        ]);
        setStats(s);
        setStudents(st);
        setRecruiters(r);
        setJobs(j);
      } catch (e) { setError(e.message); }
      finally { setLoading(false); }
    })();
  }, []);

  const funnelSteps = useMemo(() => stats ? [
    { label: "Applications", value: stats.totalApplications },
    { label: "Shortlisted", value: stats.totalShortlisted },
    { label: "Test attempts", value: stats.totalAttempts },
    { label: "Passed", value: stats.totalPassed },
  ] : [], [stats]);

  if (loading) return <div className="empty">Loading admin overview…</div>;

  const tabs = [["overview", "Overview"], ["students", `Students (${students.length})`],
    ["recruiters", `Recruiters (${recruiters.length})`], ["jobs", `Jobs (${jobs.length})`]];

  return (
    <>
      <h1 className="page-title">Admin control center</h1>
      <p className="page-sub">Platform-wide details and analytics.</p>
      {error && <div className="api-error">{error}</div>}

      <div className="tabs">
        {tabs.map(([v, lbl]) => (
          <button key={v} className={`tab ${tab === v ? "active" : ""}`} onClick={() => setTab(v)}>
            {lbl}
          </button>
        ))}
      </div>

      {tab === "overview" && stats && (
        <>
          <div className="grid-3">
            {[
              [stats.totalStudents, "Students"],
              [stats.totalRecruiters, "Recruiters"],
              [stats.totalJobs, "Job postings"],
              [stats.totalApplications, "Applications"],
              [stats.totalShortlisted, "Shortlisted"],
              [stats.totalTests, "Tests"],
              [stats.totalAttempts, "Test attempts"],
              [stats.totalPassed, "Passed"],
              [stats.totalUsers, "Total users"],
            ].map(([v, lbl], i) => (
              <div className="stat card-anim" key={lbl} style={{ animationDelay: `${i * 50}ms` }}>
                <div className="num"><CountUp value={v} /></div>
                <div className="lbl">{lbl}</div>
              </div>
            ))}
          </div>
          <div className="grid-2">
            <div className="card card-anim">
              <h3>Hiring funnel</h3>
              <Funnel steps={funnelSteps} />
            </div>
            <div className="card card-anim" style={{ animationDelay: "80ms" }}>
              <h3>Conversion</h3>
              <div style={{ display: "flex", justifyContent: "center", gap: "2rem", flexWrap: "wrap" }}>
                <Donut value={stats.totalShortlisted} total={Math.max(1, stats.totalApplications)} label="shortlisted" />
                <Donut value={stats.totalPassed} total={Math.max(1, stats.totalAttempts)} label="pass rate" />
              </div>
            </div>
          </div>
          <div className="card card-anim">
            <h3>Applications per job</h3>
            <Funnel steps={jobs.slice(0, 10).map((j) => ({ label: j.title, value: j.applied }))} />
            {jobs.length === 0 && <div className="empty">No jobs yet.</div>}
          </div>
        </>
      )}

      {tab === "students" && (
        <div className="card card-anim">
          <h3>All students</h3>
          <div className="table-wrap">
            <table className="data">
              <thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>College</th><th>Course</th><th>CGPA</th><th>Resume</th><th>Applied</th><th>Shortlisted</th></tr></thead>
              <tbody>
                {students.map((s) => (
                  <tr key={s.id}>
                    <td><strong>{s.name}</strong></td>
                    <td className="muted">{s.email}</td>
                    <td className="muted">{s.phone || "—"}</td>
                    <td className="muted">{s.college || "—"}</td>
                    <td className="muted">{s.course || "—"}{s.graduationYear ? ` · ${s.graduationYear}` : ""}</td>
                    <td>{s.cgpa || "—"}</td>
                    <td>{s.resumePresent ? <span className="badge badge-green">Yes</span> : <span className="badge badge-slate">No</span>}</td>
                    <td><strong>{s.applied}</strong></td>
                    <td>{s.shortlisted > 0 ? <span className="badge badge-green">{s.shortlisted}</span> : <span className="muted">0</span>}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {students.length === 0 && <div className="empty">No students registered yet.</div>}
        </div>
      )}

      {tab === "recruiters" && (
        <div className="card card-anim">
          <h3>All recruiters</h3>
          <div className="table-wrap">
            <table className="data">
              <thead><tr><th>Name</th><th>Email</th><th>Jobs posted</th></tr></thead>
              <tbody>
                {recruiters.map((r) => (
                  <tr key={r.id}>
                    <td><strong>{r.name}</strong></td>
                    <td className="muted">{r.email}</td>
                    <td><strong>{r.jobsPosted}</strong></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {recruiters.length === 0 && <div className="empty">No recruiters registered yet.</div>}
        </div>
      )}

      {tab === "jobs" && (
        <div className="card card-anim">
          <h3>All job postings</h3>
          <div className="table-wrap">
            <table className="data">
              <thead><tr><th>Title</th><th>Recruiter</th><th>Location</th><th>Threshold</th><th>Applied</th><th>Shortlisted</th></tr></thead>
              <tbody>
                {jobs.map((j) => (
                  <tr key={j.id}>
                    <td><strong>{j.title}</strong></td>
                    <td className="muted">{j.recruiter}</td>
                    <td className="muted">{j.location || "—"}</td>
                    <td><span className="badge badge-indigo">{j.threshold}%</span></td>
                    <td><strong>{j.applied}</strong></td>
                    <td>{j.shortlisted > 0 ? <span className="badge badge-green">{j.shortlisted}</span> : <span className="muted">0</span>}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {jobs.length === 0 && <div className="empty">No jobs posted yet.</div>}
        </div>
      )}
    </>
  );
}
