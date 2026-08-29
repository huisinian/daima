import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store/user'

const routes = [
  { path: '/login', name: 'Login', component: () => import('../views/Login.vue') },
  { path: '/register', name: 'Register', component: () => import('../views/Register.vue') },
  {
    path: '/',
    component: () => import('../views/Layout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: '/dashboard',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue')
      },
      {
        path: '/ai-cockpit',
        name: 'AICockpit',
        component: () => import('../views/AICockpit.vue'),
        meta: { roles: ['DOCTOR', 'NURSE', 'HOSPITAL_ADMIN', 'DEPARTMENT_ADMIN', 'SUPERVISOR'] }
      },
      {
        path: '/patient/records',
        name: 'PatientRecords',
        component: () => import('../views/patient/RecordsOwn.vue'),
        meta: { roles: ['PATIENT'] }
      },
      {
        path: '/patient/referrals',
        name: 'PatientReferrals',
        component: () => import('../views/patient/Referrals.vue'),
        meta: { roles: ['PATIENT'] }
      },
      {
        path: '/patient/qrcode',
        name: 'PatientQRCode',
        component: () => import('../views/patient/QRCode.vue'),
        meta: { roles: ['PATIENT'] }
      },
      {
        path: '/patient/face-register',
        name: 'FaceRegister',
        component: () => import('../views/patient/FaceRegister.vue'),
        meta: { roles: ['PATIENT'] }
      },
      {
        path: '/patient/authorizations',
        name: 'PatientAuthorizations',
        component: () => import('../views/patient/Authorizations.vue'),
        meta: { roles: ['PATIENT'] }
      },
      {
        path: '/patient/profile',
        name: 'PatientProfile',
        component: () => import('../views/patient/Profile.vue'),
        meta: { roles: ['PATIENT'] }
      },
      {
        path: '/doctor/records',
        name: 'DoctorRecords',
        component: () => import('../views/doctor/Records.vue'),
        meta: { roles: ['DOCTOR'] }
      },
      {
        path: '/doctor/upload',
        name: 'RecordUpload',
        component: () => import('../views/doctor/RecordUpload.vue'),
        meta: { roles: ['DOCTOR'] }
      },
      {
        path: '/doctor/referral-create',
        name: 'ReferralCreate',
        component: () => import('../views/doctor/ReferralCreate.vue'),
        meta: { roles: ['DOCTOR'] }
      },
      {
        path: '/doctor/pending',
        name: 'PendingReferrals',
        component: () => import('../views/organization/ReferralWorkflow.vue'),
        meta: { roles: ['DOCTOR'] }
      },
      {
        path: '/doctor/appointments',
        name: 'Appointments',
        component: () => import('../views/doctor/Appointments.vue'),
        meta: { roles: ['DOCTOR'] }
      },
      {
        path: '/doctor/inpatient',
        name: 'Inpatient',
        component: () => import('../views/doctor/Inpatient.vue'),
        meta: { roles: ['DOCTOR'] }
      },
      {
        path: '/doctor/ring',
        name: 'RingSignatures',
        component: () => import('../views/doctor/RingSignatures.vue'),
        meta: { roles: ['DOCTOR'] }
      },
      {
        path: '/supervisor/transactions',
        name: 'ChainTransactions',
        component: () => import('../views/supervisor/Transactions.vue'),
        meta: { roles: ['SUPERVISOR'] }
      },
      {
        path: '/supervisor/logs',
        name: 'OperationLogs',
        component: () => import('../views/supervisor/Logs.vue'),
        meta: { roles: ['SUPERVISOR'] }
      },
      {
        path: '/supervisor/trace',
        name: 'TraceSignature',
        component: () => import('../views/supervisor/Trace.vue'),
        meta: { roles: ['SUPERVISOR'] }
      },
      {
        path: '/supervisor/users',
        name: 'UserManagement',
        component: () => import('../views/supervisor/Users.vue'),
        meta: { roles: ['SUPERVISOR'] }
      },
      {
        path: '/supervisor/monitor',
        name: 'ReferralMonitor',
        component: () => import('../views/supervisor/Monitor.vue'),
        meta: { roles: ['SUPERVISOR'] }
      },
      {
        path: '/supervisor/blockchain',
        name: 'BlockchainManage',
        component: () => import('../views/supervisor/Blockchain.vue'),
        meta: { roles: ['SUPERVISOR'] }
      },
      {
        path: '/nurse/patients',
        name: 'NursePatients',
        component: () => import('../views/nurse/PatientVerify.vue'),
        meta: { roles: ['NURSE'] }
      },
      {
        path: '/nurse/inpatient',
        name: 'NurseInpatient',
        component: () => import('../views/nurse/Inpatient.vue'),
        meta: { roles: ['NURSE'] }
      },
      {
        path: '/nurse/tasks',
        name: 'NurseTasks',
        component: () => import('../views/nurse/Tasks.vue'),
        meta: { roles: ['NURSE'] }
      },
      {
        path: '/nurse/coordination',
        name: 'NurseCoordination',
        component: () => import('../views/nurse/CareCoordination.vue'),
        meta: { roles: ['NURSE'] }
      },
      {
        path: '/nurse/logs',
        name: 'NurseLogs',
        component: () => import('../views/nurse/Logs.vue'),
        meta: { roles: ['NURSE'] }
      },
      {
        path: '/organization/manage',
        name: 'OrganizationManage',
        component: () => import('../views/organization/OrganizationManage.vue'),
        meta: { roles: ['SUPERVISOR', 'HOSPITAL_ADMIN'] }
      },
      {
        path: '/organization/referrals',
        name: 'ReferralWorkflow',
        component: () => import('../views/organization/ReferralWorkflow.vue'),
        meta: { roles: ['DOCTOR', 'HOSPITAL_ADMIN', 'DEPARTMENT_ADMIN'] }
      },
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('../views/NotFound.vue')
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：安全验证
router.beforeEach((to, from, next) => {
  // 优先使用Pinia状态，保证数据一致性
  const userStore = useUserStore()
  const isLoggedIn = userStore.isLoggedIn
  const role = userStore.role

  console.log('路由守卫:', { path: to.path, isLoggedIn, role })

  // 1. 未登录用户只能访问登录和注册页
  if (to.path !== '/login' && to.path !== '/register' && !isLoggedIn) {
    ElMessage.warning('请先登录')
    next('/login')
    return
  }

  // 2. 已登录用户不能访问登录和注册页
  if ((to.path === '/login' || to.path === '/register') && isLoggedIn) {
    next('/dashboard')
    return
  }

  // 3. 角色权限验证
  if (to.meta.roles && !to.meta.roles.includes(role)) {
    ElMessage.warning('无权限访问该页面')
    next('/dashboard')
    return
  }

  next()
})

export default router
