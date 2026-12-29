import type { RoleType } from '@/constants/role';
import { shallowRef, watchEffect, type Directive, type ShallowRef, type WatchStopHandle } from 'vue';
import { useUserStore } from '@/stores/user';

/**
 * 根据权限控制操作入口，权限变化后同步恢复或隐藏
 */
type RoleEntry = {
  roles: ShallowRef<RoleType | RoleType[]>;
  stop: WatchStopHandle;
};

const entries = new WeakMap<HTMLElement, RoleEntry>();

export const hasRole: Directive<HTMLElement, RoleType | RoleType[]> = {
  mounted(el, binding) {
    const userStore = useUserStore();
    const roles = shallowRef(binding.value);
    const originalDisplay = el.style.display;
    const stop = watchEffect(() => {
      const allowed = Array.isArray(roles.value)
        ? userStore.hasAnyRole(roles.value)
        : userStore.hasRole(roles.value);
      el.style.display = allowed ? originalDisplay : 'none';
    });
    entries.set(el, { roles, stop });
  },
  updated(el, binding) {
    const entry = entries.get(el);
    if (entry) {
      entry.roles.value = binding.value;
    }
  },
  unmounted(el) {
    entries.get(el)?.stop();
    entries.delete(el);
  },
};
