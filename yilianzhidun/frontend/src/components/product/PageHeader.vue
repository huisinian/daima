<template>
  <header class="page-header">
    <div class="page-heading">
      <div v-if="$slots.leading" class="page-leading"><slot name="leading" /></div>
      <div>
        <h1>{{ title }}</h1>
        <p v-if="description">{{ description }}</p>
      </div>
    </div>
    <div v-if="$slots.actions" class="page-actions"><slot name="actions" /></div>
  </header>
</template>

<script setup>
defineProps({ title: { type: String, required: true }, description: { type: String, default: '' } })
</script>

<style scoped>
.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 26px;
}

.page-heading {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  min-width: 0;
}

.page-leading {
  flex: 0 0 auto;
}

h1 {
  margin: 0;
  color: var(--med-ink);
  font-family: var(--med-font-display);
  font-size: var(--med-text-2xl);
  font-weight: 750;
  line-height: 1.24;
  letter-spacing: -0.025em;
  text-wrap: balance;
}

p {
  max-width: 68ch;
  margin: 6px 0 0;
  color: var(--med-ink-muted);
  font-size: var(--med-text-sm);
  text-wrap: pretty;
}

.page-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 0 0 auto;
}

@media (max-width: 768px) {
  .page-header {
    align-items: stretch;
    flex-direction: column;
  }
  .page-actions {
    width: 100%;
    overflow-x: auto;
  }
}
</style>
