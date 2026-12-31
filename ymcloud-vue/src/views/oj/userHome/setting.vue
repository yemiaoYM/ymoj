<template>
  <div>
    <el-card class="box-card" style="margin-top: 20px;">
      <el-collapse v-model="activeName" accordion v-if="userStore.user">
        <el-collapse-item name="Account">
          <template #title>
            <el-icon class="icon"><Tools /></el-icon>账户设置
          </template>
          <component :is="Account"></component>
        </el-collapse-item>

        <el-collapse-item name="UserInfo">
          <template #title>
            <el-icon class="icon"><Tools /></el-icon>资料设置
          </template>
          <component :is="UserInfo"></component>
        </el-collapse-item>
      </el-collapse>
      <template v-else>
        <el-skeleton v-if="showSkeleton" class="ym-skeleton-fade" animated>
          <template #template>
            <div class="setting-sk">
              <div class="setting-sk-collapse-row">
                <x-flex align="center" :size="8" :wrap="false">
                  <el-skeleton-item variant="rect" style="width: 18px; height: 18px; border-radius: 4px;" />
                  <el-skeleton-item variant="text" style="width: 84px; height: 20px;" />
                </x-flex>
                <el-skeleton-item variant="text" style="width: 14px; height: 14px;" />
              </div>

              <div class="setting-sk-collapse-row">
                <x-flex align="center" :size="8" :wrap="false">
                  <el-skeleton-item variant="rect" style="width: 18px; height: 18px; border-radius: 4px;" />
                  <el-skeleton-item variant="text" style="width: 84px; height: 20px;" />
                </x-flex>
                <el-skeleton-item variant="text" style="width: 14px; height: 14px;" />
              </div>

              <div class="setting-sk-body">
                <el-skeleton-item variant="h3" class="setting-sk-section-title" />
                <el-skeleton-item variant="circle" class="setting-sk-avatar" />
                <div class="setting-sk-upload">
                  <el-skeleton-item variant="circle" style="width: 44px; height: 44px;" />
                  <el-skeleton-item variant="text" style="width: 188px; height: 16px;" />
                </div>

                <el-skeleton-item variant="h3" class="setting-sk-section-title" />
                <div class="setting-sk-form-grid">
                  <div class="setting-sk-field">
                    <el-skeleton-item variant="text" style="width: 92px; height: 16px;" />
                    <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                  </div>
                  <div class="setting-sk-field">
                    <el-skeleton-item variant="text" style="width: 108px; height: 16px;" />
                    <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                  </div>
                  <div class="setting-sk-field">
                    <el-skeleton-item variant="text" style="width: 48px; height: 16px;" />
                    <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                  </div>
                  <div class="setting-sk-field">
                    <el-skeleton-item variant="text" style="width: 48px; height: 16px;" />
                    <x-flex align="center" :size="12">
                      <el-skeleton-item variant="rect" style="width: 68px; height: 32px; border-radius: 4px;" />
                      <el-skeleton-item variant="rect" style="width: 68px; height: 32px; border-radius: 4px;" />
                      <el-skeleton-item variant="rect" style="width: 78px; height: 32px; border-radius: 4px;" />
                    </x-flex>
                  </div>
                </div>

                <div class="setting-sk-signature">
                  <el-skeleton-item variant="text" style="width: 64px; height: 16px;" />
                  <div class="setting-sk-editor">
                    <div class="setting-sk-editor-bar">
                      <el-skeleton-item v-for="idx in 8" :key="idx" variant="rect" style="width: 28px; height: 22px; border-radius: 4px;" />
                    </div>
                    <div class="setting-sk-editor-content">
                      <el-skeleton-item variant="text" style="width: 54%; height: 16px;" />
                      <el-skeleton-item variant="text" style="width: 82%; height: 16px;" />
                      <el-skeleton-item variant="text" style="width: 68%; height: 16px;" />
                    </div>
                  </div>
                </div>

                <div class="setting-sk-save">
                  <el-skeleton-item variant="button" style="width: 76px; height: 40px; border-radius: 4px;" />
                </div>
              </div>
            </div>
          </template>
        </el-skeleton>
        <div v-else class="ym-skeleton-hold setting-sk-hold" aria-hidden="true" />
      </template>
    </el-card>
  </div>  
  
</template>
<script lang="ts" setup>
import { ref } from 'vue';
import Account from './child/account.vue';
import UserInfo from './child/userInfo.vue';
import { useUserStore } from '@/stores/user';
import { useDelayedLoading } from '@/hooks/async/useDelayedLoading';

const userStore=useUserStore();
const activeName = ref<string>('UserInfo');
const showSkeleton = useDelayedLoading(() => !userStore.user);
</script>
<style scoped>
.icon{
  margin-right: 5px;
}
@media screen and (min-width: 1200px) {
  .box-card {
    margin-left: 10%;
    margin-right: 10%;
  }
}
:deep(.el-collapse-item__header)  {
  border-radius: 4px;
  font-size: 18px;
  color: var(--ym-link);
}

.setting-sk-hold {
  min-height: 1120px;
}

.setting-sk-collapse-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 48px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.setting-sk-body {
  padding-bottom: 24px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.setting-sk-section-title {
  display: block;
  width: 96px;
  height: 26px;
  margin: 18px auto 20px;
}

.setting-sk-avatar {
  display: block;
  width: 150px;
  height: 150px;
  margin: 0 auto 10px;
}

.setting-sk-upload {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  width: 320px;
  max-width: 100%;
  height: 152px;
  margin: 0 auto;
  border: 1px dashed var(--el-border-color);
  border-radius: 6px;
  background-color: var(--el-fill-color-blank);
}

.setting-sk-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px 48px;
  padding: 0 4%;
}

.setting-sk-field {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.setting-sk-signature {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 18px;
}

.setting-sk-editor {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  overflow: hidden;
}

.setting-sk-editor-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  background-color: var(--el-fill-color-lighter);
}

.setting-sk-editor-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
  height: 360px;
  padding: 16px;
  box-sizing: border-box;
}

.setting-sk-save {
  display: flex;
  justify-content: center;
  margin-top: 15px;
}

@media screen and (max-width: 768px) {
  .setting-sk-form-grid {
    grid-template-columns: 1fr;
    padding: 0;
  }
}
</style>
