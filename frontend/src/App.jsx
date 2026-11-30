import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import { AuthProvider } from "./AuthContext";
import { Layout, ProtectedRoute, RoleHome } from "./components/Layout";
import Login from "./pages/Login";
import Register from "./pages/Register";
import StudentDashboard from "./pages/student/StudentDashboard";
import TestTake from "./pages/student/TestTake";
import RecruiterDashboard from "./pages/recruiter/RecruiterDashboard";
import AdminDashboard from "./pages/admin/AdminDashboard";

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route element={<Layout />}>
            <Route path="/" element={<RoleHome />} />
            <Route path="/student" element={
              <ProtectedRoute roles={["STUDENT", "ADMIN"]}><StudentDashboard /></ProtectedRoute>
            } />
            <Route path="/student/test/:id" element={
              <ProtectedRoute roles={["STUDENT", "ADMIN"]}><TestTake /></ProtectedRoute>
            } />
            <Route path="/recruiter" element={
              <ProtectedRoute roles={["RECRUITER", "ADMIN"]}><RecruiterDashboard /></ProtectedRoute>
            } />
            <Route path="/admin" element={
              <ProtectedRoute roles={["ADMIN"]}><AdminDashboard /></ProtectedRoute>
            } />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
