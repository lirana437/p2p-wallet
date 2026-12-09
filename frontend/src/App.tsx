import { useState } from 'react'
import { LoginPage } from './pages/LoginPage'
import { RegisterPage } from './pages/RegisterPage'

export function App() {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem('token'))
  const [isRegister, setIsRegister] = useState(false)

  const handleAuthSuccess = (newToken: string) => {
    localStorage.setItem('token', newToken)
    setToken(newToken)
  }

  const handleLogout = () => {
    localStorage.removeItem('token')
    setToken(null)
  }

  if (token) {
    return (
      <div style={{ maxWidth: '600px', margin: '50px auto', fontFamily: 'sans-serif' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <h2>My P2P Wallet</h2>
          <button onClick={handleLogout}>Logout</button>
        </div>
        <p>You are logged in! Next step: load wallets here.</p>
      </div>
    )
  }
  return (
   <div>
      {
        isRegister ? 
        <RegisterPage onAuthSuccess={handleAuthSuccess}/> 
        : 
        <LoginPage onAuthSuccess={handleAuthSuccess}/>
      }

      <div style={{ textAlign: 'center', marginTop: '16px', fontFamily: 'sans-serif' }}>
        <button onClick={() => setIsRegister(!isRegister)}>
          {isRegister ? 'Already have an account? Login' : "Don't have an account? Register"}
        </button>
      </div>
    </div>
  )
}

export default App