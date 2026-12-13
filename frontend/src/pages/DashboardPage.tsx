import { type AuthResponse } from '../types/auth'
import { type Currency, type WalletResponse } from '../types/wallets'
import {useState,useEffect, type SubmitEvent } from 'react'
import { apiFetch } from '../api/apiClient'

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
                    </div>
                    )
                }
                {!isCreating && <button onClick={() => setIsCreating(true)}>+ add new wallet</button>}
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
        </div>
        
    );

}