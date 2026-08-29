import { defineStore } from 'pinia'
import { ROLE_NAMES } from '../config/roles'
import { request } from '../api/http'
export const useAuthStore = defineStore('auth', {
  state:()=>({ token:'', user:null }),
  getters:{ role:s=>s.user?.role||'', roleName:s=>ROLE_NAMES[s.user?.role]||'未登录', loggedIn:s=>!!s.token },
  actions:{
    restore(){ this.token=uni.getStorageSync('token')||''; this.user=uni.getStorageSync('user')||null },
    setSession(data){ this.token=data.token; this.user=data; uni.setStorageSync('token',data.token); uni.setStorageSync('user',data); this.refreshTabBar() },
    async logout(){
      try { if(this.token) await request({url:'/auth/logout',method:'POST'}) } catch(_) {}
      finally { this.token='';this.user=null;uni.removeStorageSync('token');uni.removeStorageSync('user');uni.reLaunch({url:'/pages/login/index'}) }
    },
    refreshTabBar(){
      if(!this.user)return
      const patient=this.user.role==='PATIENT'
      uni.setTabBarItem({index:0,text:patient?'急护':'工作台'})
      uni.setTabBarItem({index:1,text:patient?'转诊':'待办'})
    }
  }
})
