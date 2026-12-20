import { useState, type SubmitEvent } from "react";
import { apiFetch } from "../api/apiClient";
import { type TransferResponse, type WalletResponse } from "../types/wallets";
import { TransactionHistory } from "./TransactionHistory";

export type WalletAction = "deposit" | "transfer" | "history" | null;

interface WalletCardProps {
  wallet: WalletResponse;
  activeAction: WalletAction;
  onActionChange: (action: WalletAction) => void;
  onBalanceChange: (walletId: number, newBalance: number) => void;
}

export function WalletCard({
  wallet,
  activeAction,
  onActionChange,
  onBalanceChange,
}: WalletCardProps) {
  const [deposit, setDeposit] = useState(0);
  const [loadingDeposit, setLoadingDeposit] = useState(false);
  const [depositError, setDepositError] = useState<string | null>(null);

  const [transfer, setTransfer] = useState(0);
  const [transferTarget, setTransferTarget] = useState<number | null>(null);
  const [transferError, setTransferError] = useState<string | null>(null);
  const [transferLoading, setTransferLoading] = useState(false);

  const [idempotencyKey, setIdempotencyKey] = useState<string | null>(null);
  const handleDeposit = async (e: SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    setDepositError(null);
    setLoadingDeposit(true);
    try {
      const response = await apiFetch<TransferResponse>(
        "/api/transfers/deposit",
        {
          method: "POST",
          headers: {
            "Idempotency-Key": idempotencyKey ?? crypto.randomUUID(),
          },
          body: JSON.stringify({
            targetWalletId: wallet.id,
            amount: deposit,
            currency: wallet.currency,
          }),
        },
      );
      onBalanceChange(wallet.id, wallet.balance + response.amount);
      setIdempotencyKey(null);
      setDeposit(0);
      onActionChange(null);
    } catch (err) {
      setDepositError(err instanceof Error ? err.message : "Failed to deposit");
    } finally {
      setLoadingDeposit(false);
    }
  };

  const handleTransfer = async (e: SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    setTransferLoading(true);
    setTransferError(null);
    try {
      const response = await apiFetch<TransferResponse>("/api/transfers", {
        method: "POST",
        headers: {
          "Idempotency-Key": idempotencyKey ?? crypto.randomUUID(),
        },
        body: JSON.stringify({
          sourceWalletId: wallet.id,
          targetWalletId: transferTarget,
          amount: transfer,
          currency: wallet.currency,
        }),
      });
      onBalanceChange(wallet.id, wallet.balance - response.amount);
      setTransfer(0);
      setTransferTarget(null);
      setIdempotencyKey(null);
      onActionChange(null);
    } catch (err) {
      setTransferError(
        err instanceof Error ? err.message : "Transfer has failed",
      );
    } finally {
      setTransferLoading(false);
    }
  };
  return (
    <div className="rounded-2xl border border-[#282f3f] bg-[#1c212c] p-5 text-white shadow-[0_12px_30px_rgba(0,0,0,0.12)] transition hover:border-[#3b4459]">
      <div className="mb-4 flex items-start justify-between">
        <div>
          <p className="text-xs font-medium uppercase tracking-wide text-[#8a93a6]">
            Wallet #{wallet.id}
          </p>
          <p className="mt-1 text-2xl font-bold tracking-tight text-white">
            {wallet.balance.toLocaleString()}{" "}
            <span className="text-base font-medium text-[#8a93a6]">
              {wallet.currency}
            </span>
          </p>
        </div>
        <span className="rounded-full bg-[#ff7c5c]/15 px-3 py-1 text-xs font-semibold text-[#ff7c5c]">
          {wallet.currency}
        </span>
      </div>
      {activeAction !== "deposit" && activeAction !== "transfer" && (
        <div className="flex flex-wrap gap-2">
          <button
            onClick={() => {
              setDeposit(0);
              setDepositError(null);
              setIdempotencyKey(crypto.randomUUID());
              onActionChange("deposit");
            }}
            className="cursor-pointer rounded-full bg-[#ff7c5c] px-4 py-2 text-sm font-semibold text-white transition hover:opacity-90"
          >
            Deposit
          </button>
          <button
            onClick={() => {
              setTransfer(0);
              setTransferTarget(null);
              setTransferError(null);
              setIdempotencyKey(crypto.randomUUID());
              onActionChange("transfer");
            }}
            className="cursor-pointer rounded-full border border-[#3b4459] bg-transparent px-4 py-2 text-sm font-medium text-white transition hover:bg-[#282f3f]"
          >
            Transfer
          </button>
          {activeAction !== "history" && (
            <button
              onClick={() => onActionChange("history")}
              className="cursor-pointer rounded-full border border-[#3b4459] bg-transparent px-4 py-2 text-sm font-medium text-[#8a93a6] transition hover:bg-[#282f3f] hover:text-white"
            >
              History
            </button>
          )}
        </div>
      )}
      {activeAction === "deposit" && (
        <form
          onSubmit={handleDeposit}
          className="mt-3 flex flex-col gap-3 rounded-xl border border-[#282f3f] bg-[#12151d] p-4"
        >
          <input
            type="number"
            min="0.01"
            step="0.01"
            value={deposit || ""}
            onChange={(e) => setDeposit(Number(e.target.value))}
            placeholder="Amount"
            required
            className="w-full rounded-lg border border-[#282f3f] bg-[#1c212c] px-3.5 py-2.5 text-sm text-white outline-none transition focus:border-[#ff7c5c] focus:ring-2 focus:ring-[#ff7c5c]/20"
          />
          <div className="flex gap-2">
            <button
              type="submit"
              disabled={loadingDeposit}
              className="cursor-pointer rounded-full bg-[#ff7c5c] px-4 py-2 text-sm font-semibold text-white transition hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {loadingDeposit ? "Depositing..." : "Confirm"}
            </button>
            <button
              type="button"
              onClick={() => {
                setDepositError(null);
                setDeposit(0);
                setIdempotencyKey(null);
                onActionChange(null);
              }}
              className="cursor-pointer rounded-full border border-[#3b4459] px-4 py-2 text-sm font-medium text-[#8a93a6] transition hover:bg-[#282f3f] hover:text-white"
            >
              Cancel
            </button>
          </div>
        </form>
      )}

      {activeAction === "transfer" && (
        <form
          onSubmit={handleTransfer}
          className="mt-3 flex flex-col gap-3 rounded-xl border border-[#282f3f] bg-[#12151d] p-4"
        >
          <div className="grid grid-cols-2 gap-2">
            <input
              type="number"
              min="0.01"
              step="0.01"
              value={transfer || ""}
              onChange={(e) => setTransfer(Number(e.target.value))}
              placeholder="Amount"
              required
              className="w-full rounded-lg border border-[#282f3f] bg-[#1c212c] px-3.5 py-2.5 text-sm text-white outline-none transition focus:border-[#ff7c5c] focus:ring-2 focus:ring-[#ff7c5c]/20"
            />
            <input
              type="number"
              min="1"
              step="1"
              value={transferTarget || ""}
              onChange={(e) => setTransferTarget(Number(e.target.value))}
              placeholder="Target wallet id"
              required
              className="w-full rounded-lg border border-[#282f3f] bg-[#1c212c] px-3.5 py-2.5 text-sm text-white outline-none transition focus:border-[#ff7c5c] focus:ring-2 focus:ring-[#ff7c5c]/20"
            />
          </div>
          <div className="flex gap-2">
            <button
              type="submit"
              disabled={transferLoading}
              className="cursor-pointer rounded-full bg-[#ff7c5c] px-4 py-2 text-sm font-semibold text-white transition hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {transferLoading ? "Transferring..." : "Confirm"}
            </button>
            <button
              type="button"
              onClick={() => {
                setTransferError(null);
                setTransfer(0);
                setTransferTarget(null);
                setIdempotencyKey(null);
                onActionChange(null);
              }}
              className="cursor-pointer rounded-full border border-[#3b4459] px-4 py-2 text-sm font-medium text-[#8a93a6] transition hover:bg-[#282f3f] hover:text-white"
            >
              Cancel
            </button>
          </div>
        </form>
      )}

      {activeAction === "history" && (
        <div className="mt-4 border-t border-[#282f3f] pt-4">
          <TransactionHistory
            walletId={wallet.id}
            onClose={() => onActionChange(null)}
          />
        </div>
      )}

      {depositError && (
        <p className="mt-3 rounded-lg bg-[#ff6b6b]/10 px-3 py-2 text-xs text-[#ff6b6b]">
          {depositError}
        </p>
      )}
      {transferError && (
        <p className="mt-3 rounded-lg bg-[#ff6b6b]/10 px-3 py-2 text-xs text-[#ff6b6b]">
          {transferError}
        </p>
      )}
    </div>
  );
}
