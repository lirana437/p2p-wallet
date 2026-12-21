import { useEffect, useState } from "react";
import { apiFetch } from "../api/apiClient";
import { type LedgerEntryResponse } from "../types/wallets";

interface TransactionHistoryProps {
  walletId: number;
  onClose: () => void;
}

export function TransactionHistory({
  walletId,
  onClose,
}: TransactionHistoryProps) {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [transactions, setTransactions] = useState<LedgerEntryResponse[]>([]);

  useEffect(() => {
    const handleTransactions = async () => {
      setLoading(true);
      try {
        setError(null);
        setTransactions(
          await apiFetch<LedgerEntryResponse[]>(
            `/api/transfers/wallet/${walletId}/ledger`,
          ),
        );
      } catch (err) {
        setError(err instanceof Error ? err.message : "Failed to fetch ledger");
      } finally {
        setLoading(false);
      }
    };
    handleTransactions();
  }, [walletId]);

  return (
    <div className="flex flex-col gap-3">
      <div className="flex items-center justify-between">
        <h3 className="text-sm font-semibold text-white">
          Transaction History{" "}
          <span className="font-normal text-[#8a93a6]">(#{walletId})</span>
        </h3>
        <button
          type="button"
          onClick={onClose}
          className="cursor-pointer rounded-full border border-[#3b4459] px-3 py-1 text-xs font-medium text-[#8a93a6] transition hover:bg-[#282f3f] hover:text-white"
        >
          Close
        </button>
      </div>
      {loading && (
        <div className="rounded-xl border border-[#282f3f] bg-[#12151d] p-4 text-center text-xs text-[#8a93a6]">
          Loading history...
        </div>
      )}
      {error && (
        <p className="rounded-lg bg-[#ff6b6b]/10 px-3 py-2 text-xs text-[#ff6b6b]">
          {error}
        </p>
      )}
      {!loading && !error && transactions.length === 0 && (
        <div className="rounded-xl border border-dashed border-[#282f3f] bg-[#12151d] p-4 text-center text-xs text-[#8a93a6]">
          No transactions yet.
        </div>
      )}
      {!loading && !error && transactions.length > 0 && (
        <div className="flex max-h-72 flex-col gap-2 overflow-y-auto pr-1">
          {transactions.map((tran) => {
            const isCredit = tran.entryType.toUpperCase().includes("CREDIT");
            return (
              <div
                key={tran.id}
                className="rounded-xl border border-[#282f3f] bg-[#12151d] p-3 text-xs transition hover:border-[#3b4459]"
              >
                <div className="mb-1.5 flex items-center justify-between">
                  <span
                    className={`rounded-full px-2.5 py-0.5 text-[10px] font-semibold uppercase tracking-wide ${
                      isCredit
                        ? "bg-[#e2f8ec]/15 text-[#4ade80]"
                        : "bg-[#ff7c5c]/15 text-[#ff7c5c]"
                    }`}
                  >
                    {tran.entryType}
                  </span>
                  <span className="text-sm font-bold text-white">
                    {tran.amount.toLocaleString()}
                  </span>
                </div>

                <div className="flex items-start justify-between text-[11px] text-[#8a93a6]">
                  <span>
                    Entry #{tran.id} • Transfer #{tran.transferId}
                  </span>
                  <span className="shrink-0 whitespace-nowrap">{new Date(tran.createdAt).toLocaleString()}</span>
                </div>
                { tran.exchangeRate !=null && tran.exchangeRate !== 1 && <div className="flex items-start text-[11px] text-[#8a93a6]">Exchange Rate 1 to {tran.exchangeRate}</div>}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
