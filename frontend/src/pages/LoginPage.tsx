import { useState, type SubmitEvent } from 'react'

export function LoginPage(){
    const [email,setEmail]= useState('')
    const[password,setPassword] = useState('')
    const[token,setToken] = useState<string | null>(null)
    const[loading,setLoading]= useState(false)
    const[error,setError] = useState<string | null>(null)
    const handleSubmit = async (e:SubmitEvent<HTMLFormElement>) =>{
        e.preventDefault()
        setError(null)
        setLoading(true)
        try{
            const response = await fetch('/api/auth/login',{
                method:'POST',
                headers:{
                    'Content-Type':'application/json',
                },
                body: JSON.stringify({email,password}),
            })
            if(!response.ok){
                throw new Error(`Login error ${response.status}`)
            }
            const data = await response.json()
            setToken(data.token)
            localStorage.setItem('token',data.token)
        }
        catch (err){
            setError(err instanceof Error ? err.message : 'UNKNOWN')
        }
        finally{
            setLoading(false)
        }
    }
    return(
        <div style={{ maxWidth: '400px', margin: '50px auto', fontFamily: 'sans-serif' }}>
      <h2>Login to your account</h2>

      <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
        <input
          type="email"
          placeholder="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          required
        />

        <input
          type="password"
          placeholder="password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          required
        />

        <button type="submit" disabled={loading}>
          {loading ? 'login...' : 'login'}
        </button>
      </form>

      {error && <p style={{ color: 'red', marginTop: '12px' }}>{error}</p>}


      {token && (
        <div style={{ marginTop: '16px', padding: '10px', background: '#e8f5e9', wordBreak: 'break-all' }}>
          <strong>Successful login ! Token:</strong>
          <p>{token}</p>
        </div>
      )}
    </div>
    );
}