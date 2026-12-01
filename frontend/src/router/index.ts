import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { resolveGuard } from './guard'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: () => import('../views/LoginView.vue'), meta: { public: true } },
    {
      path: '/',
      component: () => import('../views/AppLayout.vue'),
      children: [
        { path: '', component: () => import('../views/HomeView.vue') },
        { path: 'projects', component: () => import('../views/ProjectsView.vue') },
        { path: 'projects/:id(\\d+)', component: () => import('../views/ProjectDetailView.vue') },
        { path: 'partners', component: () => import('../views/PartnersView.vue') },
        { path: 'partners/:id(\\d+)', component: () => import('../views/PartnerDetailView.vue') },
        { path: 'users', component: () => import('../views/UsersView.vue'), meta: { roles: ['ADMIN'] } }
      ]
    }
  ]
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (auth.token && !auth.me) {
    try {
      await auth.loadMe()
    } catch {
      auth.logout()
    }
  }
  const meta = to.matched.reduce((acc, r) => ({ ...acc, ...r.meta }), {})
  return resolveGuard(meta, auth.isAuthenticated, auth.me?.roles ?? []) ?? true
})

export default router
