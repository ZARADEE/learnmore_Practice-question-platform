import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, register as registerApi, refreshToken as refreshApi } from '../api/auth'
import type { LoginData, RegisterData } from '../api/auth'

export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref<string | null>(localStorage.getItem('accessToken'))
  const _refreshToken = ref<string | null>(localStorage.getItem('refreshToken'))
  const role = ref<string | null>(localStorage.getItem('role'))
  const username = ref<string | null>(localStorage.getItem('username'))
  const realName = ref<string | null>(localStorage.getItem('realName'))

  const isLoggedIn = computed(() => !!accessToken.value)
  const isAdmin = computed(() => role.value === 'ADMIN')
  const isStudent = computed(() => role.value === 'STUDENT')

  function setAuth(data: {
    accessToken: string
    refreshToken: string
    role: string
    username: string
    realName: string
  }) {
    accessToken.value = data.accessToken
    _refreshToken.value = data.refreshToken
    role.value = data.role
    username.value = data.username
    realName.value = data.realName

    localStorage.setItem('accessToken', data.accessToken)
    localStorage.setItem('refreshToken', data.refreshToken)
    localStorage.setItem('role', data.role)
    localStorage.setItem('username', data.username)
    localStorage.setItem('realName', data.realName)
  }

  async function login(data: LoginData) {
    const res = await loginApi(data)
    setAuth(res.data)
    return res.data
  }

  async function register(data: RegisterData) {
    const res = await registerApi(data)
    setAuth(res.data)
    return res.data
  }

  async function refreshAccessToken() {
    if (!_refreshToken.value) throw new Error('No refresh token')
    const res = await refreshApi(_refreshToken.value)
    setAuth(res.data)
  }

  function logout() {
    accessToken.value = null
    _refreshToken.value = null
    role.value = null
    username.value = null
    realName.value = null

    localStorage.removeItem('accessToken')
    localStorage.removeItem('refreshToken')
    localStorage.removeItem('role')
    localStorage.removeItem('username')
    localStorage.removeItem('realName')
  }

  return {
    accessToken,
    role,
    username,
    realName,
    isLoggedIn,
    isAdmin,
    isStudent,
    login,
    register,
    refreshAccessToken,
    logout,
  }
})
