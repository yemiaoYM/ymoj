<template>
  <x-flex class="admin-list-page file-management" vertical :size="16">
    <el-card class="filter-card">
      <template #header>
        <el-text tag="b" type="primary" size="large">筛选条件</el-text>
      </template>
      <el-form class="filter-form" :model="queryParams" label-width="auto" @submit.prevent="handleQuery">
        <x-flex align="center" :size="[20, 12]">
          <el-form-item label="原名">
            <el-input v-model="queryParams.fileName" maxlength="255" placeholder="请输入原文件名" clearable />
          </el-form-item>
          <el-form-item label="业务类型">
            <el-select
              v-model="queryParams.bizType"
              placeholder="全部"
              clearable
              class="filter-select"
            >
              <el-option
                v-for="item in FILE_BIZ_TYPES"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="存储配置">
            <el-input v-model="queryParams.storageKey" maxlength="64" placeholder="例如 silo" clearable />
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
          <el-text tag="b" type="primary" size="large">文件列表</el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-button type="primary" plain icon="Upload" :disabled="pending" @click="handleUpload">
              上传文件
            </el-button>
            <el-button
              type="danger"
              plain
              icon="Delete"
              :disabled="!ids.length || loading || pending"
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
        :data="fileList"
        height="100%"
        row-key="id"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="48" align="center" :selectable="isDeletable" />
        <el-table-column label="ID" prop="id" min-width="188" show-overflow-tooltip />
        <el-table-column label="文件名" prop="fileName" min-width="220" show-overflow-tooltip />
        <el-table-column label="原名" prop="originalName" min-width="180" show-overflow-tooltip />
        <el-table-column label="文件后缀" min-width="92" align="center">
          <template #default="{ row }">{{ row.fileSuffix || '—' }}</template>
        </el-table-column>
        <el-table-column label="大小" min-width="104" align="right">
          <template #default="{ row }">{{ formatBytes(row.fileSize) }}</template>
        </el-table-column>
        <el-table-column label="业务类型" min-width="102" align="center">
          <template #default="{ row }: { row: StorageFileVO }">
            <el-tag
              v-if="businessTypesByCode[row.bizType]"
              :type="businessTypesByCode[row.bizType].type"
              effect="dark"
            >
              {{ businessTypesByCode[row.bizType].label }}
            </el-tag>
            <span v-else>{{ row.bizType ?? '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="业务 ID" min-width="116" show-overflow-tooltip>
          <template #default="{ row }">{{ row.bizId ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="存储配置" prop="service" min-width="104" show-overflow-tooltip />
        <el-table-column label="创建者" prop="createdBy" min-width="88" show-overflow-tooltip />
        <el-table-column label="上传时间" prop="createdTime" min-width="184" show-overflow-tooltip />
        <el-table-column label="操作" fixed="right" width="156" align="center">
          <template #default="{ row }">
            <x-flex class="row-actions" :wrap="false" :size="8" justify="center">
              <el-tooltip v-if="isImageFile(row)" content="预览" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="View"
                  :loading="previewingId === row.id"
                  :disabled="pending"
                  @click="handlePreview(row)"
                >
                  预览
                </el-button>
              </el-tooltip>
              <el-tooltip content="下载" placement="top">
                <el-button
                  v-if="row.bizType === FILE_BIZ_TYPES.GENERAL.value"
                  tag="a"
                  :href="`/api/files/download/${row.id}`"
                  :download="row.originalName"
                  link
                  type="primary"
                  icon="Download"
                >
                  下载
                </el-button>
                <el-button
                  v-else
                  link
                  type="primary"
                  icon="Download"
                  :disabled="pending"
                  @click="handleDownload(row)"
                >
                  下载
                </el-button>
              </el-tooltip>
              <el-tooltip v-if="row.bizType === FILE_BIZ_TYPES.GENERAL.value" content="复制网址" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="CopyDocument"
                  @click="handleCopyUrl(row)"
                >
                  复制网址
                </el-button>
              </el-tooltip>
              <el-tooltip v-if="isDeletable(row)" content="删除" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Delete"
                  :disabled="pending || loading"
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
          v-model:current-page="queryParams.pageNum"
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
      v-model="uploadVisible"
      title="上传通用文件"
      width="min(560px, calc(100vw - 32px))"
      :close-on-click-modal="false"
      :close-on-press-escape="!uploading"
      :show-close="!uploading"
      destroy-on-close
      append-to-body
    >
      <el-form class="upload-form" label-width="80px" :disabled="uploading">
        <el-form-item label="选择文件">
          <el-upload
            v-model:file-list="uploadFiles"
            class="file-uploader"
            :auto-upload="false"
            :limit="1"
            :disabled="uploading"
            :on-exceed="handleUploadExceed"
          >
            <el-button icon="Upload">选择文件</el-button>
            <template #tip><div class="form-tip">单个文件最大 512 MiB，支持秒传与断点续传</div></template>
          </el-upload>
        </el-form-item>
        <el-form-item v-if="uploading || uploadStageLabel" label="上传进度">
          <x-flex vertical style="width: 100%" :size="6">
            <el-progress :percentage="uploadProgress" style="width: 100%" />
            <el-text v-if="uploadStageLabel" type="info" size="small">{{ uploadStageLabel }}</el-text>
          </x-flex>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button v-if="uploading" @click="pauseUpload">暂停</el-button>
        <el-button v-else @click="uploadVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="uploading"
          :disabled="uploading || !uploadFiles.length"
          @click="submitUpload"
        >
          {{ uploadPaused ? '继续上传' : '开始上传' }}
        </el-button>
      </template>
    </el-dialog>
    <el-image-viewer
      v-if="previewVisible && previewUrl"
      :url-list="[previewUrl]"
      teleported
      hide-on-click-modal
      @close="closePreview"
    />
  </x-flex>
</template>

<script setup lang="ts">
//import
import axios from 'axios';
import modal from '@/plugins/modal';
import { onBeforeUnmount, onMounted, ref } from 'vue';
import { ElMessage, type UploadUserFile } from 'element-plus';
import { formatBytes } from '@/utils/utils';
import { uploadFileWithResume } from '@/utils/chunkUpload';
import useClipboard from 'vue-clipboard3';
import { useAsyncChange } from '@/hooks/async/useAsyncChange';
import { useLoading } from '@/hooks/async/useLoading';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import {
  completeAdminFileUpload,
  deleteAdminFiles,
  downloadAdminFile,
  downloadFileImage,
  getAdminFiles,
  initAdminFileUpload,
  uploadAdminFile,
  uploadAdminFilePart,
} from '@/api/storage';
import { FILE_BIZ_TYPES } from '@/constants/file';
import type { FilePageQuery, StorageFileVO } from '@/types/storage';

//data
const MAX_UPLOAD_BYTES = 512 * 1024 * 1024;
const IMAGE_MIME_BY_SUFFIX: Record<string, string> = {
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.gif': 'image/gif',
  '.bmp': 'image/bmp',
  '.avif': 'image/avif',
};
const PREVIEWABLE_IMAGE_MIMES = new Set(Object.values(IMAGE_MIME_BY_SUFFIX));

const { toClipboard } = useClipboard();
const queryParams = ref<FilePageQuery>({
  pageNum: 1,
  pageSize: 15,
  fileName: null,
  bizType: null,
  storageKey: null,
});
const fileList = ref<StorageFileVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading();
const { ids, handleSelectionChange } = useTableSelection((file: StorageFileVO) => file.id);
const { pending, beforeChange: runAction } = useAsyncChange();
const uploadVisible = ref(false);
const uploadFiles = ref<UploadUserFile[]>([]);
const uploading = ref(false);
const uploadPaused = ref(false);
const uploadProgress = ref(0);
const uploadStageLabel = ref('');
let uploadController: AbortController | null = null;
const previewVisible = ref(false);
const previewUrl = ref('');
const previewingId = ref<string | number | null>(null);
let previewController: AbortController | null = null;
const businessTypesByCode = Object.fromEntries(
  Object.values(FILE_BIZ_TYPES).map(item => [item.value, item]),
);

//methods
const isDeletable = (row: StorageFileVO) => (
  row.bizType === FILE_BIZ_TYPES.GENERAL.value && (row.bizId === null || row.bizId === 0 || row.bizId === '0')
);

const getList = () => withLoading(async () => {
  try {
    const response = await getAdminFiles(queryParams.value);
    fileList.value = response.data.data.records;
    total.value = response.data.data.total;
  } catch {
    // 请求层已提示查询失败，保留当前列表
  }
});

const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryParams.value = { pageNum: 1, pageSize: 15 };
  getList();
};

/**
 * 解析可安全预览的栅格图片 MIME 类型，非图片或高风险格式返回空
 * @param row 文件列表项
 * @returns 可预览的图片 MIME 类型，不可预览时返回 null
 */
const resolveImageMime = (row: StorageFileVO): string | null => {
  const mime = row.fileType?.split(';')[0]?.trim().toLowerCase();
  if (mime && PREVIEWABLE_IMAGE_MIMES.has(mime)) {
    return mime;
  }
  const suffix = row.fileSuffix?.trim().toLowerCase();
  return suffix ? IMAGE_MIME_BY_SUFFIX[suffix] ?? null : null;
};

/**
 * 判断文件是否允许站内图片预览，其余文件仅支持下载查看
 * @param row 文件列表项
 * @returns 是否为可预览图片
 */
const isImageFile = (row: StorageFileVO): boolean => resolveImageMime(row) !== null;

/**
 * 验证对象地址可被浏览器正常解码为图片，避免伪装后缀文件弹出破图
 * @param url 临时对象 URL
 * @returns 解码成功返回 true
 */
const verifyImageLoad = (url: string) => new Promise<boolean>((resolve) => {
  const img = new Image();
  img.onload = () => resolve(true);
  img.onerror = () => resolve(false);
  img.src = url;
});

/**
 * 关闭预览并释放临时对象地址，同时取消未完成的图片拉取请求
 */
const closePreview = () => {
  previewController?.abort();
  previewController = null;
  previewingId.value = null;
  previewVisible.value = false;
  if (previewUrl.value) {
    window.URL.revokeObjectURL(previewUrl.value);
    previewUrl.value = '';
  }
};

/**
 * 携带当前登录态拉取图片并弹出灯箱预览，兼容私有业务图片与通用流类型图片
 * @param row 目标图片文件
 */
const handlePreview = async (row: StorageFileVO) => {
  const fallbackMime = resolveImageMime(row);
  if (!fallbackMime) {
    return;
  }
  closePreview();
  const controller = new AbortController();
  previewController = controller;
  previewingId.value = row.id;
  try {
    const response = await downloadFileImage(`/files/${row.id}`, undefined, controller.signal);
    if (controller.signal.aborted) {
      return;
    }
    const rawBlob = response.data;
    const blob = PREVIEWABLE_IMAGE_MIMES.has(rawBlob.type.toLowerCase())
      ? rawBlob
      : new Blob([rawBlob], { type: fallbackMime });
    const objectUrl = window.URL.createObjectURL(blob);
    const valid = await verifyImageLoad(objectUrl);
    if (controller.signal.aborted) {
      window.URL.revokeObjectURL(objectUrl);
      return;
    }
    if (!valid) {
      window.URL.revokeObjectURL(objectUrl);
      ElMessage.error('图片内容无效，无法预览');
      return;
    }
    previewUrl.value = objectUrl;
    previewVisible.value = true;
  } catch (error: unknown) {
    if (axios.isCancel(error) || controller.signal.aborted) {
      return;
    }
    const serverMsg = axios.isAxiosError(error)
      ? (error.response?.data as { msg?: string } | undefined)?.msg
      : (error as { data?: { msg?: string } } | undefined)?.data?.msg;
    ElMessage.error(serverMsg || '图片加载失败');
  } finally {
    if (previewController === controller) {
      previewController = null;
      previewingId.value = null;
    }
  }
};

const handleDownload = (row: StorageFileVO) => runAction(async () => {
  const response = await downloadAdminFile(row.id);
  const blob = response.data;
  if (!response.headers['content-disposition']) {
    ElMessage.error('文件下载失败');
    return;
  }
  const url = window.URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = row.originalName.split(/[\\/]/).pop() || 'download';
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.setTimeout(() => window.URL.revokeObjectURL(url), 1000);
});

const handleCopyUrl = async (row: StorageFileVO) => {
  try {
    const url = new URL(`/api/files/${row.id}`, window.location.origin);
    await toClipboard(url.href);
    ElMessage.success('公开网址已复制');
  } catch {
    ElMessage.error('复制失败，请检查浏览器剪贴板权限');
  }
};

const handleDelete = (row?: StorageFileVO) => runAction(async () => {
  const fileIds = row?.id || ids.value;
  await modal.confirm('是否确认删除选中的" ' + fileIds + ' "文件?', '删除确认', '删除');
  await deleteAdminFiles(fileIds);
  ElMessage.success('删除成功');
  await getList();
});

const handleUpload = () => {
  uploadFiles.value = [];
  uploadProgress.value = 0;
  uploadStageLabel.value = '';
  uploadPaused.value = false;
  uploadVisible.value = true;
};

const handleUploadExceed = () => ElMessage.warning('一次选择一个文件，请移除已选文件后重新选择');

const pauseUpload = () => {
  uploadController?.abort();
  uploadPaused.value = true;
  uploadStageLabel.value = '已暂停，再次点击继续上传将自动续传';
};

const submitUpload = async () => {
  const file = uploadFiles.value[0]?.raw;
  if (!file || uploading.value) {
    return;
  }
  if (file.size > MAX_UPLOAD_BYTES) {
    ElMessage.warning('单个文件不能超过 512 MiB');
    return;
  }
  const controller = new AbortController();
  uploadController = controller;
  uploading.value = true;
  uploadPaused.value = false;
  uploadProgress.value = 0;
  uploadStageLabel.value = '正在校验文件摘要';
  try {
    const result = await uploadFileWithResume(
      file,
      {
        init: (data, signal) => initAdminFileUpload(data, signal),
        uploadDirect: (data, onProgress, signal) => uploadAdminFile(data, onProgress, signal),
        uploadPart: (sessionId, partNumber, data, onProgress, signal) =>
          uploadAdminFilePart(sessionId, partNumber, data, onProgress, signal),
        complete: (sessionId, signal) => completeAdminFileUpload(sessionId, signal),
      },
      progress => {
        uploadProgress.value = progress.percentage;
        if (progress.stage === 'hashing') {
          uploadStageLabel.value = `正在校验摘要 ${progress.percentage}%`;
        } else if (progress.stage === 'uploading') {
          uploadStageLabel.value = progress.resumed
            ? `断点续传中 ${progress.percentage}%`
            : `上传中 ${progress.percentage}%`;
        } else if (progress.stage === 'merging') {
          uploadStageLabel.value = '正在合并并校验文件';
        }
      },
      controller.signal,
    );
    uploadProgress.value = 100;
    ElMessage.success(result.instant ? '文件已秒传' : (result.resumed ? '断点续传完成' : '上传成功'));
    uploadVisible.value = false;
    await getList();
  } catch (error: unknown) {
    if (axios.isCancel(error) || (error instanceof DOMException && error.name === 'AbortError') || controller.signal.aborted) {
      return;
    }
    uploadPaused.value = true;
    uploadStageLabel.value = '上传中断，可点击继续上传恢复进度';
  } finally {
    if (uploadController === controller) {
      uploadController = null;
    }
    uploading.value = false;
  }
};

onMounted(() => {
  getList();
});

onBeforeUnmount(() => {
  uploadController?.abort();
  closePreview();
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.upload-form :deep(.el-form-item__content) {
  min-width: 0;
}

.file-uploader {
  width: 100%;
  max-width: 100%;
  min-width: 0;
}

.file-uploader :deep(.el-upload-list) {
  width: 100%;
  max-width: 100%;
}

.file-uploader :deep(.el-upload-list__item) {
  max-width: 100%;
  overflow: hidden;
}

.file-uploader :deep(.el-upload-list__item-info) {
  width: calc(100% - 30px);
  max-width: calc(100% - 30px);
  min-width: 0;
}

.file-uploader :deep(.el-upload-list__item-name) {
  width: 100%;
  max-width: 100%;
  min-width: 0;
  box-sizing: border-box;
  text-align: left;
}

.file-uploader :deep(.el-upload-list__item-name .el-icon) {
  flex-shrink: 0;
}

.file-uploader :deep(.el-upload-list__item-file-name) {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.form-tip {
  width: 100%;
  margin-top: 6px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
  line-height: 22px;
}
</style>
