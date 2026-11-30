import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../AuthContext";

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const justRegistered = location.state?.registered;

  const submit = async (e) => {
    e.preventDefault();
    setError("");
    if (!email || !password) {
      setError("Email and password are required.");
      return;
    }
    setBusy(true);
    try {
      const u = await login(email.trim(), password);
      navigate(u.role === "ADMIN" ? "/admin" : u.role === "RECRUITER" ? "/recruiter" : "/student");
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-wrap">
      <div className="auth-card">
        <h1>Welcome back</h1>
        <p className="sub">Sign in to the AI Resume Screening Platform</p>
        {justRegistered && (
          <div className="api-success">Account created — please sign in to verify.</div>
        )}
        {error && <div className="api-error">{error}</div>}
        <form onSubmit={submit}>
          <div className="field">
            <label>Email</label>
            <input className="input" type="email" value={email}
              onChange={(e) => setEmail(e.target.value)} placeholder="you@example.com" />
          </div>
          <div className="field">
            <label>Password</label>
            <input className="input" type="password" value={password}
              onChange={(e) => setPassword(e.target.value)} placeholder="••••••••" />
          </div>
          <button className="btn btn-primary" style={{ width: "100%" }} disabled={busy}>
            {busy ? "Signing in…" : "Sign in"}
          </button>
        </form>
        <p className="auth-switch">
          New here? <Link to="/register">Create a student or recruiter account</Link>
        </p>
        <p className="muted" style={{ fontSize: "0.8rem", marginTop: "1rem" }}>
          Demo logins — admin: admin@demo.com / admin123 · recruiter: recruiter1@demo.com / rec123 ·
          student: student1@demo.com / stu123
        </p>
      </div>
    </div>
  );
}
