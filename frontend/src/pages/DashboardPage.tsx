import { type AuthResponse } from "../types/auth";
import { type WalletResponse } from "../types/wallets";
import { useState, useEffect } from "react";
import { apiFetch } from "../api/apiClient";

import { CreateWalletForm } from "../components/CreateWalletForm";
import { WalletCard, type WalletAction } from "../components/WalletCard";
import { TotalBalanceCard } from "../components/TotalBalanceCard";

interface DashboardPageProps {
  auth: AuthResponse;
  onLogout: () => void;
}

export function DashboardPage({ auth, onLogout }: DashboardPageProps) {
  const [error, setError] = useState<string | null>(null);
  const [wallets, setWallets] = useState<WalletResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [isCreating, setIsCreating] = useState(false);
  const [activePanel, setActivePanel] = useState<{
    walletId: number;
    action: WalletAction;
  } | null>(null);

  useEffect(() => {
    const fetchWallets = async () => {
      try {
        setError(null);
        setWallets(await apiFetch<WalletResponse[]>("/api/wallets/me"));
      } catch (err) {
        setError(err instanceof Error ? err.message : "UNKNOWN");
      } finally {
        setLoading(false);
      }
    };
    fetchWallets();
  }, []);

  const handleBalanceChange = (walletId: number, delta: number) => {
    setWallets((prev) =>
      prev.map((wallet) =>
        wallet.id === walletId
          ? { ...wallet, balance: wallet.balance + delta }
          : wallet,
      ),
    );
  };

  return (
    <div className="min-h-screen w-full bg-gradient-to-br from-[#fceeed] via-[#fef8e8] to-[#e2f8ec]">
      <header className="bg-[#1c212c] text-white shadow-[0_4px_12px_rgba(0,0,0,0.1)]">
        <div className="mx-auto flex max-w-4xl items-center justify-between px-6 py-4">
          <div>
            <p className="text-[11px] font-medium uppercase tracking-wider text-[#8a93a6]">
              P2P Wallet
            </p>
            <h2 className="text-xl font-bold text-white">
              Hello, {auth.fullName}
            </h2>
          </div>
          <button
            onClick={onLogout}
            className="cursor-pointer rounded-full border border-[#3b4459] bg-transparent px-4 py-2 text-xs font-medium text-white transition hover:bg-[#282f3f]"
          >
            Logout
          </button>
        </div>
      </header>
      <main className="mx-auto max-w-4xl px-6 py-8">
        {!loading && !error && <TotalBalanceCard wallets={wallets}/>}
        <div className="mb-6 flex items-center justify-between">
          <h3 className="text-lg font-bold text-[#1c212c]">Your Wallets</h3>
          {!isCreating && !loading && !error && (
            <button
              onClick={() => {
                setIsCreating(true);
                setActivePanel(null);
              }}
              className="cursor-pointer rounded-full bg-[#ff7c5c] px-5 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:opacity-90"
            >
              + New Wallet
            </button>
          )}
        </div>
        {loading && (
          <div className="rounded-2xl bg-[#1c212c] p-8 text-center text-sm text-[#8a93a6] shadow-[0_12px_30px_rgba(0,0,0,0.12)]">
            Loading wallets...
          </div>
        )}
        {error && (
          <p className="rounded-xl bg-[#ff6b6b]/15 p-4 text-sm font-medium text-[#d63636]">
            {error}
          </p>
        )}
        {!loading && !error && (
          <div className="flex flex-col gap-5">
            {isCreating && (
              <CreateWalletForm
                userId={auth.userId}
                onCreated={(newWallet) => {
                  setWallets((prev) => [...prev, newWallet]);
                  setIsCreating(false);
                }}
                onCancel={() => setIsCreating(false)}
              />
            )}
            {wallets.length === 0 ? (
              <div className="rounded-2xl border border-dashed border-[#1c212c]/25 bg-white/60 p-10 text-center text-sm text-[#5b6478]">
                You have no wallets yet! Click &quot;+ New Wallet&quot; to
                create one.
              </div>
            ) : (
              <div className="grid grid-cols-2 gap-4">
                {wallets.map((wallet) => (
                  <WalletCard
                    key={wallet.id}
                    wallet={wallet}
                    activeAction={
                      activePanel?.walletId === wallet.id
                        ? activePanel.action
                        : null
                    }
                    onActionChange={(action) => {
                      setIsCreating(false);
                      setActivePanel(
                        action ? { walletId: wallet.id, action } : null,
                      );
                    }}
                    handleBalanceChange={handleBalanceChange}
                  />
                ))}
              </div>
            )}
          </div>
        )}
      </main>
    </div>
  );
}
