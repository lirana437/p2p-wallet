import {useState, type SubmitEvent } from 'react'
import {type Currency, type WalletResponse } from '../types/wallets'
import {apiFetch } from '../api/apiClient'

interface CreateWalletFormProps {
    userId: number
    onCreated: (newWallet: WalletResponse) => void
    onCancel: () => void
}
export function CreateWalletForm({userId, onCreated,onCancel}: CreateWalletFormProps){
    const [selectedCurrency,setSelectedCurrency] = useState<Currency>('ILS')
    const [creatingLoading,setCreatingLoading] = useState(false)
    const [error,setError] = useState<string |null> (null)
    
  
    const handleCreateWallet = async (e:SubmitEvent<HTMLFormElement>)=>{
        e.preventDefault()
        setError(null)
        setCreatingLoading(true)
        try{
            const newWallet = await apiFetch<WalletResponse>('/api/wallets',{method:'POST',body:JSON.stringify({userId:userId, currency:selectedCurrency})})
            onCreated(newWallet)
        }
        catch(err){
            setError(err instanceof Error ? err.message : 'Failed to create wallet')
        }
        finally{
            setCreatingLoading(false)
        }
    }

    return(
        <div>    
            <form onSubmit ={handleCreateWallet}>
                <select value={selectedCurrency} onChange={(e) => setSelectedCurrency(e.target.value as Currency)}>
                <option value="ILS">ILS</option>
                <option value="USD">USD</option>
                <option value="EUR">EUR</option>
                </select>
                <button type="submit" disabled={creatingLoading}>Create Wallet</button>
                <button type="button" onClick={onCancel}>Cancel</button>
            </form>
            {error && <p style={{ color: 'red', marginTop: '12px' }}>{error}</p>}
        </div>
    )
}