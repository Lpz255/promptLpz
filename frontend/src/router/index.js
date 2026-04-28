import { createRouter, createWebHistory } from 'vue-router'
import LoginView from '../views/LoginView.vue'
import OptimizeView from '../views/OptimizeView.vue'
import HistoryView from '../views/HistoryView.vue'

const routes = [
  { path: '/login', name: 'login', component: LoginView },
  { path: '/', redirect: '/optimize' },
  { path: '/optimize', name: 'optimize', component: OptimizeView, meta: { requiresAuth: true } },
  { path: '/history', name: 'history', component: HistoryView, meta: { requiresAuth: true } }
]

export const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.meta.requiresAuth && !localStorage.getItem('token')) {
    return { name: 'login' }
  }
})
