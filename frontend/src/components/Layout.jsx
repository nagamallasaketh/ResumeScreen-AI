import { NavLink, Navigate, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../AuthContext";
import NotificationsBell from "./NotificationsBell";

export function ProtectedRoute({ roles, children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(user.role)) return <Navigate to="/" replace />;
  return children;
}

export function RoleHome() {
  const { user } = useAuth();
  if (!user) return <Navigate to="/register" replace />;
  if (user.role === "ADMIN") return <Navigate to="/admin" replace />;
  if (user.role === "RECRUITER") return <Navigate to="/recruiter" replace />;
  return <Navigate to="/student" replace />;
}

export function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const home = user?.role === "ADMIN" ? "/admin" : user?.role === "RECRUITER" ? "/recruiter" : "/student";

  return (
    <>
      <header className="navbar">
        <div className="brand">
          <NavLink to={home} style={{ color: "#fff", textDecoration: "none" }}>
            ResumeScreen AI
          </NavLink>
          <span>AI Resume Screening Platform</span>
        </div>
        <nav>
          {user ? (
            <>
              {user.role === "STUDENT" && <NotificationsBell />}
              <span className="nav-user">
                {user.name} · <span className="badge badge-indigo">{user.role}</span>
              </span>
              <button
                className="btn btn-secondary btn-sm"
                onClick={() => {
                  logout();
                  navigate("/login");
                }}
              >
                Logout
              </button>
            </>
          ) : (
            <>
              <NavLink className="navlink" to="/login">Login</NavLink>
              <NavLink className="navlink" to="/register">Register</NavLink>
            </>
          )}
        </nav>
      </header>
      <main className="container">
        <Outlet />
      </main>
    </>
  );
}
