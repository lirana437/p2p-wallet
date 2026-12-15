import { type AuthResponse } from '../types/auth'
import { type TransferResponse, type Currency, type WalletResponse } from '../types/wallets'
import {useState,useEffect, type SubmitEvent } from 'react'
import { apiFetch } from '../api/apiClient'
import { TransactionHistory } from '../components/TransactionHistory'

interface DashboardPageProps {
  auth: AuthResponse
  onLogout: () => void
}

export function DashboardPage({auth,onLogout}:DashboardPageProps){
    const [error,setError] = useState<string|null>(null)
    const [wallets,setWallets] = useState<WalletResponse[]>([])
    const [loading,setLoading] = useState(true)
    const [isCreating,setIsCreating] = useState(false)
    const [selectedCurrency,setSelectedCurrency]=useState<Currency>('ILS')
    const [creatingLoading,setCreatingLoading] = useState(false)
    const [createError,setCreateError] = useState<string | null> (null)
    const [depositError,setDepositError] = useState<string | null> (null)
    const [deposit,setDeposite] = useState(0)
    const [loadingDeposit,setLoadingDeposite] = useState(false)
    const [depositingWalletId, setDepositingWalletId] = useState<number | null>(null)
    const [transfer,setTransfer] = useState(0)
    const [transferTarget,setTransferTarget] = useState<number | null> (null)
    const [transferError,setTransferError] = useState<string|null>(null)
    const [transferLoading,setTransferLoading] = useState(false)
    const [transferWalletId,setTransferWalletId] = useState<number | null> (null)
    const [idempotencyKey, setIdempotencyKey] = useState<string | null>(null)
    const [historyWalletId, setHistoryWalletId] = useState<number | null>(null)

    useEffect(() => {
        const fetchWallets= async() => {
            try{
                setError(null)
                setWallets(await apiFetch<WalletResponse[]>('/api/wallets/me'))
            }
            catch(err){
                 setError(err instanceof Error ? err.message : 'UNKNOWN')
            }
            finally{
                setLoading(false)
            }
        }
        fetchWallets()
    },[])

    const handleCreateWallet = async (e:SubmitEvent<HTMLFormElement>)=>{
        e.preventDefault()
        setCreateError(null)
        setCreatingLoading(true)
        try{
            const newWallet = await apiFetch<WalletResponse>('/api/wallets',{method:'POST',body:JSON.stringify({userId:auth.userId, currency:selectedCurrency})})
            setWallets((prev) => [...prev,newWallet])
            setIsCreating(false)
        }
        catch(err){
            setCreateError(err instanceof Error ? err.message : 'Failed to create wallet')
        }
        finally{
            setCreatingLoading(false)
        }
    }

    const handleDeposit = async (e:SubmitEvent<HTMLFormElement>,currency:Currency,walletId:number)=>{
        e.preventDefault()
        setDepositError(null)
        setLoadingDeposite(true)
        try{
            const response = await apiFetch<TransferResponse>("/api/transfers/deposit",{method:'POST',
                headers: {
                    'Idempotency-Key': idempotencyKey ?? crypto.randomUUID(),
                },
                body:JSON.stringify({targetWalletId:walletId,amount:deposit,currency:currency})})
            setWallets((prev) =>
                prev.map((wallet) =>
                wallet.id === walletId
                ? { ...wallet, balance: wallet.balance + response.amount }
                : wallet
                )
            )
            setDepositingWalletId(null)
            setIdempotencyKey(null)
            setDeposite(0)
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
                body:JSON.stringify({sourceWalletId:transferWalletId, targetWalletId:transferTarget, amount:transfer, currency:selectedCurrency})})
            setWallets((prev) => prev.map((wallet) => response.sourceWalletId === wallet.id ? {...wallet, balance: wallet.balance-response.amount} : wallet))
            setTransferWalletId(null)
            setTransfer(0)
            setTransferTarget(null)
            setIdempotencyKey(null)
        }
        catch (err){
            setTransferError(err instanceof Error ? err.message : 'Transfer has failed')
        }
        finally{
            setTransferLoading(false)
        }
    }

    return(
        <div>
            <button onClick={onLogout}>Logout</button>
            <h2>Hello {auth.fullName}</h2>
            { loading && <div>loading...</div>}
         
            {
                !loading && !error &&
                <div>
                {wallets.length === 0 
                    ?
                    <div>You have no wallets!</div> 
                    :
                    wallets.map((wallet) => 
                    <div key={wallet.id}>
                        <div>id: {wallet.id} </div>
                        <div>balance: {wallet.balance} {wallet.currency}</div>
                        {depositingWalletId !== wallet.id && transferWalletId !== wallet.id &&
                            <button onClick={() => 
                                {
                                    setDeposite(0)
                                    setDepositError(null)
                                    setDepositingWalletId(wallet.id)
                                    setTransferWalletId(null)
                                    setIsCreating(false)
                                    setIdempotencyKey(crypto.randomUUID())
                                    setHistoryWalletId(null)
                                }}>
                                    Deposit
                            </button>
                        }
                        {depositingWalletId !== wallet.id && transferWalletId !== wallet.id && 
                            <button onClick={() => 
                                {
                                    setTransferWalletId(wallet.id) 
                                    setTransfer(0)
                                    setTransferError(null)
                                    setSelectedCurrency(wallet.currency)
                                    setTransferTarget(null)
                                    setDepositingWalletId(null)
                                    setIsCreating(false)
                                    setIdempotencyKey(crypto.randomUUID())
                                    setHistoryWalletId(null)
                                }}>
                                Transfer
                            </button> 
                        }
                        {   historyWalletId !== wallet.id && 
                            <button onClick={() => 
                                {
                                    setHistoryWalletId(wallet.id)
                                    setDepositingWalletId(null)
                                    setTransferWalletId(null)
                                    setIsCreating(false)
                                }}>
                                                        History
                            </button>
                        }
                        {transferWalletId === wallet.id && 
                            <form onSubmit={(e) => handleTransfer(e)}>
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
                                    placeholder="number of wallet"
                                    required
                                />
                                <button type="submit" disabled={transferLoading}>
                                    {transferLoading ? 'Transfering...' : 'Confirm'}
                                </button>
                                 <button
                                    type="button"
                                    onClick={() => {
                                        setTransferWalletId(null)
                                        setTransferError(null)
                                        setTransfer(0)
                                        setTransferTarget(null)
                                    }}
                                >
                                    Cancel
                                </button>
                                
                            </form>}
                        {depositingWalletId === wallet.id && 
                            <form onSubmit={(e) => handleDeposit(e,wallet.currency,wallet.id)}>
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
                                        setDepositingWalletId(null)
                                        setDepositError(null)
                                        setDeposite(0)
                                    }}
                                >
                                    Cancel
                                </button>
                                
                            </form>}
                            {historyWalletId === wallet.id && 
                                <TransactionHistory walletId={historyWalletId} onClose={() => setHistoryWalletId(null)}/>
                            }
                        
                    </div>
                    )
                }
                {!isCreating && <button onClick={() => 
                    {
                        setIsCreating(true)
                        setDepositingWalletId(null)
                        setTransferWalletId(null)
                        setHistoryWalletId(null)
                    }}>
                        + add new wallet
                    </button>}
                {isCreating && 
                    <form onSubmit ={handleCreateWallet}>
                        <select value={selectedCurrency} onChange={(e) => setSelectedCurrency(e.target.value as Currency)}>
                        <option value="ILS">ILS</option>
                        <option value="USD">USD</option>
                        <option value="EUR">EUR</option>
                        </select>
                        <button type="submit" disabled={creatingLoading}>Create Wallet</button>
                        <button type="button" onClick={() => {setIsCreating(false);setCreateError(null)} }>Cancel</button>
                    </form>}
            </div>
            }
            {error && <p style={{ color: 'red', marginTop: '12px' }}>{error}</p>}
            {createError && <p style={{ color: 'red', marginTop: '12px' }}>{createError}</p>}
            {depositError && <p style={{ color: 'red', marginTop: '12px' }}>{depositError}</p>}
            {transferError && <p style={{ color: 'red', marginTop: '12px' }}>{transferError}</p>}
        </div>
        
    );

}