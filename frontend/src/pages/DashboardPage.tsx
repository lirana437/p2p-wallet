import { type AuthResponse } from '../types/auth'
import {  type WalletResponse } from '../types/wallets'
import {useState,useEffect } from 'react'
import { apiFetch } from '../api/apiClient'

import { CreateWalletForm } from '../components/CreateWalletForm'
import { WalletCard, type WalletAction } from '../components/WalletCard'

interface DashboardPageProps {
  auth: AuthResponse
  onLogout: () => void
}

export function DashboardPage({auth,onLogout}:DashboardPageProps){
    const [error,setError] = useState<string|null>(null)
    const [wallets,setWallets] = useState<WalletResponse[]>([])
    const [loading,setLoading] = useState(true)
    const [isCreating,setIsCreating] = useState(false)
    const [activePanel, setActivePanel] = useState<{
        walletId: number
        action: WalletAction
    } | null>(null)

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

    const handleBalanceChange = (walletId: number, newBalance: number) => {
        setWallets((prev) =>
            prev.map((wallet) =>
                wallet.id === walletId ? { ...wallet, balance: newBalance } : wallet
            )
        )
    } 

   
    return(
        <div>
            <button onClick={onLogout}>Logout</button>
            <h2>Hello {auth.fullName}</h2>
            { loading && <div>loading...</div>}
            {error && <p style={{ color: 'red', marginTop: '12px' }}>{error}</p>}
            {!loading && !error &&
                <div>
                    {wallets.length === 0 
                        ?
                        <div>You have no wallets!</div> 
                        :
                        wallets.map((wallet) => 
                            <WalletCard
                                key={wallet.id}
                                wallet={wallet}
                                activeAction={
                                    activePanel?.walletId === wallet.id ? activePanel.action : null
                                }
                                onActionChange={(action) => {
                                        setIsCreating(false)
                                        setActivePanel(action ? { walletId: wallet.id, action } : null)
                                    }
                                }
                                onBalanceChange={handleBalanceChange}
                            />
                                
                        )
                    }
                    {!isCreating && <button onClick={() => 
                        {
                            setIsCreating(true)
                            setActivePanel(null)
                        }}>
                            + add new wallet
                        </button>}
                    {isCreating && 
                        <CreateWalletForm userId={auth.userId} 
                            onCreated={(newWallet) => {
                                    setWallets((prev) => [...prev,newWallet])
                                    setIsCreating(false)
                                }
                            } 
                            onCancel={() => setIsCreating(false)}
                        />
                    }
                </div>
            }
        </div>
        
    );

}