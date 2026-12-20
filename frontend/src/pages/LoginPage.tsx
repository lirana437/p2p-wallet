import { useState, type SubmitEvent } from "react";
import { type AuthPageProps } from "../types/auth";

interface LoginPageProps extends AuthPageProps {
  onSwitchToRegister: () => void;
}
export function LoginPage({
  onAuthSuccess,
  onSwitchToRegister,
}: LoginPageProps) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const handleSubmit = async (e: SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const response = await fetch("/api/auth/login", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ email, password }),
      });
      if (!response.ok) {
        throw new Error(`Login error ${response.status}`);
      }
      const data = await response.json();
      onAuthSuccess(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : "UNKNOWN");
    } finally {
      setLoading(false);
    }
  };
  return (
    <div className="flex min-h-screen w-full items-center justify-center bg-gradient-to-br from-[#fceeed] via-[#fef8e8] to-[#e2f8ec] p-5">
      <div className="w-full max-w-[380px] rounded-2xl bg-[#1c212c] px-8 py-9 text-left text-white shadow-[0_20px_40px_rgba(0,0,0,0.15)]">
        <h2 className="mb-1.5 text-2xl font-bold text-white">
          Login to your account
        </h2>
        <p className="mb-6 text-[13px] text-[#8a93a6]">
          Welcome back to P2P Wallet
        </p>
        {error && (
          <p className="mb-4 rounded-lg bg-[#ff6b6b]/10 p-2.5 text-[13px] text-[#ff6b6b]">
            {error}
          </p>
        )}

        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          <div className="flex flex-col gap-1.5">
            <label htmlFor="email" className="text-xs text-[#8a93a6]">
              Email
            </label>
            <input
              type="email"
              placeholder="name@example.com"
              id="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              className="rounded-lg border border-[#282f3f] bg-[#12151d] px-3.5 py-3 text-sm text-white outline-none transition focus:border-[#ff7c5c] focus:ring-2 focus:ring-[#ff7c5c]/20"
            />
          </div>
          <div className="flex flex-col gap-1.5">
            <label htmlFor="password" className="text-xs text-[#8a93a6]">
              Password
            </label>
            <input
              type="password"
              id="password"
              placeholder="••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              className="rounded-lg border border-[#282f3f] bg-[#12151d] px-3.5 py-3 text-sm text-white outline-none transition focus:border-[#ff7c5c] focus:ring-2 focus:ring-[#ff7c5c]/20"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="mt-2.5 cursor-pointer rounded-3xl bg-[#ff7c5c] py-3 text-sm font-semibold text-white transition hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {loading ? "Logging in..." : "Login"}
          </button>
        </form>
        <div className="mt-5 text-center text-[13px] text-[#8a93a6]">
          Don't have an account?{" "}
          <button
            type="button"
            onClick={onSwitchToRegister}
            className="cursor-pointer font-semibold text-[#ff7c5c] transition hover:underline"
          >
            Register
          </button>
        </div>
      </div>
    </div>
  );
}
