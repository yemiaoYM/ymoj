import { onScopeDispose, readonly, ref, watch, type Ref } from 'vue';

/**
 * 延迟展示加载占位，避免快速响应时骨架屏闪烁，加载结束后立即恢复展示
 * @param loading 原始加载状态源
 * @param delay 延迟展示毫秒数，默认 120ms
 * @returns 防抖后的加载展示状态
 */
export function useDelayedLoading(
  loading: Ref<boolean> | (() => boolean),
  delay = 120
) {
  const showLoading = ref(false);
  let timer: ReturnType<typeof setTimeout> | null = null;

  const clearTimer = () => {
    if (timer !== null) {
      clearTimeout(timer);
      timer = null;
    }
  };

  watch(
    loading,
    (active) => {
      clearTimer();
      if (!active) {
        showLoading.value = false;
        return;
      }
      if (delay <= 0) {
        showLoading.value = true;
        return;
      }
      timer = setTimeout(() => {
        timer = null;
        showLoading.value = true;
      }, delay);
    },
    { immediate: true }
  );

  onScopeDispose(clearTimer);

  return readonly(showLoading);
}
