<template>
  <aside :class="['staff-sidebar', { 'is-collapsed': collapsed }]">
    <div class="brand-row">
      <div class="brand-mark" aria-hidden="true"><span></span></div>
      <div v-show="!collapsed" class="brand-copy"><strong>可信急救智能体</strong><small>医链智盾</small></div>
      <button class="collapse-control" type="button" :aria-label="collapsed ? '展开导航' : '收起导航'" @click="$emit('toggle')">
        <el-icon><component :is="collapsed ? 'Expand' : 'Fold'" /></el-icon>
      </button>
    </div>

    <nav aria-label="主要导航" class="staff-nav">
      <section v-for="group in groups" :key="group.label" class="nav-group">
        <p v-show="!collapsed">{{ group.label }}</p>
        <RouterLink v-for="item in group.items" :key="item.path" :to="item.path" :title="collapsed ? item.label : undefined">
          <el-icon><component :is="item.icon" /></el-icon><span v-show="!collapsed">{{ item.label }}</span>
        </RouterLink>
      </section>
    </nav>

    <div class="trust-foot" v-show="!collapsed"><el-icon><Lock /></el-icon><span>国密保护与全程审计</span></div>
  </aside>
</template>

<script setup>
defineProps({ groups: { type: Array, default: () => [] }, collapsed: Boolean })
defineEmits(['toggle'])
</script>

<style scoped>
.staff-sidebar {
  display: flex;
  width: 256px;
  height: 100dvh;
  padding: 18px 14px 14px;
  flex-direction: column;
  flex: 0 0 auto;
  color: var(--med-shell-ink);
  background:
    radial-gradient(460px 320px at -18% -8%, var(--med-shell-glow), transparent 58%),
    linear-gradient(180deg, var(--med-shell-2) 0%, var(--med-shell) 48%, #06151f 100%);
  border-right: 1px solid var(--med-shell-line);
  box-shadow: var(--med-shadow-sidebar);
  transition: width var(--med-motion-slow) var(--med-ease-out);
  position: sticky;
  top: 0;
  z-index: var(--med-z-header);
}

.staff-sidebar::before {
  content: "";
  position: absolute;
  inset: 0 auto 0 0;
  width: 1px;
  background: linear-gradient(180deg, rgba(67, 198, 176, 0.35), transparent 42%, transparent);
  pointer-events: none;
}

.staff-sidebar.is-collapsed {
  width: 76px;
}

.brand-row {
  display: flex;
  height: 56px;
  align-items: center;
  gap: 11px;
  padding: 0 4px 16px;
  border-bottom: 1px solid var(--med-shell-line);
  position: relative;
}

.brand-mark {
  display: grid;
  width: 40px;
  height: 40px;
  place-items: center;
  flex: 0 0 auto;
  border-radius: 12px;
  color: var(--med-shell-ink);
  background:
    linear-gradient(160deg, rgba(67, 198, 176, 0.18), transparent 55%),
    linear-gradient(180deg, #1a4658, #0f2f3e);
  border: 1px solid rgba(124, 214, 197, 0.28);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.08);
}

.brand-mark span {
  width: 18px;
  height: 18px;
  border: 5px solid #43c6b0;
  border-radius: 50%;
  position: relative;
}

.brand-mark span:after,
.brand-mark span:before {
  position: absolute;
  content: "";
  background: #43c6b0;
  border-radius: 4px;
}

.brand-mark span:before {
  width: 4px;
  height: 26px;
  left: 2px;
  top: -9px;
}

.brand-mark span:after {
  width: 26px;
  height: 4px;
  left: -9px;
  top: 2px;
}

.brand-copy {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
}

.brand-copy strong {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: -0.01em;
  white-space: nowrap;
}

.brand-copy small {
  margin-top: 2px;
  color: var(--med-shell-muted);
  font-size: 11px;
}

.collapse-control {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  flex: 0 0 auto;
  color: #c9dfda;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 10px;
  cursor: pointer;
  transition: background var(--med-motion-base) var(--med-ease-out), color var(--med-motion-base) var(--med-ease-out), transform var(--med-motion-fast) var(--med-ease-out);
}

.collapse-control:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.14);
}

.is-collapsed .collapse-control {
  position: absolute;
  right: -15px;
  top: 24px;
  background: #123646;
  box-shadow: 0 8px 18px rgba(3, 20, 28, 0.4);
}

.staff-nav {
  min-height: 0;
  padding: 16px 0 8px;
  overflow-y: auto;
}

.nav-group {
  margin-bottom: 18px;
}

.nav-group p {
  margin: 0 10px 8px;
  color: #7f9ba7;
  font-size: 11px;
  font-weight: 650;
  letter-spacing: 0.06em;
  text-transform: uppercase;
}

.nav-group a {
  display: flex;
  height: 44px;
  margin: 3px 0;
  padding: 0 12px;
  align-items: center;
  gap: 11px;
  color: #b9cfd8;
  font-weight: 500;
  text-decoration: none;
  border-radius: 12px;
  position: relative;
  transition: transform var(--med-motion-fast) var(--med-ease-out), background var(--med-motion-base) var(--med-ease-out), color var(--med-motion-base) var(--med-ease-out);
}

.nav-group a:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.08);
  transform: translateX(2px);
}

.nav-group a.router-link-active {
  color: #fff;
  font-weight: 650;
  background: var(--med-shell-active);
  box-shadow: inset 0 0 0 1px rgba(67, 198, 176, 0.18);
}

.nav-group a.router-link-active::before {
  content: "";
  position: absolute;
  left: 0;
  top: 50%;
  width: 3px;
  height: 20px;
  border-radius: 999px;
  background: #43c6b0;
  transform: translateY(-50%);
}

.nav-group .el-icon {
  font-size: 18px;
  flex: 0 0 auto;
}

.is-collapsed .nav-group a {
  padding: 0;
  justify-content: center;
}

.is-collapsed .nav-group a.router-link-active::before {
  left: 6px;
}

.trust-foot {
  display: flex;
  min-height: 46px;
  margin-top: auto;
  padding: 11px 12px;
  align-items: center;
  gap: 9px;
  color: #a6c0ca;
  font-size: 11px;
  line-height: 1.35;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid var(--med-shell-line);
}

.trust-foot .el-icon {
  color: #43c6b0;
  flex: 0 0 auto;
}

@media (max-width: 992px) {
  .staff-sidebar {
    width: 76px;
  }
  .staff-sidebar .brand-copy,
  .staff-sidebar .nav-group p,
  .staff-sidebar .nav-group a span,
  .staff-sidebar .trust-foot {
    display: none;
  }
  .staff-sidebar .nav-group a {
    padding: 0;
    justify-content: center;
  }
}
</style>
