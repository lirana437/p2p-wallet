import { useState } from 'react'
import { LoginPage } from './pages/LoginPage'
import { RegisterPage } from './pages/RegisterPage'

export function App() {
  const [isRegister, setIsRegister] = useState(false)
  return (
   <div>
      {isRegister ? <RegisterPage /> : <LoginPage />}

      <div style={{ textAlign: 'center', marginTop: '16px', fontFamily: 'sans-serif' }}>
        <button onClick={() => setIsRegister(!isRegister)}>
          {isRegister ? 'Already have an account? Login' : "Don't have an account? Register"}
        </button>
      </div>
    </div>
  )
}

export default App