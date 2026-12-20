import { useState } from "react";
import { LoginPage } from "./pages/LoginPage";
import { RegisterPage } from "./pages/RegisterPage";
import { type AuthResponse } from "./types/auth";
import { DashboardPage } from "./pages/DashboardPage";

export function App() {
  const [auth, setAuth] = useState<AuthResponse | null>(() => {
    const saved = localStorage.getItem("auth");
    if (!saved) return null;
    try {
      return JSON.parse(saved);
    } catch {
      localStorage.removeItem("auth");
      return null;
    }
  });
  const [isRegister, setIsRegister] = useState(false);

  const handleAuthSuccess = (data: AuthResponse) => {
    localStorage.setItem("auth", JSON.stringify(data));
    localStorage.setItem("token", data.token);
    setAuth(data);
  };

  const handleLogout = () => {
    localStorage.removeItem("token");
    localStorage.removeItem("auth");
    setAuth(null);
  };

  if (auth) {
    return <DashboardPage auth={auth} onLogout={handleLogout} />;
  }
  return (
    <div>
      {isRegister ? (
        <RegisterPage
          onAuthSuccess={handleAuthSuccess}
          onSwitchToLogin={() => setIsRegister(false)}
        />
      ) : (
        <LoginPage
          onAuthSuccess={handleAuthSuccess}
          onSwitchToRegister={() => setIsRegister(true)}
        />
      )}

      <div
        style={{
          textAlign: "center",
          marginTop: "16px",
          fontFamily: "sans-serif",
        }}
      >
        <button onClick={() => setIsRegister(!isRegister)}>
          {isRegister
            ? "Already have an account? Login"
            : "Don't have an account? Register"}
        </button>
      </div>
    </div>
  );
}

export default App;
