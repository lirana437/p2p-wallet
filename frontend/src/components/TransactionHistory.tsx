import { useEffect, useState } from 'react'
import { apiFetch } from '../api/apiClient'
import { type LedgerEntryResponse } from '../types/wallets'

interface TransactionHistoryProps {
  walletId: number
  onClose: () => void
}


export function TransactionHistory({ walletId, onClose }: TransactionHistoryProps) {
    const[loading,setLoading] = useState(false)
    const[error,setError] = useState<string|null>(null)
    const[transactions,setTransactions] = useState<LedgerEntryResponse[]>([])

    useEffect(() => {
        const handleTransactions = async() =>{
            setLoading(true)
            try{    
                setError(null)
                setTransactions(await apiFetch<LedgerEntryResponse[]>(`/api/transfers/wallet/${walletId}/ledger`))
            }
            catch(err){
                setError(err instanceof Error ? err.message : "Failed to fetch ledger")
            }
              finally{
                setLoading(false)
            }
        }
        handleTransactions()
    },[walletId])

    return (
      <div>
            <h3>Transaction History (Wallet #{walletId})</h3>
            {loading && <div>Loading...</div>}
            {!loading && !error && transactions.length == 0 && <div>no History</div> 
            || !loading && !error &&
                transactions.map((tran) => <div key= {tran.id} style={{border: '1px solid #ccc', padding: '8px', marginBottom: '8px'}}>
                        <div>Entry ID: {tran.id}</div>
                        <div>Transfer ID:  {tran.transferId}</div>
                        <div>Amount: {tran.amount}</div>
                        <div>Type: {tran.entryType}</div>
                        <div>Date: {new Date(tran.createdAt).toLocaleString()}</div>
                    </div>
                )
            }
            <button type="button" onClick={onClose}>Close</button>
         {error && <p style={{ color: 'red', marginTop: '12px' }}>{error}</p>}
      </div>
    )
}