import axios from 'axios'

export const TOKEN_KEY = 'ccm.token'

const http = axios.create({ baseURL: '/api/v1' })

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  (r) => r,
  (error) => {
    const isLogin = error.config?.url?.includes('/auth/login')
    if (error.response?.status === 401 && !isLogin) {
      localStorage.removeItem(TOKEN_KEY)
      window.location.assign('/login')
    }
    return Promise.reject(error)
  }
)

export function errorMessage(error: unknown): string {
  const data = (error as { response?: { data?: { detail?: string } } })?.response?.data
  return data?.detail ?? 'Request failed'
}

export default http
