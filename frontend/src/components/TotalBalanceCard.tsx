import { useEffect, useState } from "react";
import { type Currency, type WalletResponse } from "../types/wallets";
import { apiFetch } from "../api/apiClient";

interface TotalBalanceCardProps {
  wallets: WalletResponse[];
}

export function TotalBalanceCard({ wallets }: TotalBalanceCardProps) {
  const [currency, setCurrency] = useState<Currency>("ILS");
  const [sumBalance, setSumBalance] = useState<number>(0);
  const [loading, setLoading] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const handleBalance = async () => {
      if (wallets.length === 0) {
        setSumBalance(0);
        return;
      }
      setLoading(true);
      setError(null);
      try {
        const convertedAmounts = await Promise.all(
          wallets.map(async (wallet) => {
            if (wallet.currency === currency) {
              return wallet.balance;
            }
            const rate = await apiFetch<number>(
              `/api/transfers/fx-rate?from=${wallet.currency}&to=${currency}`,
            );
            return wallet.balance * rate;
          }),
        );
        const total = convertedAmounts.reduce((acc, amount) => acc + amount, 0);
        setSumBalance(total);
      } catch (err) {
        setError(
          err instanceof Error
            ? err.message
            : "Failed to calculate total balance",
        );
      } finally {
        setLoading(false);
      }
    };

    handleBalance();
  }, [wallets, currency]);
  return (
    <div className="mb-6 flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-[#282f3f] bg-[#1c212c] p-6 text-white shadow-[0_12px_30px_rgba(0,0,0,0.12)]">
      <div>
        <p className="text-xs font-medium uppercase tracking-wide text-[#8a93a6]">
          Total Balance
        </p>
        <p className="mt-1 text-3xl font-bold tracking-tight text-white">
          {loading ? (
            <span className="text-xl text-[#8a93a6]">Calculating...</span>
          ) : (
            <>
              {sumBalance.toLocaleString(undefined, {
                minimumFractionDigits: 2,
                maximumFractionDigits: 2,
              })}{" "}
              <span className="text-lg font-medium text-[#ff7c5c]">
                {currency}
              </span>
            </>
          )}
        </p>
        {error && <p className="mt-1 text-xs text-[#ff6b6b]">{error}</p>}
      </div>
      <select
        id="currency-balance-currency"
        value={currency}
        onChange={(e) => setCurrency(e.target.value as Currency)}
        className="cursor-pointer rounded-lg border border-[#282f3f] bg-[#12151d] px-3.5 py-2.5 text-sm text-white outline-none transition focus:border-[#ff7c5c] focus:ring-2 focus:ring-[#ff7c5c]/20"
      >
        <option value="ILS">ILS</option>
        <option value="USD">USD</option>
        <option value="EUR">EUR</option>
      </select>
    </div>
  );
}
