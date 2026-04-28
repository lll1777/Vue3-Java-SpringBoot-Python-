import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { userApi } from '@/api'

export const useUserStore = defineStore('user', () => {
  const token = ref<string | null>(localStorage.getItem('token'))
  const userInfo = ref<any>(null)
  const roles = ref<string[]>([])
  
  const isLoggedIn = computed(() => !!token.value)
  
  const setToken = (newToken: string) => {
    token.value = newToken
    localStorage.setItem('token', newToken)
  }
  
  const setUserInfo = (info: any) => {
    userInfo.value = info
    roles.value = info.roles || []
  }
  
  const login = async (loginData: { username: string; password: string }) => {
    const res = await userApi.login(loginData)
    setToken(res.token)
    setUserInfo(res.user)
    return res
  }
  
  const register = async (registerData: any) => {
    return await userApi.register(registerData)
  }
  
  const getUserInfo = async () => {
    try {
      const res = await userApi.getCurrentUser()
      setUserInfo(res)
      return res
    } catch (error) {
      logout()
      throw error
    }
  }
  
  const logout = () => {
    token.value = null
    userInfo.value = null
    roles.value = []
    localStorage.removeItem('token')
  }
  
  const hasRole = (role: string) => {
    return roles.value.includes(role)
  }
  
  const isAdmin = computed(() => hasRole('ROLE_ADMIN'))
  const isMaintenance = computed(() => hasRole('ROLE_MAINTENANCE') || hasRole('ROLE_ADMIN'))
  const isStudent = computed(() => hasRole('ROLE_STUDENT'))
  const isTeacher = computed(() => hasRole('ROLE_TEACHER'))
  
  return {
    token,
    userInfo,
    roles,
    isLoggedIn,
    isAdmin,
    isMaintenance,
    isStudent,
    isTeacher,
    setToken,
    setUserInfo,
    login,
    register,
    getUserInfo,
    logout,
    hasRole
  }
})
