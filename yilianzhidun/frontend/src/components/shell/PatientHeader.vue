<template>
  <header class="patient-header">
    <RouterLink to="/dashboard" class="patient-brand">
      <span class="patient-mark" aria-hidden="true">+</span>
      <span class="patient-brand-copy"><strong>可信急救助手</strong><small>医链智盾患者服务</small></span>
    </RouterLink>
    <nav aria-label="患者服务导航" class="patient-nav">
      <RouterLink v-for="item in items" :key="item.path" :to="item.path">
        <el-icon><component :is="item.icon" /></el-icon><span>{{ item.label }}</span>
      </RouterLink>
    </nav>
    <slot name="account" />
  </header>
</template>
<script setup>
defineProps({ items: { type: Array, default: () => [] } })
</script>
<style scoped>
.patient-header {
  display: flex;
  min-height: 76px;
  padding: 12px clamp(16px, 3vw, 42px);
  align-items: center;
  gap: 24px;
  background: var(--med-surface-glass);
  backdrop-filter: blur(14px) saturate(1.15);
  -webkit-backdrop-filter: blur(14px) saturate(1.15);
  border-bottom: 1px solid rgba(217, 226, 232, 0.9);
  box-shadow: var(--med-shadow-topbar);
  position: sticky;
  top: 0;
  z-index: var(--med-z-header);
}

.patient-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  color: var(--med-ink);
  text-decoration: none;
  white-space: nowrap;
}

.patient-mark {
  display: grid;
  width: 40px;
  height: 40px;
  place-items: center;
  color: var(--med-on-accent);
  font-size: 25px;
  font-weight: 500;
  background: linear-gradient(180deg, var(--med-accent), var(--med-accent-hover));
  border-radius: 12px;
  box-shadow: 0 8px 18px -8px rgba(13, 124, 112, 0.55);
}

.patient-brand-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.patient-brand strong {
  font-size: 15px;
  font-weight: 750;
  letter-spacing: -0.01em;
}

.patient-brand small {
  color: var(--med-ink-muted);
  font-size: 11px;
}

.patient-nav {
  display: flex;
  min-width: 0;
  flex: 1;
  justify-content: center;
  gap: 4px;
  padding: 4px;
  background: rgba(232, 238, 242, 0.72);
  border: 1px solid var(--med-border);
  border-radius: 14px;
}

.patient-nav a {
  display: flex;
  min-height: 40px;
  padding: 0 14px;
  align-items: center;
  gap: 7px;
  color: var(--med-ink-secondary);
  font-size: 13px;
  font-weight: 600;
  text-decoration: none;
  border-radius: 11px;
  white-space: nowrap;
  transition: background var(--med-motion-base) var(--med-ease-out), color var(--med-motion-base) var(--med-ease-out), box-shadow var(--med-motion-base) var(--med-ease-out), transform var(--med-motion-fast) var(--med-ease-out);
}

.patient-nav a:hover {
  color: var(--med-accent-hover);
  background: rgba(255, 255, 255, 0.72);
  transform: translateY(-1px);
}

.patient-nav a.router-link-active {
  color: var(--med-accent-hover);
  font-weight: 700;
  background: var(--med-surface);
  box-shadow: 0 1px 2px rgba(13, 31, 43, 0.06), 0 8px 18px -14px rgba(13, 31, 43, 0.2);
}

@media (max-width: 900px) {
  .patient-header {
    flex-wrap: wrap;
    gap: 10px;
  }
  .patient-nav {
    order: 3;
    width: 100%;
    justify-content: flex-start;
    overflow-x: auto;
  }
  .patient-nav a {
    flex: 0 0 auto;
  }
}

@media (prefers-reduced-transparency: reduce) {
  .patient-header {
    background: var(--med-surface);
    backdrop-filter: none;
    -webkit-backdrop-filter: none;
  }
}
</style>
