<template>
  <x-flex class="admin-page contest-editor" vertical :size="16">
    <el-card>
      <template #header>
        <x-flex align="center" justify="space-between">
          <el-text tag="b" type="primary" size="large">
            {{ mode === 'edit' ? '编辑比赛' : '创建比赛' }}
          </el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-tooltip content="返回比赛列表" placement="top">
              <el-button circle icon="ArrowLeft" @click="router.push('/admin/contest/list')">
                返回比赛列表
              </el-button>
            </el-tooltip>
          </x-flex>
        </x-flex>
      </template>

      <template v-if="loading">
        <el-skeleton v-if="showSkeleton" class="ym-skeleton-fade" animated>
          <template #template>
            <div class="editor-sk-form">
              <div class="editor-sk-item">
                <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
              </div>

              <div class="editor-sk-item">
                <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                <x-flex align="center" :size="16">
                  <el-skeleton-item class="contest-cover" variant="image" />
                  <x-flex align="center" :size="8">
                    <el-skeleton-item variant="button" style="width: 104px; height: 32px; border-radius: 4px;" />
                    <el-skeleton-item variant="button" style="width: 88px; height: 32px; border-radius: 4px;" />
                  </x-flex>
                </x-flex>
              </div>

              <x-flex :size="[20, 18]">
                <div class="contest-field editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
                <div class="contest-field editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
              </x-flex>

              <x-flex :size="[20, 18]">
                <div class="contest-field editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
                <div class="contest-field editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
                <div class="contest-field editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
                <div class="contest-field editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 82px; height: 16px;" />
                  <x-flex align="center" :size="20" style="height: 32px;">
                    <el-skeleton-item variant="text" style="width: 44px; height: 18px;" />
                    <el-skeleton-item variant="text" style="width: 44px; height: 18px;" />
                  </x-flex>
                </div>
              </x-flex>

              <div class="editor-sk-item">
                <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                <div class="editor-sk-md">
                  <div class="editor-sk-md-bar">
                    <el-skeleton-item v-for="idx in 9" :key="idx" variant="rect" style="width: 28px; height: 22px; border-radius: 4px;" />
                  </div>
                  <div class="editor-sk-md-body">
                    <el-skeleton-item variant="text" style="width: 46%; height: 16px;" />
                    <el-skeleton-item variant="text" style="width: 88%; height: 16px;" />
                    <el-skeleton-item variant="text" style="width: 76%; height: 16px;" />
                    <el-skeleton-item variant="text" style="width: 62%; height: 16px;" />
                  </div>
                </div>
              </div>
            </div>
          </template>
        </el-skeleton>
        <div v-else class="ym-skeleton-hold contest-editor-hold" aria-hidden="true" />
      </template>
      <el-alert v-else-if="loadFailed" title="比赛加载失败，请重试" type="error" :closable="false">
        <el-button text type="primary" @click="loadContestData">重新加载</el-button>
      </el-alert>
      <el-form
        v-else
        ref="formRef"
        label-position="top"
        :disabled="saving || uploading"
        :model="contest"
        :rules="rules"
      >
        <el-form-item label="比赛标题" prop="title">
          <el-input v-model="contest.title" placeholder="请输入比赛标题" maxlength="100" show-word-limit />
        </el-form-item>

        <el-form-item label="比赛封面" prop="image">
          <x-flex align="center" :size="16">
            <el-image
              class="contest-cover"
              fit="cover"
              alt="比赛封面"
              :src="contest.image || (theme.isDark ? defaultContestDark : defaultContest)"
            />
            <x-flex vertical :size="8">
              <x-flex align="center" :size="8">
                <ImageCropUpload
                  :key="`cover-${mode}-${contestId}`"
                  :disabled="saving || uploading"
                  :aspect-ratio="[1, 1]"
                  :output-width="1024"
                  @cropped="onUploadImage"
                >
                  <el-button type="primary" plain icon="Upload" :loading="uploading" :disabled="saving || uploading">
                    上传封面
                  </el-button>
                </ImageCropUpload>
                <el-button plain :disabled="saving || uploading || !contest.image" @click="onResetImage">
                  恢复默认
                </el-button>
              </x-flex>
              <x-flex v-if="pendingUpload" align="center" :size="8">
                <el-text type="danger">封面上传失败</el-text>
                <el-button text type="primary" :disabled="saving || uploading" @click="onUploadImage(pendingUpload)">
                  重试
                </el-button>
              </x-flex>
            </x-flex>
          </x-flex>
        </el-form-item>

        <x-flex :size="[20, 0]">
          <el-form-item class="contest-field" label="开始时间" prop="startTime">
            <el-date-picker
              v-model="contest.startTime"
              class="full-width"
              type="datetime"
              placeholder="选择开始时间"
              format="YYYY-MM-DD HH:mm:ss"
              value-format="YYYY-MM-DD HH:mm:ss"
              :disabled="structureLocked"
            />
          </el-form-item>
          <el-form-item class="contest-field" label="结束时间" prop="endTime">
            <el-date-picker
              v-model="contest.endTime"
              class="full-width"
              type="datetime"
              placeholder="选择结束时间"
              format="YYYY-MM-DD HH:mm:ss"
              value-format="YYYY-MM-DD HH:mm:ss"
            />
          </el-form-item>
        </x-flex>

        <x-flex :size="[20, 0]">
          <el-form-item class="contest-field" label="比赛类型" prop="style">
            <el-select v-model="contest.style" class="full-width">
              <el-option :value="0" label="其他" />
              <el-option :value="1" label="周赛" />
              <el-option :value="2" label="月赛" />
              <el-option :value="3" label="娱乐赛" />
              <el-option :value="4" label="挑战赛" />
            </el-select>
          </el-form-item>
          <el-form-item class="contest-field" label="赛制模式" prop="mode">
            <el-select v-model="contest.mode" class="full-width" :disabled="structureLocked">
              <el-option :value="CONTEST_MODE.ACM" label="ACM" />
              <el-option :value="CONTEST_MODE.OI" label="OI" />
              <el-option :value="CONTEST_MODE.IOI" label="IOI" />
            </el-select>
          </el-form-item>
          <el-form-item class="contest-field" label="访问权限" prop="visibility">
            <el-select v-model="contest.visibility" class="full-width">
              <el-option :value="CONTEST_VISIBILITY.PUBLIC" label="公开" />
              <el-option :value="CONTEST_VISIBILITY.PASSWORD" label="密码" />
              <el-option :value="CONTEST_VISIBILITY.PRIVATE" label="私有" />
            </el-select>
          </el-form-item>
          <el-form-item class="contest-field" label="计入 Rating" prop="rated">
            <el-radio-group v-model="contest.rated">
              <el-radio :value="0">否</el-radio>
              <el-radio :value="1">是</el-radio>
            </el-radio-group>
          </el-form-item>
        </x-flex>

        <el-form-item v-if="contest.visibility === CONTEST_VISIBILITY.PASSWORD" label="比赛密码" prop="password">
          <el-input
            v-model="contest.password"
            class="password-field"
            placeholder="请输入比赛密码"
            show-password
          />
        </el-form-item>

        <el-form-item label="比赛说明" prop="description">
          <div class="full-width">
            <MarkdownEidt
              ref="descriptionEditorRef"
              :key="`description-${mode}-${contestId}`"
              v-model:content="contest.description"
              image-purpose="contest"
              :biz-id="contestId || undefined"
              :disabled="saving || uploading"
              @image-uploaded="onImageUploaded"
            />
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <x-flex class="form-actions" :size="8">
          <el-popconfirm v-if="mode === 'add'" title="清空当前内容及本地草稿？" @confirm="handleDiscardDraft">
            <template #reference>
              <el-button plain :disabled="saving || uploading">清空</el-button>
            </template>
          </el-popconfirm>
          <el-button
            type="primary"
            :loading="saving"
            :disabled="loading || loadFailed || uploading"
            @click="handleSubmitContest"
          >
            {{ mode === 'edit' ? '更新' : '保存' }}
          </el-button>
        </x-flex>
      </template>
    </el-card>
  </x-flex>
</template>

<script setup lang="ts">
//import
import { referencedImageIds } from '@/hooks/useFileImages';
import { CONTEST_VISIBILITY, CONTEST_MODE } from '@/constants/contest';
import { ref, defineAsyncComponent, watch, nextTick, onBeforeUnmount } from 'vue';
import { ElMessage } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { isDraftRecord, useLocalDraft } from '@/hooks/useLocalDraft';
import { useAsyncChange } from '@/hooks/async/useAsyncChange';
import { useDelayedLoading } from '@/hooks/async/useDelayedLoading';
import { useRoute, useRouter } from 'vue-router';
import ImageCropUpload from '@/components/common/ImageCropUpload.vue';
import defaultContest from '@/assets/image/defaultContest.jpg';
import defaultContestDark from '@/assets/image/defaultContest-dark.webp';
import type { ContestDTO } from '@/types/contest';
import { uploadContestImage, addAdminContest, updateAdminContest, getAdminContestById } from '@/api/contest';
import { useThemeStore } from '@/stores/theme';

const MarkdownEidt = defineAsyncComponent(
  () => import('@/components/common/markdown/MarkdownEidt.vue'),
);

type ContestForm = {
  fileIds?: string[];
  id: number | null;
  title: string;
  image: string | null;
  description: string;
  rated: number;
  mode: number;
  style: number;
  visibility: number;
  password: string;
  startTime: string | null;
  endTime: string | null;
};
type ContestDraft = Omit<ContestForm, 'password'>;

//data
const route = useRoute();
const router = useRouter();
const loading = ref(false);
const showSkeleton = useDelayedLoading(loading);
const { pending: saving, beforeChange: saveContest } = useAsyncChange();
const uploading = ref(false);
const pendingUpload = ref<Blob | null>(null);
const theme = useThemeStore();
const loadFailed = ref(false);
const structureLocked = ref(false);
const formRef = ref<FormInstance>();
const descriptionEditorRef = ref<InstanceType<typeof MarkdownEidt>>();
const mode = ref('add');
const contestId = ref<number | null>(null);

const validateContestTime = (_rule: unknown, _value: unknown, callback: (error?: Error) => void) => {
  if (!contest.value.startTime || !contest.value.endTime) {
    callback();
    return;
  }
  const startTime = new Date(contest.value.startTime);
  const endTime = new Date(contest.value.endTime);
  if (startTime >= endTime) {
    callback(new Error('开始时间必须早于结束时间'));
    return;
  }
  callback();
};

const rules: FormRules<ContestForm> = {
  title: [
    { required: true, message: '比赛标题不能为空', trigger: 'blur' },
    { max: 100, message: '比赛标题长度不能超过100个字符', trigger: 'blur' },
  ],
  description: [
    { required: true, message: '比赛说明不能为空', trigger: 'blur' },
  ],
  startTime: [
    { required: true, message: '请选择开始时间', trigger: 'change' },
    { validator: validateContestTime, trigger: 'change' },
  ],
  endTime: [
    { required: true, message: '请选择结束时间', trigger: 'change' },
    { validator: validateContestTime, trigger: 'change' },
  ],
  style: [{ required: true, message: '请选择比赛类型', trigger: 'change' }],
  mode: [{ required: true, message: '请选择赛制模式', trigger: 'change' }],
  visibility: [{ required: true, message: '请选择访问权限', trigger: 'change' }],
  password: [
    {
      required: true,
      message: '密码比赛必须设置密码',
      trigger: 'blur',
      validator: (_rule: unknown, value: string, callback: (error?: Error) => void) => {
        if (contest.value.visibility === CONTEST_VISIBILITY.PASSWORD && !value) {
          callback(new Error('密码比赛必须设置密码'));
        } else {
          callback();
        }
      },
    },
  ],
  rated: [{ required: true, message: '请选择是否计入Rating', trigger: 'change' }],
};

function createForm(): ContestForm {
  return {
    id: null,
    title: '',
    image: null,
    description: '',
    rated: 0,
    mode: CONTEST_MODE.ACM,
    style: 0,
    visibility: CONTEST_VISIBILITY.PUBLIC,
    password: '',
    startTime: '',
    endTime: '',
  };
}

const contest = ref<ContestForm>(createForm());
const draftActive = ref(false);
let revision = 0;

const localDraft = useLocalDraft<ContestDraft>(
  'contest',
  () => {
    const { password, ...fields } = contest.value;
    return fields;
  },
  () => draftActive.value,
  (value): value is ContestDraft => {
    if (!isDraftRecord(value)) return false;
    return value.id === null && !('password' in value)
      && (value.image === null || typeof value.image === 'string')
      && ['title', 'description'].every(key => typeof value[key] === 'string')
      && ['startTime', 'endTime'].every(key => value[key] === null || typeof value[key] === 'string')
      && ['rated', 'mode', 'style', 'visibility'].every(key => typeof value[key] === 'number');
  },
);

//methods
function onImageUploaded(id: string) {
  (contest.value.fileIds ??= []).push(id);
}

function handleDiscardDraft() {
  pendingUpload.value = null;
  contest.value = createForm();
  localDraft.clear();
  nextTick(() => formRef.value?.clearValidate());
}

async function onUploadImage(blob: Blob) {
  if (saving.value || uploading.value) return;
  const current = revision;
  uploading.value = true;
  try {
    const response = await uploadContestImage(blob);
    if (current !== revision) return;
    contest.value.image = response.data.data;
    pendingUpload.value = null;
  } catch {
    if (current === revision) pendingUpload.value = blob;
  } finally {
    if (current === revision) uploading.value = false;
  }
}

function onResetImage() {
  contest.value.image = null;
  pendingUpload.value = null;
}

const handleSubmitContest = async () => {
  const form = formRef.value;
  const editor = descriptionEditorRef.value;
  if (!form || !editor || saving.value || uploading.value || loading.value || loadFailed.value) return;
  const current = revision;
  await saveContest(async () => {
    await form.validate();
    if (current !== revision) return false;
    if (!editor.canSaveContent() || current !== revision) return false;
    const { id, ...fields } = contest.value;
    // 表单已校验起止时间，在请求边界收窄日期组件的可空状态
    const submitData: ContestDTO = {
      ...fields,
      fileIds: id ? undefined : referencedImageIds(fields.fileIds, fields.description),
      startTime: fields.startTime as string,
      endTime: fields.endTime as string,
      password: fields.visibility === CONTEST_VISIBILITY.PASSWORD ? fields.password : null,
    };
    const res = mode.value === 'edit' && id
      ? await updateAdminContest(id, submitData)
      : await addAdminContest(submitData);
    if (current !== revision) return false;
    ElMessage.success(res.data.msg);
    if (mode.value === 'edit') {
      await router.push('/admin/contest/list');
    } else {
      handleDiscardDraft();
    }
  });
};

const loadContestData = async () => {
  const id = contestId.value;
  if (!id || !Number.isSafeInteger(id) || id < 1) {
    loadFailed.value = true;
    return;
  }
  const current = ++revision;
  loading.value = true;
  loadFailed.value = false;
  try {
    const res = await getAdminContestById(id);
    if (current !== revision) return;
    const data = res.data.data;
    structureLocked.value = data.structureLocked;
    contest.value = {
      id: data.id,
      title: data.title,
      image: data.image ?? null,
      description: data.description,
      rated: data.rated,
      mode: data.mode,
      style: data.style,
      visibility: data.visibility,
      password: data.password ?? '',
      startTime: data.startTime,
      endTime: data.endTime,
    };
  } catch {
    if (current === revision) loadFailed.value = true;
  } finally {
    if (current === revision) loading.value = false;
  }
};

watch(() => [route.name, route.params.id], () => {
  localDraft.flush();
  draftActive.value = false;
  revision++;
  mode.value = route.name === 'AdminContestEdit' ? 'edit' : 'add';
  contestId.value = mode.value === 'edit' ? Number(route.params.id) : null;
  loading.value = false;
  loadFailed.value = false;
  uploading.value = false;
  pendingUpload.value = null;
  contest.value = createForm();
  structureLocked.value = false;
  if (mode.value === 'edit') {
    loadContestData();
  } else if (route.name === 'AdminContestAdd') {
    const cached = localDraft.restore();
    if (cached) contest.value = { ...cached, password: '' };
    draftActive.value = true;
    nextTick(() => formRef.value?.clearValidate());
  }
}, { immediate: true });

onBeforeUnmount(() => {
  revision++;
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.full-width {
  width: 100%;
}

.contest-field {
  flex: 1 1 200px;
  min-width: 0;
}

.password-field {
  max-width: 360px;
}

.contest-cover {
  width: 120px;
  max-width: 100%;
  aspect-ratio: 1;
  border-radius: var(--el-border-radius-base);
}

.contest-editor-hold {
  min-height: 880px;
}

.editor-sk-form {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.editor-sk-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.editor-sk-md {
  width: 100%;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: var(--el-border-radius-base);
  overflow: hidden;
}

.editor-sk-md-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  background-color: var(--el-fill-color-lighter);
}

.editor-sk-md-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
  height: 420px;
  padding: 16px;
  box-sizing: border-box;
}
</style>
