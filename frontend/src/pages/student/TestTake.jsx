import { useEffect, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { useAuth } from "../../AuthContext";

function fmt(sec) {
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  return `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
}

export default function TestTake() {
  const { id } = useParams();
  const { authFetch } = useAuth();
  const navigate = useNavigate();
  const [session, setSession] = useState(null);
  const [answers, setAnswers] = useState({});
  const [secondsLeft, setSecondsLeft] = useState(null);
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [result, setResult] = useState(null);
  const submittedRef = useRef(false);

  useEffect(() => {
    (async () => {
      try {
        const s = await authFetch(`/students/tests/${id}/start`, { method: "POST" });
        setSession(s);
        const ends = new Date(s.endsAt).getTime();
        setSecondsLeft(Math.max(0, Math.round((ends - Date.now()) / 1000)));
      } catch (e) {
        setError(e.message);
      }
    })();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id]);

  const doSubmit = async (auto = false) => {
    if (submittedRef.current || !session) return;
    submittedRef.current = true;
    setSubmitting(true);
    try {
      const r = await authFetch(`/students/attempts/${session.attemptId}/submit`, {
        method: "POST",
        body: { answers },
      });
      setResult(r);
    } catch (e) {
      setError((auto ? "Auto-submit failed: " : "") + e.message);
      submittedRef.current = false;
    } finally {
      setSubmitting(false);
    }
  };

  useEffect(() => {
    if (secondsLeft === null || result) return;
    if (secondsLeft <= 0) {
      doSubmit(true);
      return;
    }
    const t = setTimeout(() => setSecondsLeft((s) => s - 1), 1000);
    return () => clearTimeout(t);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [secondsLeft, result]);

  if (error && !session) return <div className="api-error">{error}</div>;
  if (!session) return <div className="empty">Starting your test…</div>;

  if (result) {
    return (
      <div className="card result-hero">
        <h2>Test submitted ✓</h2>
        <div className="result-score">{result.answeredQuestions} / {result.totalQuestions}</div>
        <p className="muted">questions attempted</p>
        <p className="muted">Your result will be shared by the recruiter after review.</p>
        <button className="btn btn-primary" onClick={() => navigate("/student")}>
          Back to dashboard
        </button>
      </div>
    );
  }

  return (
    <>
      <div className="row-between">
        <h1 className="page-title">{session.title}</h1>
        <div className={`timer ${secondsLeft < 60 ? "danger" : ""}`}>
          ⏱ {fmt(secondsLeft ?? 0)} left
        </div>
      </div>
      {error && <div className="api-error">{error}</div>}
      {session.questions.map((q, i) => (
        <div className="question" key={q.id}>
          <div className="q-text">Q{i + 1}. {q.text} <span className="muted">({q.marks} mark{q.marks !== 1 ? "s" : ""})</span></div>
          {["A", "B", "C", "D"].map((opt) => (
            <label className="option" key={opt}>
              <input
                type="radio"
                name={`q-${q.id}`}
                checked={answers[q.id] === opt}
                onChange={() => setAnswers({ ...answers, [q.id]: opt })}
              />
              <span><strong>{opt}.</strong> {q[`option${opt}`]}</span>
            </label>
          ))}
        </div>
      ))}
      <button className="btn btn-primary" disabled={submitting} onClick={() => doSubmit(false)}>
        {submitting ? "Submitting…" : "Submit test"}
      </button>
      <p className="muted mt">
        Answered {Object.keys(answers).length} of {session.questions.length} questions.
      </p>
    </>
  );
}
