import { onBeforeUnmount, onMounted, readonly, ref } from 'vue'

export function useReducedMotion() {
  const reduced = ref(false)
  let mediaQuery = null

  const syncPreference = (event) => {
    reduced.value = event.matches
  }

  onMounted(() => {
    mediaQuery = window.matchMedia('(prefers-reduced-motion: reduce)')
    syncPreference(mediaQuery)
    mediaQuery.addEventListener('change', syncPreference)
  })

  onBeforeUnmount(() => {
    mediaQuery?.removeEventListener('change', syncPreference)
  })

  return readonly(reduced)
}
