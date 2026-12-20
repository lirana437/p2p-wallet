import { useState, type SubmitEvent } from "react";
import { type Currency, type WalletResponse } from "../types/wallets";
import { apiFetch } from "../api/apiClient";

interface CreateWalletFormProps {
  userId: number;
  onCreated: (newWallet: WalletResponse) => void;
  onCancel: () => void;
}
export function CreateWalletForm({
  userId,
  onCreated,
  onCancel,
}: CreateWalletFormProps) {
  const [selectedCurrency, setSelectedCurrency] = useState<Currency>("ILS");
  const [creatingLoading, setCreatingLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleCreateWallet = async (e: SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    setError(null);
    setCreatingLoading(true);
    try {
      const newWallet = await apiFetch<WalletResponse>("/api/wallets", {
        method: "POST",
        body: JSON.stringify({ userId: userId, currency: selectedCurrency }),
      });
      onCreated(newWallet);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to create wallet");
    } finally {
      setCreatingLoading(false);
    }
  };

  return (
    <div className="rounded-2xl border border-[#282f3f] bg-[#1c212c] p-5 text-white shadow-[0_12px_30px_rgba(0,0,0,0.12)]">
      <h4 className="mb-3 text-sm font-semibold text-white">
        Create a new wallet
      </h4>
      <form
        onSubmit={handleCreateWallet}
        className="flex flex-row gap-3 items-end"
      >
        <div className="flex flex-1 flex-col gap-1.5">
          <label htmlFor="currency" className="text-xs text-[#8a93a6]">
            Currency
          </label>
          <div className="relative">
            <select
              id="currency"
              value={selectedCurrency}
              onChange={(e) => setSelectedCurrency(e.target.value as Currency)}
              className="w-full cursor-pointer appearance-none rounded-lg border border-[#282f3f] bg-[#12151d] py-2.5 pl-3.5 pr-10 text-sm text-white outline-none transition focus:border-[#ff7c5c] focus:ring-2 focus:ring-[#ff7c5c]/20"
            >
              <option value="ILS">ILS</option>
              <option value="USD">USD</option>
              <option value="EUR">EUR</option>
            </select>
            <svg
              className="pointer-events-none absolute right-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#8a93a6]"
              fill="none"
              viewBox="0 0 24 24"
              stroke="currentColor"
              strokeWidth={2}
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                d="M19 9l-7 7-7-7"
              />
            </svg>
          </div>
        </div>
        <div className="flex gap-2">
          <button
            type="submit"
            disabled={creatingLoading}
            className="cursor-pointer rounded-full bg-[#ff7c5c] px-5 py-2.5 text-sm font-semibold text-white transition hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {creatingLoading ? "Creating..." : "Create Wallet"}
          </button>
          <button
            type="button"
            onClick={onCancel}
            className="cursor-pointer rounded-full border border-[#3b4459] px-4 py-2.5 text-sm font-medium text-[#8a93a6] transition hover:bg-[#282f3f] hover:text-white"
          >
            Cancel
          </button>
        </div>
      </form>
      {error && (
        <p className="mt-3 rounded-lg bg-[#ff6b6b]/10 px-3 py-2 text-xs text-[#ff6b6b]">
          {error}
        </p>
      )}
    </div>
  );
}
