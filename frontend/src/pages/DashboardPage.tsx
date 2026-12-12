import { type AuthResponse } from '../types/auth'
import { type WalletResponse } from '../types/wallets'
import {useState,useEffect} from 'react'
import { apiFetch } from '../api/apiClient'

interface DashboardPageProps {
  auth: AuthResponse
  onLogout: () => void
}

export function DashboardPage({auth,onLogout}:DashboardPageProps){
    const [error,setError] = useState<string|null>(null)
    const [wallets,setWallets] = useState<WalletResponse[]>([])
    const [loading,setLoading] = useState(true)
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
            </div>
            }
            {error && <p style={{ color: 'red', marginTop: '12px' }}>{error}</p>}
        </div>
        
    );

}