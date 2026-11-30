import { createContext, useContext, useState, useEffect } from "react";
import { api } from "./api";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem("ars_user")) || null;
    } catch {
      return null;
    }
  });

  useEffect(() => {
    if (user) localStorage.setItem("ars_user", JSON.stringify(user));
    else localStorage.removeItem("ars_user");
  }, [user]);

  const login = async (email, password) => {
    const data = await api("/auth/login", { method: "POST", body: { email, password } });
    setUser(data);
    return data;
  };

  const register = async (name, email, password, role = "STUDENT") => {
    // Registration does NOT log the user in — they verify by signing in.
    const data = await api("/auth/register", { method: "POST", body: { name, email, password, role } });
    return data;
  };

  const logout = () => setUser(null);

  const authFetch = (path, opts = {}) => api(path, { ...opts, token: user?.token });

  return (
    <AuthContext.Provider value={{ user, login, register, logout, authFetch }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
