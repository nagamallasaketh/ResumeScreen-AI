import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../AuthContext";

export default function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [errors, setErrors] = useState({});
  const [role, setRole] = useState("STUDENT");
  const [apiError, setApiError] = useState("");
  const [busy, setBusy] = useState(false);

  const validate = () => {
    const e = {};
    if (!name.trim()) e.name = "Name is required.";
    if (!/^\S+@\S+\.\S+$/.test(email.trim())) e.email = "Enter a valid email address.";
    if (password.length < 6) e.password = "Password must be at least 6 characters.";
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const submit = async (ev) => {
    ev.preventDefault();
    setApiError("");
    if (!validate()) return;
    setBusy(true);
    try {
      await register(name.trim(), email.trim(), password, role);
      navigate("/login", { state: { registered: true } });
    } catch (err) {
      setApiError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-wrap">
      <div className="auth-card">
        <h1>Create account</h1>
        <p className="sub">Create student or recruiter account</p>
        {apiError && <div className="api-error">{apiError}</div>}
        <form onSubmit={submit} noValidate>
          <div className="field">
            <label>I am a…</label>
            <div className="role-pick">
              {[
                ["STUDENT", "🎓 Student", "Upload resume, get matched, take tests"],
                ["RECRUITER", "💼 Recruiter", "Post jobs, shortlist, notify candidates"],
              ].map(([v, title, sub]) => (
                <button type="button" key={v}
                  className={`role-card ${role === v ? "active" : ""}`}
                  onClick={() => setRole(v)}>
                  <div className="role-title">{title}</div>
                  <div className="role-sub">{sub}</div>
                </button>
              ))}
            </div>
          </div>
          <div className="field">
            <label>Full name</label>
            <input className="input" value={name} onChange={(e) => setName(e.target.value)}
              placeholder="Aarav Sharma" />
            {errors.name && <div className="form-error">{errors.name}</div>}
          </div>
          <div className="field">
            <label>Email</label>
            <input className="input" type="email" value={email} onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com" />
            {errors.email && <div className="form-error">{errors.email}</div>}
          </div>
          <div className="field">
            <label>Password</label>
            <input className="input" type="password" value={password}
              onChange={(e) => setPassword(e.target.value)} placeholder="Min. 6 characters" />
            {errors.password && <div className="form-error">{errors.password}</div>}
          </div>
          <button className="btn btn-primary" style={{ width: "100%" }} disabled={busy}>
            {busy ? "Creating account…" : role === "RECRUITER" ? "Create recruiter account" : "Create student account"}
          </button>
        </form>
        <p className="auth-switch">
          Already registered? <Link to="/login">Login</Link>
        </p>
      </div>
    </div>
  );
}
