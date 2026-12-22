

export async function apiFetch <T>(endpoint:string , options: RequestInit = {}) : Promise <T>{
    const token = localStorage.getItem('token');

    const headers: Record<string, string> = {
        'Content-Type' : 'application/json',
        ...(options.headers as Record<string, string>),
    }
    if(token){
        headers['Authorization'] = `Bearer ${token}`
    }

    const response = await fetch(endpoint,{...options,headers})
    if(!response.ok){
        if (response.status === 401 && !endpoint.startsWith("/api/auth/")) {
      localStorage.removeItem("token");
      localStorage.removeItem("auth");
      window.location.href = "/";
    }
        const errorData = await response.json().catch(() => null)
        const errorMessage = errorData?.message || `Request failed with status ${response.status}`
        throw new Error(errorMessage)
    }

    if(response.status === 204){
        return undefined as T
    }

    return response.json() as Promise <T>
    
}