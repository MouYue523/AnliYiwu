import { defineStore } from 'pinia'
import { authApi, type UserVO } from '../api'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('anli_token') || '',
    user: JSON.parse(localStorage.getItem('anli_user') || 'null') as UserVO | null
  }),
  getters: {
    isLogin: (s) => !!s.token,
    isAdmin: (s) => s.user?.role === 'ADMIN'
  },
  actions: {
    setAuth(token: string, user: UserVO) {
      this.token = token
      this.user = user
      localStorage.setItem('anli_token', token)
      localStorage.setItem('anli_user', JSON.stringify(user))
    },
    async login(account: string, password: string) {
      const r = await authApi.login({ account, password })
      this.setAuth(r.token, r.user)
    },
    async register(data: any) {
      const r = await authApi.register(data)
      this.setAuth(r.token, r.user)
    },
    async fetchMe() {
      if (!this.token) return
      try {
        this.user = await authApi.me()
        localStorage.setItem('anli_user', JSON.stringify(this.user))
      } catch {
        this.logoutLocal()
      }
    },
    async logout() {
      try {
        await authApi.logout()
      } catch {
        // 忽略退出时的网络错误
      }
      this.logoutLocal()
    },
    logoutLocal() {
      this.token = ''
      this.user = null
      localStorage.removeItem('anli_token')
      localStorage.removeItem('anli_user')
    }
  }
})
