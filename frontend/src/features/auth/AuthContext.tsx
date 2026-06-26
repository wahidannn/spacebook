/* eslint-disable react-hooks/set-state-in-effect, react-refresh/only-export-components */
import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, authApi, clearToken, getToken, setToken } from '../../lib/api'
import type { RegisterRequest, UserResponse } from '../../types'

interface AuthContextValue {
  user: UserResponse | null
  loading: boolean
  loginStaff: (email: string, password: string) => Promise<UserResponse>
  loginCustomer: (email: string, password: string) => Promise<UserResponse>
  registerCustomer: (payload: RegisterRequest) => Promise<UserResponse>
  logout: (redirectTo?: string) => void
  refreshMe: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<UserResponse | null>(null)
  const [loading, setLoading] = useState(Boolean(getToken()))
  const navigate = useNavigate()

  const logout = useCallback((redirectTo = '/login') => {
    clearToken()
    setUser(null)
    navigate(redirectTo, { replace: true })
  }, [navigate])

  const refreshMe = useCallback(async () => {
    if (!getToken()) {
      setLoading(false)
      return
    }
    try {
      const me = await authApi.me()
      setUser(me)
    } catch {
      clearToken()
      setUser(null)
    } finally {
      setLoading(false)
    }
  }, [])

  const loginStaff = useCallback(async (email: string, password: string) => {
    const response = await authApi.login(email, password)
    if (response.user.role === 'CUSTOMER') {
      clearToken()
      throw new Error('Customer account cannot access the staff dashboard')
    }
    setToken(response.accessToken)
    setUser(response.user)
    return response.user
  }, [])

  const loginCustomer = useCallback(async (email: string, password: string) => {
    const response = await authApi.login(email, password)
    if (response.user.role !== 'CUSTOMER') {
      clearToken()
      throw new Error('Staff account cannot access the customer area')
    }
    setToken(response.accessToken)
    setUser(response.user)
    return response.user
  }, [])

  const registerCustomer = useCallback(async (payload: RegisterRequest) => {
    const response = await authApi.register(payload)
    if (response.user.role !== 'CUSTOMER') {
      clearToken()
      throw new Error('Registered account is not a customer account')
    }
    setToken(response.accessToken)
    setUser(response.user)
    return response.user
  }, [])

  useEffect(() => {
    void refreshMe()
  }, [refreshMe])

  useEffect(() => {
    const interceptor = api.interceptors.response.use(
      (response) => response,
      (error) => {
        if (error.response?.status === 401) {
          const pathname = window.location.pathname
          const isCustomerArea = pathname.startsWith('/customer') || pathname.startsWith('/spaces') || pathname === '/register'
          logout(isCustomerArea ? '/customer/login' : '/login')
        }
        return Promise.reject(error)
      },
    )
    return () => api.interceptors.response.eject(interceptor)
  }, [logout])

  const value = useMemo(
    () => ({ user, loading, loginStaff, loginCustomer, registerCustomer, logout, refreshMe }),
    [user, loading, loginStaff, loginCustomer, registerCustomer, logout, refreshMe],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within AuthProvider')
  }
  return context
}
