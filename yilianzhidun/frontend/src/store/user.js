import { defineStore } from 'pinia'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: '',
    userId: null,
    username: '',
    realName: '',
    role: ''
  }),

  getters: {
    isLoggedIn: (state) => {
      if (state.token) return true
      const localToken = localStorage.getItem('token')
      return !!localToken
    },
    isDoctor: (state) => {
      if (state.role === 'DOCTOR') return true
      try {
        const user = JSON.parse(localStorage.getItem('user') || '{}')
        return user.role === 'DOCTOR'
      } catch { return false }
    },
    isPatient: (state) => {
      if (state.role === 'PATIENT') return true
      try {
        const user = JSON.parse(localStorage.getItem('user') || '{}')
        return user.role === 'PATIENT'
      } catch { return false }
    },
    isSupervisor: (state) => {
      if (state.role === 'SUPERVISOR') return true
      try {
        const user = JSON.parse(localStorage.getItem('user') || '{}')
        return user.role === 'SUPERVISOR'
      } catch { return false }
    },
    isNurse: (state) => {
      if (state.role === 'NURSE') return true
      try {
        const user = JSON.parse(localStorage.getItem('user') || '{}')
        return user.role === 'NURSE'
      } catch { return false }
    },
    isHospitalAdmin: (state) => {
      const role = state.role || JSON.parse(localStorage.getItem('user') || '{}').role
      return role === 'HOSPITAL_ADMIN'
    },
    isDepartmentAdmin: (state) => {
      const role = state.role || JSON.parse(localStorage.getItem('user') || '{}').role
      return role === 'DEPARTMENT_ADMIN'
    }
  },

  actions: {
    initFromStorage() {
      try {
        const storedUser = localStorage.getItem('user')
        const storedToken = localStorage.getItem('token')
        if (storedUser && storedToken) {
          const user = JSON.parse(storedUser)
          this.token = storedToken
          this.userId = user.userId
          this.username = user.username
          this.realName = user.realName
          this.role = user.role
          console.log('从localStorage恢复用户信息')
        }
      } catch (e) {
        console.error('从localStorage加载失败:', e)
        this.logout()
      }
    },

    setUser(data) {
      if (!data || !data.token) {
        console.error('setUser 收到无效数据:', data)
        return
      }
      this.token = data.token
      this.userId = data.userId
      this.username = data.username
      this.realName = data.realName
      this.role = data.role

      const userData = {
        userId: data.userId,
        username: data.username,
        realName: data.realName,
        role: data.role
      }

      // 使用安全的方式存储
      localStorage.setItem('token', data.token)
      localStorage.setItem('user', JSON.stringify(userData))

      console.log('用户信息已保存')
    },

    logout() {
      this.token = ''
      this.userId = null
      this.username = ''
      this.realName = ''
      this.role = ''
      // 清除所有相关存储
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      sessionStorage.clear()
    }
  }
})
