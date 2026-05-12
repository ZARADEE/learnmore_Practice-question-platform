import request from '../utils/request'

export interface LoginData {
  username: string
  password: string
}

export interface RegisterData {
  username: string
  password: string
  realName: string
  email: string
}

export interface TokenResponse {
  accessToken: string
  refreshToken: string
  expiresIn: number
  role: string
  username: string
  realName: string
}

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

export function login(data: LoginData) {
  return request.post<any, ApiResponse<TokenResponse>>('/api/auth/login', data)
}

export function register(data: RegisterData) {
  return request.post<any, ApiResponse<TokenResponse>>('/api/auth/register', data)
}

export function refreshToken(refreshToken: string) {
  return request.post<any, ApiResponse<TokenResponse>>('/api/auth/refresh', { refreshToken })
}
