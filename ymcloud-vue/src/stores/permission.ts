import { defineStore } from 'pinia';
import { shallowRef, ref, watch } from 'vue';
import type { RouteRecordRaw } from 'vue-router';
import router from '@/router';
import { dynamicRoutes, menuRoutes } from '@/router/modules/admin';
import { useUserStore } from '@/stores/user';

export const usePermissionStore = defineStore('permission', () => {
  const userStore = useUserStore();
  const sidebarRouters = shallowRef<RouteRecordRaw[]>([]);
  const isRoutesLoaded = ref(false);
  let routeRemovers: (() => void)[] = [];

  const resetRoutes = () => {
    routeRemovers.forEach(remove => remove());
    routeRemovers = [];
    sidebarRouters.value = [];
    isRoutesLoaded.value = false;
  };

  const allowed = (route: RouteRecordRaw) =>
    !!route.meta?.roles && userStore.hasAnyRole(route.meta.roles);

  const generateSidebarRouters = () => {
    if (!userStore.isLogin || isRoutesLoaded.value) {
      return;
    }
    sidebarRouters.value = menuRoutes.map(route => ({
      ...route,
      children: route.children!.filter(allowed),
    } as RouteRecordRaw)).filter(route => route.children!.length > 0);
    const routes = [...sidebarRouters.value, ...dynamicRoutes.filter(allowed)];
    routeRemovers = routes.map(route => router.addRoute(route));
    isRoutesLoaded.value = true;
  };

  watch([() => userStore.user?.id, () => userStore.user?.role], resetRoutes, { flush: 'sync' });

  return { sidebarRouters, generateSidebarRouters, isRoutesLoaded, resetRoutes };
});
