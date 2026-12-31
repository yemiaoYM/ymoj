<template>
  <x-flex class="admin-page system-setting-management" vertical :size="16">
    <el-card v-loading="loading">
      <template #header>
        <x-flex align="center" justify="space-between">
          <el-text tag="b" type="primary" size="large">网站设置</el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-tooltip content="刷新" placement="top">
              <el-button circle icon="Refresh" :disabled="saving || loading" @click="onReloadSetting">
                刷新
              </el-button>
            </el-tooltip>
          </x-flex>
        </x-flex>
      </template>

      <el-form
        ref="formRef"
        class="setting-form"
        label-width="120px"
        :model="form"
        :rules="rules"
        :disabled="!loaded || saving"
      >
        <el-form-item label="允许注册" prop="registerEnabled">
          <el-switch v-model="form.registerEnabled" aria-label="允许注册" />
        </el-form-item>
        <el-divider content-position="left">首页备案栏</el-divider>
        <el-form-item label="显示备案栏" prop="filingEnabled">
          <el-switch v-model="form.filingEnabled" aria-label="显示备案栏" />
        </el-form-item>
        <el-form-item label="ICP 备案号" prop="icpFilingNumber">
          <el-input
            v-model.trim="form.icpFilingNumber"
            placeholder="填写完整备案号"
            maxlength="100"
            clearable
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="公安备案号" prop="policeFilingNumber">
          <el-input
            v-model.trim="form.policeFilingNumber"
            placeholder="填写完整公安备案号"
            maxlength="100"
            clearable
            show-word-limit
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <x-flex class="form-actions" :size="8">
          <el-button
            type="primary"
            :loading="saving"
            :disabled="!loaded"
            @click="onSaveSetting"
          >
            保存
          </el-button>
        </x-flex>
      </template>
    </el-card>
  </x-flex>
</template>

<script setup lang="ts">
//import
import { onBeforeUnmount, onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { getAdminSystemSetting, updateSystemSetting } from '@/api/system';
import type { SystemSettingDTO } from '@/types/system';
import { useAsyncChange } from '@/hooks/async/useAsyncChange';

//data
const loading = ref(false);
const { pending: saving, beforeChange: saveSetting } = useAsyncChange();
const loaded = ref(false);
const formRef = ref<FormInstance>();
const form = ref<SystemSettingDTO>({
  registerEnabled: true,
  filingEnabled: false,
  icpFilingNumber: '',
  policeFilingNumber: '',
});
let disposed = false;
const rules: FormRules<SystemSettingDTO> = {
  filingEnabled: [{
    validator: (_rule, _value, callback) => {
      const missing = form.value.filingEnabled
        && !form.value.icpFilingNumber.trim()
        && !form.value.policeFilingNumber.trim();
      callback(missing ? new Error('开启备案栏时请至少填写一项备案号') : undefined);
    },
  }],
  icpFilingNumber: [{ max: 100, message: 'ICP备案号不能超过100个字符', trigger: 'blur' }],
  policeFilingNumber: [
    { max: 100, message: '公安备案号不能超过100个字符', trigger: 'blur' },
    { pattern: /^(?:\s*|[^0-9]*[0-9]+[^0-9]*)$/, message: '公安备案号应包含一段连续的数字编号', trigger: 'blur' },
  ],
};

//methods
const handleLoadSystemSetting = async () => {
  if (loading.value || saving.value) {
    return;
  }
  loading.value = true;
  loaded.value = false;
  try {
    const res = await getAdminSystemSetting();
    if (disposed) {
      return;
    }
    form.value = res.data.data;
    loaded.value = true;
    formRef.value?.clearValidate();
  } catch {
    if (!disposed) {
      loaded.value = false;
    }
  } finally {
    if (!disposed) {
      loading.value = false;
    }
  }
};

const onReloadSetting = () => handleLoadSystemSetting();

const onSaveSetting = async () => {
  const formInstance = formRef.value;
  if (!formInstance || !loaded.value || saving.value) {
    return;
  }
  const saved = await saveSetting(async () => {
    await formInstance.validate();
    if (disposed) {
      return false;
    }
    await updateSystemSetting({ ...form.value });
  });
  if (saved) {
    ElMessage.success('保存成功');
  }
};

onMounted(() => {
  handleLoadSystemSetting();
});

onBeforeUnmount(() => {
  disposed = true;
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.setting-form {
  max-width: 640px;
}

.setting-form :deep(.el-form-item:last-child) {
  margin-bottom: 0;
}

html.dark .system-setting-management :deep(.el-divider__text) {
  background-color: var(--el-card-bg-color);
}
</style>
