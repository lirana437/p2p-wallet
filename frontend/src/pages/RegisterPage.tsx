import { useState, type SubmitEvent } from 'react'

export function RegisterPage(){
    const [email,setEmail] = useState('')
    const [password,setPassword] = useState('')
    const [fullName,setFullName] = useState('')
    const [token,setToken] = useState<string | null>(null)
    const[loading,setLoading]= useState(false)
    const[error,setError] = useState<string | null>(null)
    const handleSubmit = async (e:SubmitEvent<HTMLFormElement>) =>{
        e.preventDefault()
        setError(null)
        setLoading(true)
        try{
            const response = await fetch('/api/auth/register',{
                method:'POST',
                headers:{
                    'Content-Type':'application/json',
                },
                body: JSON.stringify({email,password,fullName}),
            })
            if(!response.ok){
                throw new Error(`register error ${response.status}`)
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
      <h2>Create an account</h2>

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

        <input
          type="text"
          placeholder="full name"
          value={fullName}
          onChange={(e) => setFullName(e.target.value)}
          required
        />

        <button type="submit" disabled={loading}>
          {loading ? 'Loading...' : 'register'}
        </button>
      </form>

      {error && <p style={{ color: 'red', marginTop: '12px' }}>{error}</p>}


      {token && (
        <div style={{ marginTop: '16px', padding: '10px', background: '#e8f5e9', wordBreak: 'break-all' }}>
          <strong>Successful register ! Token:</strong>
          <p>{token}</p>
        </div>
      )}
    </div>
    );


}