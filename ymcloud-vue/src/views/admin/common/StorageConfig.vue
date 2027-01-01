<template>
  <x-flex class="admin-list-page storage-config-management" vertical :size="16">
    <el-card class="filter-card">
      <template #header>
        <el-text tag="b" type="primary" size="large">筛选条件</el-text>
      </template>
      <el-form
        class="filter-form"
        label-width="auto"
        :model="queryParams"
        @submit.prevent="handleQuery"
      >
        <x-flex align="center" :size="[20, 12]">
          <el-form-item label="配置标识">
            <el-input v-model="queryParams.configKey" maxlength="64" placeholder="例如 silo" clearable />
          </el-form-item>
          <el-form-item label="存储桶">
            <el-input v-model="queryParams.bucketName" placeholder="例如 ymcloud" clearable />
          </el-form-item>
          <el-form-item label="状态">
            <el-select
              v-model="queryParams.status"
              class="filter-select"
              placeholder="全部"
              clearable
            >
              <el-option label="当前默认" value="Y" />
              <el-option label="备用" value="N" />
            </el-select>
          </el-form-item>
          <x-flex class="filter-actions" :size="8" :wrap="false">
            <el-button type="primary" icon="Search" native-type="submit">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          </x-flex>
        </x-flex>
      </el-form>
    </el-card>

    <el-card class="list-card">
      <template #header>
        <x-flex align="center" justify="space-between">
          <el-text tag="b" type="primary" size="large">存储配置</el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-button
              type="primary"
              plain
              icon="Plus"
              :disabled="buttonLoading"
              @click="handleAdd"
            >
              新增配置
            </el-button>
            <el-tooltip content="刷新" placement="top">
              <el-button circle icon="Refresh" :disabled="loading || buttonLoading" @click="getList">
                刷新
              </el-button>
            </el-tooltip>
          </x-flex>
        </x-flex>
      </template>

      <el-table
        v-loading="loading || (buttonLoading && !dialog.visible)"
        :data="configs"
        height="100%"
        row-key="id"
      >
        <el-table-column label="配置标识" prop="configKey" min-width="128" show-overflow-tooltip />
        <el-table-column label="连接地址" min-width="240" show-overflow-tooltip>
          <template #default="{ row }">{{ row.isHttps === 'Y' ? 'https' : 'http' }}://{{ row.endpoint }}</template>
        </el-table-column>
        <el-table-column label="存储桶" prop="bucketName" min-width="150" show-overflow-tooltip />
        <el-table-column label="地域" prop="region" min-width="116" show-overflow-tooltip />
        <el-table-column label="状态" width="104" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'Y' ? 'success' : 'info'" effect="dark">
              {{ row.status === 'Y' ? '当前默认' : '备用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备注" prop="remark" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" fixed="right" width="128" align="center">
          <template #default="{ row }">
            <x-flex class="row-actions" :wrap="false" :size="8" justify="center">
              <el-tooltip content="修改" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Edit"
                  :disabled="buttonLoading"
                  @click="handleEdit(row)"
                >
                  修改
                </el-button>
              </el-tooltip>
              <el-tooltip
                :content="row.credentialConfigured ? '设为默认' : '请先填写访问密钥'"
                placement="top"
              >
                <span>
                  <el-button
                    link
                    type="primary"
                    icon="Check"
                    :disabled="!canSetDefault(row) || buttonLoading"
                    @click="handleActivate(row)"
                  >
                    设为默认
                  </el-button>
                </span>
              </el-tooltip>
              <el-tooltip content="删除" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Delete"
                  :disabled="buttonLoading || loading"
                  @click="handleDelete(row)"
                >
                  删除
                </el-button>
              </el-tooltip>
            </x-flex>
          </template>
        </el-table-column>
      </el-table>

      <template #footer>
        <el-pagination
          v-model:current-page="queryParams.pageNo"
          v-model:page-size="queryParams.pageSize"
          class="pagination"
          :total="total"
          :page-sizes="[15, 25, 50]"
          :pager-count="5"
          background
          layout="total, sizes, prev, pager, next"
          @current-change="getList"
          @size-change="handleQuery"
        />
      </template>
    </el-card>

    <el-dialog
      v-model="dialog.visible"
      class="storage-config-dialog"
      :title="dialog.title"
      width="min(720px, calc(100vw - 32px))"
      align-center
      :close-on-click-modal="false"
      :close-on-press-escape="!buttonLoading"
      :show-close="!buttonLoading"
      destroy-on-close
      append-to-body
      @closed="clearCredentials"
    >
      <el-form
        ref="formRef"
        class="storage-config-form"
        label-width="100px"
        :model="form"
        :rules="rules"
        :disabled="buttonLoading"
      >
        <el-alert
          v-if="locatorReadOnly"
          class="storage-alert"
          title="已有文件引用，存储位置已锁定"
          type="info"
          :closable="false"
          show-icon
        />
        <el-form-item label="配置标识" prop="configKey">
          <el-input v-model="form.configKey" maxlength="64" :disabled="locatorReadOnly" placeholder="例如 silo" />
        </el-form-item>
        <el-form-item label="存储驱动" prop="driverType">
          <el-select v-model="form.driverType" :disabled="locatorReadOnly" style="width: 100%">
            <el-option label="S3 兼容协议" value="S3" />
          </el-select>
        </el-form-item>
        <el-form-item label="连接地址" prop="endpoint">
          <el-input v-model="form.endpoint" :disabled="locatorReadOnly" placeholder="主机名或主机名:端口">
            <template #prefix>{{ form.isHttps === 'Y' ? 'https://' : 'http://' }}</template>
          </el-input>
        </el-form-item>
        <el-form-item label="自定义域名">
          <el-input v-model="form.domain" maxlength="255" placeholder="例如 cdn.example.com">
            <template #prefix>{{ form.isHttps === 'Y' ? 'https://' : 'http://' }}</template>
          </el-input>
        </el-form-item>
        <el-form-item
          label="Access Key"
          prop="accessKey"
          :rules="{ required: !editingConfig?.credentialConfigured, message: '请输入 Access Key', trigger: 'blur' }"
        >
          <el-input
            v-model="form.accessKey"
            type="password"
            show-password
            autocomplete="new-password"
            :placeholder="editingConfig?.credentialConfigured ? '已配置，留空保留' : '请输入 Access Key'"
          />
        </el-form-item>
        <el-form-item
          label="Secret Key"
          prop="secretKey"
          :rules="{ required: !editingConfig?.credentialConfigured, message: '请输入 Secret Key', trigger: 'blur' }"
        >
          <el-input
            v-model="form.secretKey"
            type="password"
            show-password
            autocomplete="new-password"
            :placeholder="editingConfig?.credentialConfigured ? '已配置，留空保留' : '请输入 Secret Key'"
          />
        </el-form-item>
        <el-form-item label="存储桶" prop="bucketName">
          <el-input v-model="form.bucketName" :disabled="locatorReadOnly" placeholder="例如 ymcloud" />
        </el-form-item>
        <el-form-item label="对象键前缀">
          <el-input v-model="form.prefix" maxlength="255" />
        </el-form-item>
        <el-form-item label="使用 HTTPS">
          <el-radio-group v-model="form.isHttps" :disabled="locatorReadOnly">
            <el-radio value="Y">是</el-radio>
            <el-radio value="N">否</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="Path-Style">
          <el-radio-group v-model="form.pathStyle" :disabled="locatorReadOnly">
            <el-radio :value="true">是</el-radio>
            <el-radio :value="false">否</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="地域" prop="region">
          <el-input v-model="form.region" maxlength="64" placeholder="例如 us-east-1" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="buttonLoading" @click="closeDialog">取消</el-button>
        <el-button type="primary" :loading="buttonLoading" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </x-flex>
</template>

<script setup lang="ts">
//import
import { useAsyncChange } from '@/hooks/async/useAsyncChange';
import modal from '@/plugins/modal';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { computed, onMounted, ref } from 'vue';
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import {
  activateStorageConfig,
  addStorageConfig,
  deleteStorageConfig,
  getStorageConfigs,
  getStorageConfig,
  updateStorageConfig,
} from '@/api/storage';
import type { StorageConfigDTO, StorageConfigVO } from '@/types/storage';

//data
const configs = ref<StorageConfigVO[]>([]);
const { loading, withLoading } = useLoading();
const total = ref(0);
const queryParams = ref({
  pageNo: 1,
  pageSize: 15,
  configKey: '',
  bucketName: '',
  status: '',
});
const { pending: buttonLoading, beforeChange: runAction } = useAsyncChange();
const editingConfig = ref<StorageConfigVO | null>(null);
const formRef = ref<FormInstance>();
const initialFormData: StorageConfigDTO = {
  configKey: '',
  driverType: 'S3',
  endpoint: '',
  isHttps: 'Y',
  pathStyle: true,
  region: 'us-east-1',
  bucketName: '',
  prefix: null,
  domain: null,
  accessKey: '',
  secretKey: '',
  remark: '',
};
const form = ref<StorageConfigDTO>({ ...initialFormData });
const { dialog, openDialog, showDialog, closeDialog } = useFormDialog(form, formRef, initialFormData);
const locatorReadOnly = computed(() => !!editingConfig.value?.referenced);
const rules: FormRules<StorageConfigDTO> = {
  configKey: [
    { required: true, message: '请输入配置标识', trigger: 'blur' },
  ],
  endpoint: [{ required: true, whitespace: true, message: '请输入连接地址', trigger: 'blur' }],
  bucketName: [{ required: true, whitespace: true, message: '请输入存储桶', trigger: 'blur' }],
};

//methods
const canSetDefault = (row: StorageConfigVO) => row.status !== 'Y' && row.credentialConfigured;

const getList = () => withLoading(async () => {
  try {
    const response = await getStorageConfigs(queryParams.value);
    configs.value = response.data.data.records;
    total.value = response.data.data.total;
  } catch {
    // 请求层已提示查询失败，保留当前列表
  }
});

const handleQuery = () => {
  queryParams.value.pageNo = 1;
  return getList();
};

const resetQuery = () => {
  queryParams.value = {
    pageNo: 1,
    pageSize: 15,
    configKey: '',
    bucketName: '',
    status: '',
  };
  return getList();
};

const clearCredentials = () => {
  form.value.accessKey = '';
  form.value.secretKey = '';
};

const handleAdd = () => {
  if (buttonLoading.value) {
    return;
  }
  editingConfig.value = null;
  openDialog('新增存储配置');
};

const handleEdit = (row: StorageConfigVO) => runAction(async () => {
  const { data } = await getStorageConfig(row.id);
  const config = data.data;
  editingConfig.value = config;
  form.value = {
    id: config.id,
    configKey: config.configKey,
    driverType: config.driverType || 'S3',
    endpoint: config.endpoint,
    isHttps: config.isHttps,
    pathStyle: config.pathStyle ?? true,
    region: config.region,
    bucketName: config.bucketName,
    prefix: config.prefix,
    domain: config.domain,
    accessKey: '',
    secretKey: '',
    remark: config.remark || '',
  };
  showDialog('修改存储配置');
});

const handleSave = () => runAction(async () => {
  const valid = await formRef.value?.validate();
  if (!valid) {
    return;
  }
  const accessKey = form.value.accessKey?.trim() || '';
  const secretKey = form.value.secretKey || '';
  if ((!accessKey || !secretKey) && (!editingConfig.value?.credentialConfigured || accessKey || secretKey)) {
    ElMessage.warning('请同时填写 Access Key 和 Secret Key');
    return;
  }
  const data: StorageConfigDTO = {
    ...form.value,
    configKey: form.value.configKey.trim(),
    endpoint: form.value.endpoint.trim(),
    region: form.value.region?.trim() || '',
    bucketName: form.value.bucketName.trim(),
    accessKey: accessKey || undefined,
    secretKey: secretKey || undefined,
  };
  if (editingConfig.value) {
    await updateStorageConfig(data);
  } else {
    await addStorageConfig(data);
  }
  clearCredentials();
  ElMessage.success('存储配置已保存');
  closeDialog();
  await getList();
});

const handleActivate = (row: StorageConfigVO) => runAction(async () => {
  if (!canSetDefault(row)) {
    return;
  }
  await modal.confirm(
    `启用“${row.configKey}”作为新上传的默认存储？已有文件继续使用原配置。`,
    '设为默认存储',
  );
  await activateStorageConfig(row.id);
  ElMessage.success('默认存储已切换');
  await getList();
});

const handleDelete = (row: StorageConfigVO) => runAction(async () => {
  await modal.confirm(`是否删除未使用的存储配置“${row.configKey}”？`, '删除确认', '删除');
  await deleteStorageConfig(row.id);
  if (configs.value.length === 1 && queryParams.value.pageNo > 1) {
    queryParams.value.pageNo--;
  }
  ElMessage.success('配置已删除');
  await getList();
});

onMounted(getList);
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.storage-alert {
  margin-bottom: 16px;
}

.storage-config-form :deep(.el-form-item:last-child) {
  margin-bottom: 0;
}

:global(.storage-config-dialog) {
  display: flex;
  flex-direction: column;
  max-height: calc(100dvh - 32px);
  margin: 0;
}

:global(.storage-config-dialog .el-dialog__body) {
  overflow-y: auto;
  padding: 12px 4px;
}

:global(.storage-config-dialog .el-dialog__footer) {
  border-top: 1px solid var(--el-border-color-lighter);
}

@media (max-width: 600px) {
  .storage-config-form :deep(.el-radio) {
    margin-right: 12px;
  }
}
</style>
