export interface AuthPageProps {
  onAuthSuccess: (data: AuthResponse) => void
}

export interface LoginRequest{
    email:string
    password:string
}

export interface CreateUserRequest{
  email:string
  password:string
  fullName:string
}

export interface AuthResponse{
  token:string
  userId:number
  email:string
  fullName:string
}

export interface UserResponse{
  id:number
  email:string
  fullName:string
}