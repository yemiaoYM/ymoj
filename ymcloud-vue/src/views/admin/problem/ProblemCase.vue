<template>
  <x-flex class="admin-list-page problem-case-management" vertical :size="16">
    <el-card class="list-card">
      <template #header>
        <x-flex align="center" justify="space-between">
          <el-text tag="b" type="primary" size="large">{{ headerTitle }}</el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <input ref="filePicker" type="file" multiple hidden accept=".in,.out" @change="uploadSelection" />
            <el-tooltip content="成对选择 .in / .out（单个 ≤ 50MB）" placement="top">
              <el-button
                type="primary"
                plain
                icon="Upload"
                :loading="uploading"
                :disabled="loading || !loaded"
                @click="filePicker?.click()"
              >
                上传用例
              </el-button>
            </el-tooltip>
            <el-button
              type="danger"
              plain
              icon="Delete"
              :disabled="multiple || !loaded || loading || uploading"
              @click="deleteCases(selectedNames)"
            >
              删除
            </el-button>
            <el-tooltip content="返回题目列表" placement="top">
              <el-button circle icon="ArrowLeft" @click="handleBack">返回题目列表</el-button>
            </el-tooltip>
            <el-tooltip content="刷新" placement="top">
              <el-button circle icon="Refresh" :disabled="loading || uploading" @click="getList">刷新</el-button>
            </el-tooltip>
          </x-flex>
        </x-flex>
      </template>

      <div v-if="uploading" class="upload-progress">
        <el-progress :percentage="uploadProgress" :stroke-width="16" :text-inside="true" striped />
      </div>

      <el-table
        v-loading="loading"
        :data="testCaseList"
        height="100%"
        row-key="name"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="48" align="center" />
        <el-table-column label="序号" type="index" width="72" align="center" />
        <el-table-column label="测试点" prop="name" min-width="140" show-overflow-tooltip />
        <el-table-column label="输入文件" min-width="220">
          <template #default="{ row }">
            <x-flex class="row-actions" align="center" :size="8" :wrap="false">
              <span>{{ row.name }}.in</span>
              <el-text type="info" size="small">{{ formatBytes(row.input.size) }}</el-text>
              <el-tooltip content="下载输入" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Download"
                  @click="handleDownload(row.input.fileId, `${row.name}.in`)"
                >
                  下载输入
                </el-button>
              </el-tooltip>
            </x-flex>
          </template>
        </el-table-column>
        <el-table-column label="输出文件" min-width="220">
          <template #default="{ row }">
            <x-flex class="row-actions" align="center" :size="8" :wrap="false">
              <span>{{ row.name }}.out</span>
              <el-text type="info" size="small">{{ formatBytes(row.output.size) }}</el-text>
              <el-tooltip content="下载输出" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Download"
                  @click="handleDownload(row.output.fileId, `${row.name}.out`)"
                >
                  下载输出
                </el-button>
              </el-tooltip>
            </x-flex>
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="96" align="center">
          <template #default="{ row }">
            <x-flex class="row-actions" :wrap="false" :size="8" justify="center">
              <el-tooltip content="查看" placement="top">
                <el-button link type="primary" icon="View" @click="handlePreview(row)">查看</el-button>
              </el-tooltip>
              <el-tooltip content="删除" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Delete"
                  :disabled="loading || uploading || !loaded"
                  @click="deleteCases([row.name])"
                >
                  删除
                </el-button>
              </el-tooltip>
            </x-flex>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog
      v-model="previewVisible"
      :title="`测试点 ${previewCaseName}`"
      width="min(1200px, calc(100vw - 32px))"
      align-center
      destroy-on-close
      append-to-body
      @closed="handlePreviewClosed"
    >
      <div v-loading="previewLoading" class="case-preview-grid">
        <el-card
          v-for="preview in previewFiles"
          :key="preview.kind"
          shadow="never"
          class="case-preview-card"
        >
          <template #header>
            <x-flex justify="space-between" align="center" :wrap="false">
              <x-flex align="center" :size="10" :wrap="false" class="case-preview-card__title">
                <el-tag :type="preview.kind === 'input' ? 'primary' : 'success'" effect="dark">
                  {{ preview.kind === 'input' ? '输入' : '输出' }}
                </el-tag>
                <el-text truncated>{{ getDisplayFileName(preview.fileName) }}</el-text>
              </x-flex>
              <el-text v-if="preview.size > 0" type="info" size="small">
                {{ formatBinaryBytes(preview.size) }}
              </el-text>
            </x-flex>
          </template>

          <div class="case-preview-card__content">
            <el-empty v-if="preview.error" :description="preview.error" :image-size="64" />
            <PlainTextViewer
              v-else
              :content="preview.content"
              :aria-label="`${preview.kind === 'input' ? '输入' : '输出'}文件内容`"
            />
          </div>

          <div v-if="preview.truncated && !preview.error" class="case-preview-card__notice">
            <el-text type="warning" size="small">
              当前显示前 {{ formatBinaryBytes(PREVIEW_SIZE_LIMIT) }}
            </el-text>
            <el-button
              type="primary"
              size="small"
              link
              :loading="preview.fullLoading"
              @click="loadFullPreview(preview)"
            >
              加载完整内容
            </el-button>
          </div>
        </el-card>
      </div>
    </el-dialog>
  </x-flex>
</template>

<script setup lang="ts">
//import
import { useLoading } from '@/hooks/async/useLoading';
import modal from '@/plugins/modal';
import { computed, ref, onBeforeUnmount, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { formatBinaryBytes, formatBytes } from '@/utils/utils';
import { uploadFileWithResume } from '@/utils/chunkUpload';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import PlainTextViewer from '@/components/common/PlainTextViewer.vue';
import type { ProblemCaseInfoVO, ProblemCasePublishDTO } from '@/types/problem';
import {
  completeTestCaseFile,
  deleteTestCaseFiles,
  downloadTestCaseFile,
  getProblemTestCases,
  initTestCaseFile,
  publishTestCases,
  uploadTestCasePart,
  uploadTestCaseSingleFile,
} from '@/api/problem';

//data
const route = useRoute();
const router = useRouter();
const problemId = ref(Number(route.params.id));
const testCaseList = ref<ProblemCaseInfoVO[]>([]);
const { loading, withLoading } = useLoading();
const uploading = ref(false);
const { ids: selectedNames, multiple, handleSelectionChange, clearSelection } =
  useTableSelection((row: ProblemCaseInfoVO) => row.name);
const filePicker = ref<HTMLInputElement>();
const version = ref<number | null>(null);
const problemCode = ref('');
const problemTitle = ref('');
const headerTitle = computed(() => {
  const parts = [problemCode.value, problemTitle.value].filter(Boolean).join(' ');
  return parts ? `测试用例 · ${parts}` : '测试用例';
});
const loaded = ref(false);
const uploadProgress = ref(0);
let uploadController: AbortController | null = null;
const previewVisible = ref(false);
const previewLoading = ref(false);
const previewCaseName = ref('');
let previewRequestId = 0;

const MAX_FILE_SIZE = 50 * 1024 * 1024;
const PREVIEW_SIZE_LIMIT = 2 * 1024 * 1024;

type PreviewKind = 'input' | 'output';

interface PreviewFileState {
  kind: PreviewKind;
  fileName: string;
  fileId: string;
  content: string;
  size: number;
  error: string;
  truncated: boolean;
  fullLoading: boolean;
  blob?: Blob;
}

const createPreviewFile = (kind: PreviewKind, fileName = '', fileId = ''): PreviewFileState => ({
  kind,
  fileName,
  fileId,
  content: '',
  size: 0,
  error: '',
  truncated: false,
  fullLoading: false,
});

const previewFiles = ref<PreviewFileState[]>([
  createPreviewFile('input'),
  createPreviewFile('output'),
]);

//methods
const getFileErrorMessage = (error: any, fallbackMessage: string, timeoutMessage = '请求超时') => {
  if (error?.data?.msg) return error.data.msg;
  if (error?.response?.data?.msg) return error.response.data.msg;
  if (error?.code === 'ETIMEDOUT') return timeoutMessage;
  if (error?.code === 'ECONNABORTED') return '请求已中断';
  if (error?.code === 'ERR_NETWORK') return '网络连接中断';
  if (error?.code === 'ERR_BAD_RESPONSE' && error?.response?.status === 200) return '服务响应格式错误';
  return error?.message || fallbackMessage;
};

const getList = () => withLoading(async () => {
  loaded.value = false;
  try {
    const { data } = await getProblemTestCases(problemId.value);
    problemCode.value = data.data.problemCode || '';
    problemTitle.value = data.data.problemTitle || '';
    testCaseList.value = data.data.cases;
    version.value = data.data.version;
    clearSelection();
    loaded.value = true;
  } catch (error) {
    ElMessage.error(getFileErrorMessage(error, '读取测试点失败'));
  }
});

const deleteCases = async (names: string[]) => {
  const baseline = version.value;
  if (baseline === null || names.length === 0) {
    return;
  }
  const confirmed = await modal.confirm(
    names.length === 1 ? `确认删除测试点 ${names[0]} 吗？` : `确认删除所选的 ${names.length} 组测试点吗？`,
    '删除确认',
    '删除',
  ).then(() => true, () => false);
  if (!confirmed) {
    return;
  }
  loading.value = true;
  try {
    await deleteTestCaseFiles(problemId.value, baseline, names);
    ElMessage.success('测试点已删除');
  } catch (error) {
    ElMessage.error(getFileErrorMessage(error, '删除测试点失败'));
  } finally {
    await getList();
  }
};

const handleDownload = (fileId: string, fileName: string) => {
  downloadTestCaseFile(problemId.value, fileId).then(response => {
    const disposition = response.headers['content-disposition'];
    if (!disposition) {
      ElMessage.error('文件下载失败');
      return;
    }
    const blob = new Blob([response.data], { type: 'text/plain' });
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = fileName;
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.setTimeout(() => window.URL.revokeObjectURL(url), 1000);
  }).catch(() => {
    // 错误已由请求层处理
  });
};

const getDisplayFileName = (fileName: string) => fileName.split('/').pop() || fileName;

const loadPreviewFile = async (preview: PreviewFileState) => {
  try {
    const response = await downloadTestCaseFile(problemId.value, preview.fileId, true);
    const blob = response.data;
    preview.blob = blob;
    preview.size = blob.size;
    preview.truncated = blob.size > PREVIEW_SIZE_LIMIT;
    preview.content = await blob.slice(0, PREVIEW_SIZE_LIMIT).text();
  } catch (error) {
    preview.error = getFileErrorMessage(error, '文件内容读取失败');
  }
};

const handlePreview = async (row: ProblemCaseInfoVO) => {
  const requestId = ++previewRequestId;
  previewCaseName.value = row.name;
  previewFiles.value = [
    createPreviewFile('input', `${row.name}.in`, row.input.fileId),
    createPreviewFile('output', `${row.name}.out`, row.output.fileId),
  ];
  previewVisible.value = true;
  previewLoading.value = true;

  try {
    await Promise.all(previewFiles.value.map(loadPreviewFile));
  } finally {
    if (requestId === previewRequestId) {
      previewLoading.value = false;
    }
  }
};

const handlePreviewClosed = () => {
  previewRequestId++;
  previewLoading.value = false;
};

const loadFullPreview = async (preview: PreviewFileState) => {
  if (!preview.blob) {
    return;
  }
  preview.fullLoading = true;
  try {
    preview.content = await preview.blob.text();
    preview.truncated = false;
  } catch {
    ElMessage.error('完整内容加载失败');
  } finally {
    preview.fullLoading = false;
  }
};

const handleBack = () => {
  router.push('/admin/problem/list');
};

const uploadSelection = async (event: Event) => {
  const picker = event.target as HTMLInputElement;
  const files = Array.from(picker.files ?? []);
  picker.value = '';
  if (!files.length || !loaded.value || uploading.value) {
    return;
  }
  const byName = new Map<string, File>();
  for (const file of files) {
    if (!/\.(in|out)$/.test(file.name) || file.size > MAX_FILE_SIZE) {
      ElMessage.warning('请选择 50 MB 以内的 .in 和 .out 文件');
      return;
    }
    if (byName.has(file.name)) {
      ElMessage.warning(`存在重名文件：${file.name}`);
      return;
    }
    byName.set(file.name, file);
  }
  const caseNames: string[] = [];
  for (const name of byName.keys()) {
    const base = name.slice(0, name.lastIndexOf('.'));
    if (!base || base === '.' || base === '..') {
      ElMessage.warning(`测试文件名无效：${name}`);
      return;
    }
    const pair = `${base}${name.endsWith('.in') ? '.out' : '.in'}`;
    if (!byName.has(pair)) {
      ElMessage.warning('文件不配对，请成对选择 .in 和 .out 文件');
      return;
    }
    if (name.endsWith('.in')) {
      caseNames.push(base);
    }
  }

  const controller = new AbortController();
  uploadController = controller;
  uploading.value = true;
  uploadProgress.value = 0;
  try {
    const totalFiles = files.length;
    let finishedFiles = 0;
    let instantCount = 0;
    const uploadedIds = new Map<string, string | number>();

    const endpoints = {
      init: (data: Parameters<typeof initTestCaseFile>[1], signal?: AbortSignal) =>
        initTestCaseFile(problemId.value, data, signal),
      uploadDirect: (
        data: FormData,
        onProgress?: Parameters<typeof uploadTestCaseSingleFile>[2],
        signal?: AbortSignal,
      ) => uploadTestCaseSingleFile(problemId.value, data, onProgress, signal),
      uploadPart: (
        sessionId: string,
        partNumber: number,
        data: FormData,
        onProgress?: Parameters<typeof uploadTestCasePart>[4],
        signal?: AbortSignal,
      ) => uploadTestCasePart(problemId.value, sessionId, partNumber, data, onProgress, signal),
      complete: (sessionId: string, signal?: AbortSignal) =>
        completeTestCaseFile(problemId.value, sessionId, signal),
    };

    for (const file of files) {
      const result = await uploadFileWithResume(
        file,
        endpoints,
        progress => {
          const fileRatio = progress.stage === 'hashing'
            ? progress.percentage * 0.15
            : (progress.stage === 'done' ? 100 : 15 + progress.percentage * 0.85);
          uploadProgress.value = Math.min(99, Math.round(((finishedFiles * 100 + fileRatio) / totalFiles) * 0.96));
        },
        controller.signal,
      );
      if (result.instant) {
        instantCount++;
      }
      uploadedIds.set(file.name, result.file.id);
      finishedFiles++;
      uploadProgress.value = Math.min(96, Math.round((finishedFiles / totalFiles) * 96));
    }

    const cases = caseNames.map(name => {
      const inputFileId = uploadedIds.get(`${name}.in`);
      const outputFileId = uploadedIds.get(`${name}.out`);
      if (inputFileId === undefined || outputFileId === undefined) {
        throw new Error(`测试点 ${name} 缺少对应文件`);
      }
      return { name, inputFileId, outputFileId };
    });
    const payload: ProblemCasePublishDTO = {
      version: version.value,
      cases,
    };
    await publishTestCases(problemId.value, payload);
    uploadProgress.value = 100;
    ElMessage.success(instantCount > 0 ? `测试点已发布（${instantCount} 个文件命中去重秒传）` : '测试点已发布');
  } catch (error) {
    if (!controller.signal.aborted) {
      ElMessage.error(getFileErrorMessage(error, '上传失败', '上传超时'));
    }
  } finally {
    if (uploadController === controller) {
      uploadController = null;
    }
    await getList();
    uploading.value = false;
  }
};

onMounted(() => {
  getList();
});

onBeforeUnmount(() => {
  uploadController?.abort();
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.upload-progress {
  flex: none;
  margin-bottom: 12px;
}

.case-preview-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 12px;
  height: min(68vh, 720px);
  min-height: 420px;
}

.case-preview-card {
  display: flex;
  min-width: 0;
  min-height: 0;
  flex-direction: column;
  overflow: hidden;
}

:deep(.case-preview-card .el-card__header) {
  padding: 12px 14px;
}

:deep(.case-preview-card .el-card__body) {
  display: flex;
  flex: 1;
  min-height: 0;
  flex-direction: column;
  padding: 0;
}

.case-preview-card__title {
  min-width: 0;
  overflow: hidden;
}

.case-preview-card__title :deep(.el-text) {
  min-width: 0;
}

.case-preview-card__content {
  display: flex;
  flex: 1;
  min-width: 0;
  min-height: 0;
}

.case-preview-card__content :deep(.el-empty) {
  width: 100%;
  height: 100%;
}

.case-preview-card__notice {
  display: flex;
  min-height: 40px;
  align-items: center;
  justify-content: space-between;
  padding: 0 12px;
  border-top: 1px solid var(--ym-panel-border);
  background: var(--ym-warning-panel);
}

@media (max-width: 900px) {
  .case-preview-grid {
    grid-template-columns: 1fr;
    height: auto;
  }

  .case-preview-card {
    height: 380px;
  }
}
</style>
