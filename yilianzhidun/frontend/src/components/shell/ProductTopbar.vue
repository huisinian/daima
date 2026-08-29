<template>
  <header class="product-topbar">
    <div class="page-context"><span>{{ meta.title }}</span><small>{{ meta.description }}</small></div>
    <div class="top-actions">
      <button class="top-icon" type="button" aria-label="通知"><el-icon :size="18"><Bell /></el-icon><span class="top-icon__badge" aria-hidden="true"></span></button>
      <el-dropdown trigger="click" @command="command => $emit(command)">
        <button class="account-button" type="button">
          <span class="avatar">{{ initial }}</span>
          <span class="account-copy"><strong>{{ name }}</strong><small>{{ roleLabel }}</small></span>
          <el-icon><ArrowDown /></el-icon>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile"><el-icon><User /></el-icon>个人资料</el-dropdown-item>
            <el-dropdown-item divided command="logout"><el-icon><SwitchButton /></el-icon>安全退出</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </header>
</template>
<script setup>
import { computed } from 'vue'
const props = defineProps({ meta: { type: Object, required: true }, name: { type: String, default: '用户' }, roleLabel: { type: String, default: '' } })
defineEmits(['logout', 'profile'])
const initial = computed(() => props.name?.charAt(0) || '用')
</script>
<style scoped>
.product-topbar {
  display: flex;
  min-height: 72px;
  padding: 10px clamp(18px, 2.5vw, 32px);
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  background: var(--med-surface-glass);
  backdrop-filter: blur(14px) saturate(1.15);
  -webkit-backdrop-filter: blur(14px) saturate(1.15);
  border-bottom: 1px solid rgba(217, 226, 232, 0.9);
  box-shadow: var(--med-shadow-topbar);
  position: sticky;
  top: 0;
  z-index: var(--med-z-sticky);
}

.page-context {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 3px;
}

.page-context span {
  color: var(--med-ink);
  font-family: var(--med-font-display);
  font-size: 17px;
  font-weight: 750;
  letter-spacing: -0.02em;
  line-height: 1.2;
}

.page-context small {
  color: var(--med-ink-muted);
  font-size: 12px;
  line-height: 1.35;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.top-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.top-icon,
.account-button {
  min-height: 44px;
  color: var(--med-ink-secondary);
  background: var(--med-surface);
  border: 1px solid var(--med-border-strong);
  cursor: pointer;
  transition: border-color var(--med-motion-base) var(--med-ease-out), background var(--med-motion-base) var(--med-ease-out), box-shadow var(--med-motion-base) var(--med-ease-out), transform var(--med-motion-fast) var(--med-ease-out);
}

.top-icon:hover,
.account-button:hover {
  border-color: var(--med-accent);
  background: var(--med-accent-softer);
  box-shadow: var(--med-focus-ring);
  transform: translateY(-1px);
}

.top-icon {
  display: grid;
  width: 44px;
  place-items: center;
  border-radius: 12px;
  position: relative;
  color: var(--med-ink);
}

.top-icon .el-icon {
  color: inherit;
}

.top-icon__badge {
  position: absolute;
  right: 9px;
  top: 8px;
  width: 7px;
  height: 7px;
  background: var(--med-danger);
  border: 2px solid var(--med-surface);
  border-radius: 50%;
  pointer-events: none;
}

.account-button {
  display: flex;
  padding: 4px 10px 4px 5px;
  align-items: center;
  gap: 9px;
  border-radius: 12px;
}

.avatar {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  color: var(--med-on-accent);
  font-weight: 700;
  background: linear-gradient(180deg, var(--med-accent), var(--med-accent-hover));
  border-radius: 10px;
  box-shadow: 0 6px 14px -8px rgba(13, 124, 112, 0.55);
}

.account-copy {
  display: flex;
  min-width: 74px;
  text-align: left;
  flex-direction: column;
}

.account-copy strong {
  color: var(--med-ink);
  font-size: 13px;
  font-weight: 700;
}

.account-copy small {
  display: inline-flex;
  width: fit-content;
  margin-top: 2px;
  padding: 1px 7px;
  color: var(--med-accent-hover);
  font-size: 11px;
  font-weight: 650;
  background: var(--med-accent-softer);
  border-radius: 999px;
}

@media (max-width: 640px) {
  .page-context small,
  .account-copy {
    display: none;
  }
  .product-topbar {
    padding-inline: 14px;
  }
}

@media (prefers-reduced-transparency: reduce) {
  .product-topbar {
    background: var(--med-surface);
    backdrop-filter: none;
    -webkit-backdrop-filter: none;
  }
}
</style>
