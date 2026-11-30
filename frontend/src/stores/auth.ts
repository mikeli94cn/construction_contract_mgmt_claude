import { defineStore } from 'pinia'
import http, { TOKEN_KEY } from '../api/http'

export interface Me {
  id: number
  username: string
  roles: string[]
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) as string | null,
    me: null as Me | null
  }),
  getters: {
    isAuthenticated: (s) => !!s.token,
    hasRole: (s) => (role: string) => !!s.me?.roles.includes(role)
  },
  actions: {
    async login(username: string, password: string) {
      const { data } = await http.post('/auth/login', { username, password })
      this.token = data.accessToken
      localStorage.setItem(TOKEN_KEY, data.accessToken)
      await this.loadMe()
    },
    async loadMe() {
      const { data } = await http.get<Me>('/auth/me')
      this.me = data
    },
    logout() {
      this.token = null
      this.me = null
      localStorage.removeItem(TOKEN_KEY)
    }
  }
})
