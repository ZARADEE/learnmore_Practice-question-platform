import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/auth/Login.vue'),
    meta: { guest: true },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/auth/Register.vue'),
    meta: { guest: true },
  },
  {
    path: '/',
    component: () => import('../layouts/DefaultLayout.vue'),
    children: [
      {
        path: '',
        name: 'StudentDashboard',
        component: () => import('../views/student/Dashboard.vue'),
        meta: { requiresAuth: true, role: 'STUDENT' },
      },
      {
        path: 'practice',
        name: 'Practice',
        component: () => import('../views/student/PracticeView.vue'),
        meta: { requiresAuth: true, role: 'STUDENT' },
      },
      {
        path: 'exams',
        name: 'StudentExams',
        component: () => import('../views/student/ExamCenter.vue'),
        meta: { requiresAuth: true, role: 'STUDENT' },
      },
      {
        path: 'wrong-book',
        name: 'WrongBook',
        component: () => import('../views/student/WrongBook.vue'),
        meta: { requiresAuth: true, role: 'STUDENT' },
      },
      {
        path: 'my-scores',
        name: 'MyScores',
        component: () => import('../views/student/MyScores.vue'),
        meta: { requiresAuth: true, role: 'STUDENT' },
      },
      {
        path: 'my-scores/:scoreId/review',
        name: 'ScoreReview',
        component: () => import('../views/student/ExamReview.vue'),
        meta: { requiresAuth: true, role: 'STUDENT' },
      },
    ],
  },
  {
    path: '/exam',
    component: () => import('../layouts/ExamLayout.vue'),
    children: [
      {
        path: ':examId',
        name: 'StudentExamView',
        component: () => import('../views/student/ExamView.vue'),
        meta: { requiresAuth: true, role: 'STUDENT' },
      },
    ],
  },
  {
    path: '/admin',
    component: () => import('../layouts/AdminLayoutV2.vue'),
    children: [
      {
        path: '',
        name: 'AdminDashboard',
        component: () => import('../views/admin2/Dashboard.vue'),
        meta: { requiresAuth: true, role: 'ADMIN' },
      },
      {
        path: 'questions',
        name: 'QuestionManage',
        component: () => import('../views/admin2/QuestionManage.vue'),
        meta: { requiresAuth: true, role: 'ADMIN' },
      },
      {
        path: 'courses',
        name: 'CourseManage',
        component: () => import('../views/admin2/CourseManage.vue'),
        meta: { requiresAuth: true, role: 'ADMIN' },
      },
      {
        path: 'exams',
        name: 'ExamManage',
        component: () => import('../views/admin2/ExamManage.vue'),
        meta: { requiresAuth: true, role: 'ADMIN' },
      },
      {
        path: 'users',
        name: 'UserManage',
        component: () => import('../views/admin2/UserManage.vue'),
        meta: { requiresAuth: true, role: 'ADMIN' },
      },
      {
        path: 'analytics',
        name: 'AdminAnalytics',
        component: () => import('../views/admin2/Analytics.vue'),
        meta: { requiresAuth: true, role: 'ADMIN' },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, _from, next) => {
  const authStore = useAuthStore()

  if (to.meta.requiresAuth && !authStore.isLoggedIn) {
    return next({ name: 'Login', query: { redirect: to.fullPath } })
  }

  if (to.meta.guest && authStore.isLoggedIn) {
    return next(authStore.isAdmin ? '/admin' : '/')
  }

  if (to.meta.role) {
    if (to.meta.role === 'ADMIN' && !authStore.isAdmin) {
      return next('/')
    }
    if (to.meta.role === 'STUDENT' && !authStore.isStudent) {
      return next('/admin')
    }
  }

  next()
})

export default router
