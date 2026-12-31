<template>
  <x-flex class="admin-list-page announcement-management" vertical :size="16">
    <el-card class="filter-card">
      <template #header>
        <el-text tag="b" type="primary" size="large">筛选条件</el-text>
      </template>
      <el-form
        ref="queryFormRef"
        class="filter-form"
        label-width="auto"
        :model="queryParams"
        @submit.prevent="handleQuery"
      >
        <x-flex align="center" :size="[20, 12]">
          <el-form-item label="公告标题" prop="title">
            <el-input v-model="queryParams.title" placeholder="请输入公告标题" clearable />
          </el-form-item>
          <el-form-item label="置顶" prop="pinned">
            <el-select
              v-model="queryParams.pinned"
              class="filter-select"
              placeholder="全部"
              clearable
              :value-on-clear="null"
            >
              <el-option label="已置顶" :value="true" />
              <el-option label="未置顶" :value="false" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select
              v-model="queryParams.status"
              class="filter-select"
              placeholder="全部"
              clearable
              :value-on-clear="null"
            >
              <el-option label="可见" :value="true" />
              <el-option label="隐藏" :value="false" />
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
          <el-text tag="b" type="primary" size="large">公告列表</el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-button
              type="primary"
              plain
              icon="Plus"
              :disabled="buttonLoading"
              @click="handleAdd"
            >
              新增公告
            </el-button>
            <el-button
              type="danger"
              plain
              icon="Delete"
              :disabled="multiple || loading || buttonLoading"
              @click="handleDelete()"
            >
              删除
            </el-button>
            <el-tooltip content="刷新" placement="top">
              <el-button circle icon="Refresh" :disabled="loading" @click="getList">刷新</el-button>
            </el-tooltip>
          </x-flex>
        </x-flex>
      </template>

      <el-table
        v-loading="loading"
        :data="announcementList"
        height="100%"
        row-key="id"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="48" align="center" />
        <el-table-column label="ID" prop="id" width="80" align="center" />
        <el-table-column label="标题" prop="title" min-width="220" show-overflow-tooltip />
        <el-table-column label="权重" prop="priority" width="84" align="center" />
        <el-table-column label="置顶" width="84" align="center">
          <template #default="{ row }">
            <AsyncSwitch
              v-model="row.pinned"
              :before-change="() => handleAnnouncementChange(row, 'pinned')"
            />
          </template>
        </el-table-column>
        <el-table-column label="状态" width="84" align="center">
          <template #default="{ row }">
            <AsyncSwitch
              v-model="row.status"
              :before-change="() => handleAnnouncementChange(row, 'status')"
            />
          </template>
        </el-table-column>
        <el-table-column label="发布人" prop="authorUsername" min-width="116" show-overflow-tooltip />
        <el-table-column label="创建时间" prop="createdTime" min-width="172" show-overflow-tooltip />
        <el-table-column label="更新时间" prop="updatedTime" min-width="172" show-overflow-tooltip />
        <el-table-column label="操作" fixed="right" width="96" align="center">
          <template #default="{ row }">
            <x-flex class="row-actions" :wrap="false" :size="8" justify="center">
              <el-tooltip content="编辑" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Edit"
                  :disabled="buttonLoading"
                  @click="handleUpdate(row)"
                >
                  编辑
                </el-button>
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
      :title="dialog.title"
      width="min(1100px, calc(100vw - 32px))"
      align-center
      :close-on-click-modal="false"
      :close-on-press-escape="!buttonLoading"
      :show-close="!buttonLoading"
      :before-close="handleClose"
      destroy-on-close
      append-to-body
    >
      <el-form
        ref="announcementFormRef"
        label-position="top"
        :disabled="buttonLoading"
        :model="announcementForm"
        :rules="announcementRules"
      >
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="announcementForm.title" placeholder="请输入公告标题" maxlength="100" show-word-limit />
        </el-form-item>
        <x-flex align="center" :size="24">
          <el-form-item label="公告权重" prop="priority">
            <el-input-number v-model="announcementForm.priority" :min="0" :max="999" />
          </el-form-item>
          <el-form-item label="置顶" prop="pinned">
            <el-switch v-model="announcementForm.pinned" />
          </el-form-item>
          <el-form-item label="可见" prop="status">
            <el-switch v-model="announcementForm.status" />
          </el-form-item>
        </x-flex>
        <el-form-item label="公告内容" prop="content">
          <div class="editor-wrapper">
            <MarkdownEidt
              ref="contentEditorRef"
              :key="`content-${currentAnnouncementId}`"
              v-model:content="announcementForm.content"
              image-purpose="announcement"
              :biz-id="currentAnnouncementId || undefined"
              :disabled="buttonLoading"
              @image-uploaded="onImageUploaded"
            />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="buttonLoading" @click="handleClose">取消</el-button>
        <el-button type="primary" :loading="buttonLoading" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </x-flex>
</template>

<script lang="ts" setup>
//import
import modal from '@/plugins/modal';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import { useLoading } from '@/hooks/async/useLoading';
import { referencedImageIds } from '@/hooks/useFileImages';
import AsyncSwitch from '@/components/common/AsyncSwitch.vue';
import { useAsyncChange } from '@/hooks/async/useAsyncChange';
import { ref, onMounted, reactive, nextTick, defineAsyncComponent } from 'vue';
import { ElMessage, type FormInstance } from 'element-plus';
import type { AdminAnnouncementPageQuery, Announcement, AnnouncementDTO } from '@/types/announcement';
import {
  getAdminAnnouncementList,
  getAdminAnnouncementById,
  addAnnouncement,
  updateAnnouncement,
  deleteAnnouncementByIds,
  updateAnnouncementStatus,
  updateAnnouncementPinned,
} from '@/api/announcement';

const MarkdownEidt = defineAsyncComponent(
  () => import('@/components/common/markdown/MarkdownEidt.vue'),
);

//data
const announcementList = ref<Announcement[]>([]);
const { ids: announcementIds, multiple, handleSelectionChange } = useTableSelection((row: Announcement) => row.id);
const total = ref(0);
const { loading, withLoading } = useLoading();
const { pending: buttonLoading, beforeChange: runAction } = useAsyncChange();
const { dialog, openDialog, closeDialog } = useDialogState();
const queryFormRef = ref<FormInstance>();
const announcementFormRef = ref<FormInstance>();
const contentEditorRef = ref<InstanceType<typeof MarkdownEidt>>();
const currentAnnouncementId = ref<number | null>(null);
const queryParams = ref<AdminAnnouncementPageQuery>({
  title: null,
  pinned: null,
  status: null,
  pageNo: 1,
  pageSize: 15,
});
const announcementForm = reactive<AnnouncementDTO>({
  title: '',
  content: '',
  priority: 0,
  pinned: false,
  status: true,
});

const announcementRules = {
  title: [
    { required: true, message: '请输入公告标题', trigger: 'blur' },
    { min: 1, max: 100, message: '标题长度在1到100个字符', trigger: 'blur' },
  ],
  content: [
    { required: true, message: '请输入公告内容', trigger: 'blur' },
    { max: 10000, message: '内容长度不能超过10000个字符', trigger: 'blur' },
  ],
  priority: [
    { required: true, message: '请输入权重', trigger: 'blur' },
    {
      type: 'number',
      min: 0,
      max: 999,
      message: '权重范围在0-999',
      trigger: 'blur',
    },
  ],
};

//methods
function onImageUploaded(id: string) {
  (announcementForm.fileIds ??= []).push(id);
}

const getList = () => withLoading(async () => {
  try {
    const { data } = await getAdminAnnouncementList(queryParams.value);
    announcementList.value = data.data.records;
    total.value = data.data.total;
  } catch {
    // 请求层已提示查询失败，保留当前列表
  }
});

const handleQuery = () => {
  queryParams.value.pageNo = 1;
  return getList();
};

const { resetQuery } = useSearchReset(queryFormRef, queryParams, 15, getList);

const handleAnnouncementChange = async (row: Announcement, field: 'status' | 'pinned') => {
  const nextValue = !row[field];
  const action = field === 'status' ? (nextValue ? '显示' : '隐藏') : (nextValue ? '置顶' : '取消置顶');
  await modal.confirm(`确定要${action}公告 "${row.title}" 吗？`, '状态修改确认');
  const response = field === 'status'
    ? await updateAnnouncementStatus(row.id, nextValue)
    : await updateAnnouncementPinned(row.id, nextValue);
  ElMessage.success(response.data.msg);
};

const handleAdd = () => {
  reset();
  openDialog('新增公告');
};

const handleUpdate = (row: Announcement) => runAction(async () => {
  reset();
  const res = await getAdminAnnouncementById(row.id);
  const data = res.data.data;
  Object.assign(announcementForm, {
    title: data.title,
    content: data.content,
    priority: data.priority,
    pinned: data.pinned,
    status: data.status,
  });
  currentAnnouncementId.value = row.id;
  openDialog('编辑公告');
});

const handleDelete = (row?: Announcement) => runAction(async () => {
  const ids = row ? [row.id] : announcementIds.value;
  if (!ids.length) {
    return false;
  }
  await modal.confirm(`是否确认删除公告编号为 "${ids.join(', ')}" 的数据项？`, '删除确认', '删除');
  const response = await deleteAnnouncementByIds(ids);
  ElMessage.success(response.data.msg);
  await getList();
});

const submitForm = async () => {
  const form = announcementFormRef.value;
  const editor = contentEditorRef.value;
  if (buttonLoading.value || !form || !editor) {
    return;
  }
  await runAction(async () => {
    await form.validate();
    if (!editor.canSaveContent()) {
      return false;
    }
    const data = {
      ...announcementForm,
      fileIds: currentAnnouncementId.value === null
        ? referencedImageIds(announcementForm.fileIds, announcementForm.content)
        : undefined,
    };
    const response = currentAnnouncementId.value === null
      ? await addAnnouncement(data)
      : await updateAnnouncement(currentAnnouncementId.value, data);
    ElMessage.success(response.data.msg);
    closeDialog();
    await getList();
  });
};

const reset = () => {
  Object.assign(announcementForm, {
    fileIds: [],
    title: '',
    content: '',
    priority: 0,
    pinned: false,
    status: true,
  });
  currentAnnouncementId.value = null;
  nextTick(() => {
    announcementFormRef.value?.resetFields();
  });
};

const handleClose = () => {
  if (buttonLoading.value) {
    return;
  }
  reset();
  closeDialog();
};

onMounted(() => {
  getList();
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.editor-wrapper {
  width: 100%;
}
</style>
