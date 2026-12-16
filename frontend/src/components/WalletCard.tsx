import { useState, type SubmitEvent } from 'react'
import { apiFetch } from '../api/apiClient'
import { type TransferResponse, type WalletResponse } from '../types/wallets'
import { TransactionHistory } from './TransactionHistory'


export type WalletAction = 'deposit' | 'transfer' | 'history' | null

interface WalletCardProps {
  wallet: WalletResponse
  activeAction: WalletAction
  onActionChange: (action: WalletAction) => void
  onBalanceChange: (walletId: number, newBalance: number) => void
}

export function WalletCard({wallet, activeAction, onActionChange, onBalanceChange,}: WalletCardProps) {
    const [deposit,setDeposite] = useState(0)
    const [loadingDeposit,setLoadingDeposite] = useState(false)
    const [depositError,setDepositError] = useState<string | null> (null)

    const [transfer,setTransfer] = useState(0)
    const [transferTarget,setTransferTarget] = useState<number | null> (null)
    const [transferError,setTransferError] = useState<string|null>(null)
    const [transferLoading,setTransferLoading] = useState(false)

    const [idempotencyKey, setIdempotencyKey] = useState<string | null>(null)
    const handleDeposit = async (e:SubmitEvent<HTMLFormElement>)=>{
        e.preventDefault()
        setDepositError(null)
        setLoadingDeposite(true)
        try{
            const response = await apiFetch<TransferResponse>("/api/transfers/deposit",{method:'POST',
                headers: {
                    'Idempotency-Key': idempotencyKey ?? crypto.randomUUID(),
                },
                body:JSON.stringify({targetWalletId:wallet.id,amount:deposit,currency:wallet.currency})})
            onBalanceChange(wallet.id, wallet.balance + response.amount)
            setIdempotencyKey(null)
            setDeposite(0)
            onActionChange(null)
        }
        catch(err){
                setDepositError(err instanceof Error ? err.message : 'Failed to deposit')
        }
        finally{
            setLoadingDeposite(false)
        }
    }

    const handleTransfer = async(e:SubmitEvent<HTMLFormElement>) => {
        e.preventDefault()
        setTransferLoading(true)
        setTransferError(null)
        try{
            const response = await apiFetch<TransferResponse>("/api/transfers",{method:'POST' , 
                headers: {
                    'Idempotency-Key': idempotencyKey ?? crypto.randomUUID(),
                },
                body:JSON.stringify({sourceWalletId:wallet.id, targetWalletId:transferTarget, amount:transfer, currency:wallet.currency})})
            onBalanceChange(wallet.id, wallet.balance - response.amount)
            setTransfer(0)
            setTransferTarget(null)
            setIdempotencyKey(null)
            onActionChange(null)
        }
        catch (err){
            setTransferError(err instanceof Error ? err.message : 'Transfer has failed')
        }
        finally{
            setTransferLoading(false)
        }
    }
    return(
        <div style={{ border: '1px solid #ddd', padding: '12px', marginBottom: '12px' }}>
            <div>id: {wallet.id} </div>
            <div>balance: {wallet.balance} {wallet.currency}</div>
           {activeAction !== 'deposit' && activeAction !== 'transfer' && (
                <div>
                    <button
                        onClick={() => {
                        setDeposite(0)
                        setDepositError(null)
                        setIdempotencyKey(crypto.randomUUID())
                        onActionChange('deposit')
                        }}
                    >
                        Deposit
                    </button>
                    <button
                        onClick={() => {
                        setTransfer(0)
                        setTransferTarget(null)
                        setTransferError(null)
                        setIdempotencyKey(crypto.randomUUID())
                        onActionChange('transfer')
                        }}
                    >
                        Transfer
                    </button>
                    {activeAction !== 'history' && (
                        <button onClick={() => onActionChange('history')}>History</button>
                    )}
                </div>
            )}
            {activeAction === 'deposit' && (
                <form onSubmit={handleDeposit}>
                    <input
                        type="number"
                        min="0.01"
                        step="0.01"
                        value={deposit || ''}
                        onChange={(e) => setDeposite(Number(e.target.value))}
                        placeholder="Amount"
                        required
                    />
                    <button type="submit" disabled={loadingDeposit}>
                        {loadingDeposit ? 'Depositing...' : 'Confirm'}
                    </button>
                    <button
                        type="button"
                        onClick={() => {
                        setDepositError(null)
                        setDeposite(0)
                        setIdempotencyKey(null)
                        onActionChange(null)
                        }}
                    >
                        Cancel
                    </button>
                </form>
            )}

            {activeAction === 'transfer' && (
                <form onSubmit={handleTransfer}>
                    <input
                        type="number"
                        min="0.01"
                        step="0.01"
                        value={transfer || ''}
                        onChange={(e) => setTransfer(Number(e.target.value))}
                        placeholder="Amount"
                        required
                    />
                    <input
                        type="number"
                        min="1"
                        step="1"
                        value={transferTarget || ''}
                        onChange={(e) => setTransferTarget(Number(e.target.value))}
                        placeholder="Target wallet id"
                        required
                    />
                    <button type="submit" disabled={transferLoading}>
                        {transferLoading ? 'Transfering...' : 'Confirm'}
                    </button>
                    <button
                        type="button"
                        onClick={() => {
                        setTransferError(null)
                        setTransfer(0)
                        setTransferTarget(null)
                        setIdempotencyKey(null)
                        onActionChange(null)
                        }}
                    >
                        Cancel
                    </button>
                </form>
            )}

            {activeAction === 'history' && (
                <TransactionHistory walletId={wallet.id} onClose={() => onActionChange(null)} />
            )}

            {depositError && <p style={{ color: 'red', marginTop: '8px' }}>{depositError}</p>}
            {transferError && <p style={{ color: 'red', marginTop: '8px' }}>{transferError}</p>}
        </div>

    )
}