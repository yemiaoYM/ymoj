<template>
  <x-flex class="admin-page problem-editor" vertical :size="16">
    <el-card>
      <template #header>
        <x-flex align="center" justify="space-between">
          <el-text tag="b" type="primary" size="large">
            {{ mode === 'edit' ? '编辑题目' : '新增题目' }}
          </el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-tooltip content="返回题目列表" placement="top">
              <el-button circle icon="ArrowLeft" @click="router.push('/admin/problem/list')">
                返回题目列表
              </el-button>
            </el-tooltip>
          </x-flex>
        </x-flex>
      </template>

      <template v-if="loading">
        <el-skeleton v-if="showSkeleton" class="ym-skeleton-fade" animated>
          <template #template>
            <div class="editor-sk-form">
              <x-flex :size="[20, 18]">
                <div class="field-sm editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 60px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
                <div class="field-lg editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 44px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
              </x-flex>

              <x-flex :size="[20, 18]">
                <div class="field-xs editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 92px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
                <div class="field-xs editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 96px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
                <div class="field-xs editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 40px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
                <div class="field-xs editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 40px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
              </x-flex>

              <x-flex align="flex-end" :size="[20, 18]">
                <div class="field-lg editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 40px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
                <div class="field-xs editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 88px; height: 16px;" />
                  <x-flex align="center" style="height: 32px;">
                    <el-skeleton-item variant="rect" style="width: 40px; height: 20px; border-radius: 10px;" />
                  </x-flex>
                </div>
              </x-flex>

              <div v-for="(height, idx) in editorHeights" :key="idx" class="editor-sk-item">
                <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                <div class="editor-sk-md">
                  <div class="editor-sk-md-bar">
                    <el-skeleton-item v-for="btnIdx in 9" :key="btnIdx" variant="rect" style="width: 28px; height: 22px; border-radius: 4px;" />
                  </div>
                  <div class="editor-sk-md-body" :style="{ height: `${height}px` }">
                    <el-skeleton-item variant="text" style="width: 52%; height: 16px;" />
                    <el-skeleton-item variant="text" style="width: 88%; height: 16px;" />
                    <el-skeleton-item variant="text" style="width: 72%; height: 16px;" />
                  </div>
                </div>
              </div>

              <div class="editor-sk-item">
                <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                <x-flex justify="flex-end">
                  <el-skeleton-item variant="button" style="width: 96px; height: 32px; border-radius: 4px;" />
                </x-flex>
                <div class="ym-sk-table editor-sk-cases">
                  <div class="ym-sk-table-head">
                    <div class="ym-sk-cell editor-sk-case-col">
                      <el-skeleton-item variant="text" style="width: 36px; height: 14px;" />
                    </div>
                    <div class="ym-sk-cell editor-sk-case-col">
                      <el-skeleton-item variant="text" style="width: 36px; height: 14px;" />
                    </div>
                    <div class="ym-sk-cell editor-sk-case-col">
                      <el-skeleton-item variant="text" style="width: 36px; height: 14px;" />
                    </div>
                    <div class="ym-sk-cell ym-sk-cell--center editor-sk-case-act">
                      <el-skeleton-item variant="text" style="width: 32px; height: 14px;" />
                    </div>
                  </div>
                  <div class="ym-sk-table-row editor-sk-case-row">
                    <div class="ym-sk-cell editor-sk-case-col">
                      <el-skeleton-item variant="rect" style="width: 100%; height: 52px; border-radius: 4px;" />
                    </div>
                    <div class="ym-sk-cell editor-sk-case-col">
                      <el-skeleton-item variant="rect" style="width: 100%; height: 52px; border-radius: 4px;" />
                    </div>
                    <div class="ym-sk-cell editor-sk-case-col">
                      <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                    </div>
                    <div class="ym-sk-cell ym-sk-cell--center editor-sk-case-act">
                      <el-skeleton-item variant="text" style="width: 24px; height: 18px;" />
                    </div>
                  </div>
                </div>
              </div>

              <x-flex :size="[20, 18]">
                <div class="field-lg editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 100%; height: 32px; border-radius: 4px;" />
                </div>
                <div class="field-sm editor-sk-item">
                  <el-skeleton-item variant="text" style="width: 68px; height: 16px;" />
                  <el-skeleton-item variant="rect" style="width: 240px; max-width: 100%; height: 32px; border-radius: 4px;" />
                </div>
              </x-flex>
            </div>
          </template>
        </el-skeleton>
        <div v-else class="ym-skeleton-hold problem-editor-hold" aria-hidden="true" />
      </template>
      <el-alert v-else-if="loadFailed" title="题目加载失败，请重试" type="error" :closable="false">
        <el-button text type="primary" @click="handleLoadProblem">重新加载</el-button>
      </el-alert>
      <el-form
        v-else
        ref="formRef"
        label-position="top"
        scroll-to-error
        :model="problem"
        :rules="rules"
        :disabled="saving || spjCompiling"
      >
        <x-flex :size="[20, 0]">
          <el-form-item class="field-sm" label="展示 ID" prop="problemId">
            <el-input
              v-model="problem.problemId"
              placeholder="例如 P1000"
              clearable
              :maxlength="mode === 'add' ? 15 : undefined"
              :show-word-limit="mode === 'add'"
              :disabled="mode === 'edit'"
            />
          </el-form-item>
          <el-form-item class="field-lg" label="标题" prop="title">
            <el-input v-model="problem.title" placeholder="请输入题目标题" maxlength="50" show-word-limit />
          </el-form-item>
        </x-flex>

        <x-flex :size="[20, 0]">
          <el-form-item class="field-xs" label="时间限制 (ms)" prop="timeLimit">
            <el-input-number
              v-model="problem.timeLimit"
              class="full-width"
              :min="1000"
              :max="10000"
              :step="100"
            />
          </el-form-item>
          <el-form-item class="field-xs" label="内存限制 (MB)" prop="memoryLimit">
            <el-input-number
              v-model="problem.memoryLimit"
              class="full-width"
              :min="256"
              :max="1024"
              :step="16"
            />
          </el-form-item>
          <el-form-item class="field-xs" label="难度" prop="difficulty">
            <el-select v-model="problem.difficulty" class="full-width">
              <el-option
                v-for="item in PROBLEM_DIFFICULTIES"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item class="field-xs" label="权限" prop="visibility">
            <el-select v-model="problem.visibility" class="full-width" disabled>
              <el-option :value="PROBLEM_VISIBILITY.PUBLIC" label="公开" />
              <el-option :value="PROBLEM_VISIBILITY.PRIVATE" label="私有" />
              <el-option :value="PROBLEM_VISIBILITY.CONTEST_EXCLUSIVE" label="比赛专用" />
            </el-select>
          </el-form-item>
        </x-flex>

        <x-flex align="flex-end" :size="[20, 0]">
          <el-form-item class="field-lg" label="标签" prop="tagList">
            <x-flex class="full-width" align="center" :size="8" :wrap="false">
              <el-select
                v-model="problem.tagList"
                class="full-width"
                multiple
                :multiple-limit="5"
                placeholder="请选择标签"
                clearable
                filterable
              >
                <el-option
                  v-for="item in tagList"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                >
                  <el-tag :color="item.color" effect="dark">{{ item.name }}</el-tag>
                </el-option>
              </el-select>
              <el-button v-if="tagsFailed" text type="primary" @click="handleLoadTags">重试</el-button>
            </x-flex>
          </el-form-item>
          <el-form-item class="field-xs" label="公开测试结果" prop="openCaseResult">
            <el-switch v-model="problem.openCaseResult" />
          </el-form-item>
        </x-flex>

        <el-form-item label="题目描述" prop="content">
          <div class="full-width">
            <MarkdownEidt
              ref="contentEditorRef"
              :key="`content-${mode}-${problemId}`"
              v-model:content="problem.content"
              image-purpose="problem"
              :biz-id="problemId || undefined"
              :disabled="saving"
              @image-uploaded="onImageUploaded"
            />
          </div>
        </el-form-item>

        <el-form-item label="输入描述" prop="input">
          <div class="full-width">
            <MarkdownEidt
              ref="inputEditorRef"
              :key="`input-${mode}-${problemId}`"
              v-model:content="problem.input"
              image-purpose="problem"
              :biz-id="problemId || undefined"
              :disabled="saving"
              @image-uploaded="onImageUploaded"
            />
          </div>
        </el-form-item>

        <el-form-item label="输出描述" prop="output">
          <div class="full-width">
            <MarkdownEidt
              ref="outputEditorRef"
              :key="`output-${mode}-${problemId}`"
              v-model:content="problem.output"
              image-purpose="problem"
              :biz-id="problemId || undefined"
              :disabled="saving"
              @image-uploaded="onImageUploaded"
            />
          </div>
        </el-form-item>

        <el-form-item label="题面样例" prop="problemCaseList">
          <x-flex class="full-width" vertical :size="12">
            <x-flex justify="flex-end">
              <el-button
                type="primary"
                plain
                icon="Plus"
                :disabled="problem.problemCaseList.length >= 3"
                @click="onAddCase"
              >
                新增样例
              </el-button>
            </x-flex>
            <el-table :data="problem.problemCaseList" border empty-text="暂无题面样例">
              <el-table-column label="输入" min-width="160">
                <template #default="{ row }">
                  <el-input
                    v-model="row.input"
                    type="textarea"
                    placeholder="输入"
                    maxlength="200"
                    :autosize="{ minRows: 2, maxRows: 6 }"
                  />
                </template>
              </el-table-column>
              <el-table-column label="输出" min-width="160">
                <template #default="{ row }">
                  <el-input
                    v-model="row.output"
                    type="textarea"
                    placeholder="输出"
                    maxlength="200"
                    :autosize="{ minRows: 2, maxRows: 6 }"
                  />
                </template>
              </el-table-column>
              <el-table-column label="备注" min-width="160">
                <template #default="{ row }">
                  <el-input v-model="row.note" placeholder="可选" maxlength="200" />
                </template>
              </el-table-column>
              <el-table-column label="操作" width="76" align="center">
                <template #default="{ $index }">
                  <x-flex class="row-actions" justify="center" :wrap="false">
                    <el-tooltip content="删除" placement="top">
                      <el-button link type="primary" icon="Delete" @click="onRemoveCase($index)">删除</el-button>
                    </el-tooltip>
                  </x-flex>
                </template>
              </el-table-column>
            </el-table>
          </x-flex>
        </el-form-item>

        <x-flex :size="[20, 0]">
          <el-form-item class="field-lg" label="题目来源" prop="source">
            <el-input
              v-model="problem.source"
              placeholder="可选，例如：洛谷 P1000"
              clearable
              maxlength="255"
              show-word-limit
            />
          </el-form-item>
          <el-form-item class="field-sm" label="判题方式" prop="judgeMode">
            <el-radio-group v-model="problem.judgeMode">
              <el-radio-button value="default">普通判题</el-radio-button>
              <el-radio-button value="spj">特殊判题</el-radio-button>
              <el-radio-button value="interactive">交互判题</el-radio-button>
            </el-radio-group>
          </el-form-item>
        </x-flex>

        <el-form-item v-if="problem.judgeMode !== 'default'" prop="spjCode">
          <div class="full-width">
            <SpjEditor
              :key="`${mode}-${problemId}`"
              v-model:code="problem.spjCode"
              v-model:language="problem.spjLanguage"
              :judge-mode="problem.judgeMode === 'interactive' ? 'interactive' : 'spj'"
              :disabled="saving"
              @busy="spjCompiling = $event"
            />
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <x-flex class="form-actions" :size="8">
          <el-popconfirm v-if="mode === 'add'" title="清空当前内容及本地草稿？" @confirm="handleDiscardDraft">
            <template #reference>
              <el-button plain :disabled="saving">清空</el-button>
            </template>
          </el-popconfirm>
          <el-button
            type="primary"
            :loading="saving"
            :disabled="loading || loadFailed || spjCompiling"
            @click="onSubmitProblem"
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
import { computed, ref, defineAsyncComponent, watch, nextTick, onMounted, onBeforeUnmount } from 'vue';
import { ElMessage } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { useRoute, useRouter } from 'vue-router';
import { addProblem, updateProblem, getAdminProblemById } from '@/api/problem';
import { getTagsList } from '@/api/problem/tag';
import type { Tag } from '@/types/problem/tag';
import type { ProblemDTO } from '@/types/problem';
import { PROBLEM_DIFFICULTIES, PROBLEM_VISIBILITY } from '@/constants/problem';
import { isDraftRecord, useLocalDraft } from '@/hooks/useLocalDraft';
import { useAsyncChange } from '@/hooks/async/useAsyncChange';
import { useDelayedLoading } from '@/hooks/async/useDelayedLoading';
import { useRemoteProblemStore } from '@/stores/remoteProblem';

const MarkdownEidt = defineAsyncComponent(
  () => import('@/components/common/markdown/MarkdownEidt.vue'),
);
const SpjEditor = defineAsyncComponent(() => import('@/components/admin/SpjEditor.vue'));

type ProblemForm = Omit<ProblemDTO, 'source' | 'timeLimit' | 'memoryLimit' | 'spjLanguage' | 'spjCode'> & {
  id: number | null;
  spjLanguage: string;
  spjCode: string;
  source: string;
  tagList: number[];
  timeLimit: number | null | undefined;
  memoryLimit: number | null | undefined;
};

//data
const route = useRoute();
const router = useRouter();
const remoteStore = useRemoteProblemStore();
const editorHeights = [300, 220, 220];
const loading = ref(false);
const showSkeleton = useDelayedLoading(loading);
const { pending: saving, beforeChange: saveProblem } = useAsyncChange();
const loadFailed = ref(false);
const tagsFailed = ref(false);
const spjCompiling = ref(false);
const formRef = ref<FormInstance>();
const contentEditorRef = ref<InstanceType<typeof MarkdownEidt>>();
const inputEditorRef = ref<InstanceType<typeof MarkdownEidt>>();
const outputEditorRef = ref<InstanceType<typeof MarkdownEidt>>();
const mode = ref('add');
const problemId = ref<number | null>(null);
const tagList = ref<Tag[]>([]);
const problem = ref<ProblemForm>(handleCreateForm());

let revision = 0;
const draftActive = ref(false);
type ProblemDraft = ProblemForm & { importNotice?: string };
const localDraft = useLocalDraft<ProblemDraft>(
  'problem',
  () => problem.value,
  () => draftActive.value,
  (value): value is ProblemDraft => {
    if (!isDraftRecord(value)) return false;
    return value.id === null
      && ['problemId', 'title', 'content', 'input', 'output', 'source']
        .every(key => typeof value[key] === 'string')
      && ['difficulty', 'visibility'].every(key => typeof value[key] === 'number')
      && ['timeLimit', 'memoryLimit'].every(key => value[key] == null || typeof value[key] === 'number')
      && (value.judgeMode === 'default' || value.judgeMode === 'spj' || value.judgeMode === 'interactive')
      && typeof value.spjCode === 'string' && value.spjLanguage === 'C++'
      && typeof value.openCaseResult === 'boolean'
      && Array.isArray(value.tagList) && value.tagList.every(tag => typeof tag === 'number')
      && Array.isArray(value.problemCaseList) && value.problemCaseList.every(item =>
        isDraftRecord(item) && typeof item.input === 'string' && typeof item.output === 'string'
        && typeof item.note === 'string');
  },
);

//methods
function onImageUploaded(id: string) {
  (problem.value.fileIds ??= []).push(id);
}

function handleDiscardDraft() {
  problem.value = handleCreateForm();
  localDraft.clear();
  nextTick(() => formRef.value?.clearValidate());
}

const validateTestCases = (_rule: unknown, value: ProblemForm['problemCaseList'], callback: (error?: Error) => void) => {
  if (value.length > 3) {
    callback(new Error('最多设置3组题面样例'));
    return;
  }
  for (let i = 0; i < value.length; i++) {
    const testCase = value[i];
    if (testCase.input && testCase.input.length > 200) {
      callback(new Error(`第${i + 1}个测试样例输入内容长度不能超过200`));
      return;
    }
    if (testCase.output && testCase.output.length > 200) {
      callback(new Error(`第${i + 1}个测试样例输出内容长度不能超过200`));
      return;
    }
    if (testCase.note && testCase.note.length > 200) {
      callback(new Error(`第${i + 1}个测试样例备注内容长度不能超过200`));
      return;
    }
  }
  callback();
};

const rules = computed<FormRules<ProblemForm>>(() => ({
  problemId: mode.value === 'add' ? [
    { required: true, message: '请输入题目展示ID', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]{1,15}$/, message: '仅支持1～15位英文字母、数字或下划线', trigger: 'blur' },
  ] : [],
  title: [
    { required: true, message: '题目标题不能为空', trigger: 'blur' },
    { max: 50, message: '题目标题长度不能超过50个字符', trigger: 'blur' },
  ],
  content: [{ required: true, message: '题干不能为空', trigger: 'blur' }],
  input: [
    { required: true, message: '输入描述不能为空', trigger: 'blur' },
    { max: 2000, message: '输入描述长度不能超过2000字符', trigger: 'blur' },
  ],
  output: [
    { required: true, message: '输出描述不能为空', trigger: 'blur' },
    { max: 2000, message: '输出描述长度不能超过2000字符', trigger: 'blur' },
  ],
  source: [
    { max: 255, message: '题目来源长度不能超过255个字符', trigger: 'blur' },
  ],
  difficulty: [
    { required: true, message: '请选择题目难度', trigger: 'change' },
    { type: 'number', min: 1, max: 5, message: '难度参数非法', trigger: 'change' },
  ],
  judgeMode: [
    { required: true, message: '请选择题目判题方式', trigger: 'change' },
    { type: 'enum', enum: ['default', 'spj', 'interactive'], message: '判题方式参数非法', trigger: 'change' },
  ],
  spjCode: problem.value.judgeMode !== 'default' ? [
    {
      required: true,
      whitespace: true,
      message: problem.value.judgeMode === 'interactive' ? '请输入交互程序源码' : '请输入 SPJ 源码',
      trigger: 'blur',
    },
    { max: 65535, message: '程序源码不能超过65535个字符', trigger: 'blur' },
  ] : [],
  visibility: [
    { required: true, message: '请选择题目可见性', trigger: 'change' },
    { type: 'number', min: 1, max: 3, message: '可见性参数非法', trigger: 'change' },
  ],
  openCaseResult: [
    { required: true, message: '请设置是否允许查看测试样例结果', trigger: 'change' },
  ],
  timeLimit: [
    { required: true, message: '请设定时间限制', trigger: 'blur' },
    { type: 'number', min: 1000, max: 10000, message: '时间限制必须在1000ms到10000ms之间', trigger: 'blur' },
  ],
  memoryLimit: [
    { required: true, message: '请设定内存限制', trigger: 'blur' },
    { type: 'number', min: 256, max: 1024, message: '内存限制必须在256MB到1024MB之间', trigger: 'blur' },
  ],
  problemCaseList: [{ validator: validateTestCases, trigger: 'blur' }],
  tagList: [{ type: 'array', max: 5, message: '最多设置5个标签', trigger: 'change' }],
}));

const onAddCase = () => {
  if (problem.value.problemCaseList.length >= 3) {
    ElMessage.error('最多设置3组题面样例');
    return;
  }
  problem.value.problemCaseList.push({ input: '', output: '', note: '' });
};

const onRemoveCase = (index: number) => {
  problem.value.problemCaseList.splice(index, 1);
};

const onSubmitProblem = async () => {
  const form = formRef.value;
  const contentEditor = contentEditorRef.value;
  const inputEditor = inputEditorRef.value;
  const outputEditor = outputEditorRef.value;
  if (!form || !contentEditor || !inputEditor || !outputEditor || saving.value || spjCompiling.value || loading.value || loadFailed.value) {
    return;
  }
  const current = revision;
  await saveProblem(async () => {
    await form.validate();
    if (current !== revision) return false;
    for (const editor of [contentEditor, inputEditor, outputEditor]) {
      if (!editor.canSaveContent() || current !== revision) return false;
    }
    const { id, ...values } = problem.value;
    // 表单已校验数值必填及范围，在请求边界收窄输入组件的可空状态
    const submitData: ProblemDTO = {
      ...values,
      fileIds: id ? undefined : referencedImageIds(values.fileIds, values.content, values.input, values.output),
      source: values.source.trim() || null,
      timeLimit: values.timeLimit as number,
      memoryLimit: values.memoryLimit as number,
    };
    const res = mode.value === 'edit' && id
      ? await updateProblem(id, submitData)
      : await addProblem(submitData);
    if (current !== revision) return false;
    ElMessage.success(res.data.msg);
    if (mode.value === 'edit') {
      await router.push('/admin/problem/list');
    } else {
      problem.value = handleCreateForm();
      localDraft.clear();
      await nextTick();
      formRef.value?.clearValidate();
    }
  });
};

const handleLoadTags = async () => {
  tagsFailed.value = false;
  try {
    const res = await getTagsList();
    tagList.value = res.data.data;
  } catch {
    tagsFailed.value = true;
  }
};

function handleCreateForm(): ProblemForm {
  return {
    id: null,
    problemId: '',
    title: '',
    content: '',
    input: '',
    output: '',
    source: '',
    difficulty: 1,
    judgeMode: 'default',
    spjLanguage: 'C++',
    spjCode: '',
    visibility: PROBLEM_VISIBILITY.PRIVATE,
    openCaseResult: false,
    timeLimit: 1000,
    memoryLimit: 256,
    problemCaseList: [],
    tagList: [],
  };
}

const handleLoadProblem = async () => {
  const id = problemId.value;
  if (!id || !Number.isSafeInteger(id) || id < 1) {
    loadFailed.value = true;
    return;
  }
  const current = ++revision;
  loading.value = true;
  loadFailed.value = false;
  try {
    const res = await getAdminProblemById(id);
    if (current !== revision) return;
    const data = res.data.data;
    problem.value = {
      id: data.id,
      problemId: data.problemId,
      title: data.title,
      content: data.content,
      input: data.input,
      output: data.output,
      visibility: data.visibility,
      source: data.source ?? '',
      difficulty: data.difficulty,
      judgeMode: data.judgeMode,
      spjLanguage: data.spjLanguage ?? 'C++',
      spjCode: data.spjCode ?? '',
      openCaseResult: data.openCaseResult,
      timeLimit: data.timeLimit,
      memoryLimit: Math.round(data.memoryLimit / 1024),
      problemCaseList: data.problemCaseList ?? [],
      tagList: data.tagList ?? [],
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
  mode.value = route.name === 'AdminProblemEdit' ? 'edit' : 'add';
  problemId.value = mode.value === 'edit' ? Number(route.params.id) : null;
  loading.value = false;
  loadFailed.value = false;
  problem.value = handleCreateForm();
  if (mode.value === 'edit') {
    handleLoadProblem();
  } else if (route.name === 'AdminAddProblem') {
    const cached = localDraft.restore();
    if (cached) {
      const { importNotice: _notice, ...fields } = cached;
      problem.value = fields;
    }
    draftActive.value = true;
    if (route.query.remote === '1') {
      const draft = remoteStore.draft;
      remoteStore.draft = null;
      if (draft) {
        const { notice: _remoteNotice, ...fields } = draft;
        problem.value = {
          ...problem.value,
          ...fields,
          timeLimit: draft.timeLimit === null ? 1000 : Math.min(10000, Math.max(1000, draft.timeLimit)),
          memoryLimit: draft.memoryLimit === null ? 256 : Math.min(1024, Math.max(256, draft.memoryLimit)),
        };
      }
    }
    nextTick(() => formRef.value?.clearValidate());
  }
}, { immediate: true });

onMounted(() => {
  handleLoadTags();
});

onBeforeUnmount(() => {
  revision++;
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.full-width {
  width: 100%;
}

.field-xs {
  flex: 1 1 180px;
  min-width: 0;
}

.field-sm {
  flex: 1 1 240px;
  min-width: 0;
}

.field-lg {
  flex: 2 1 360px;
  min-width: 0;
}

.problem-editor-hold {
  min-height: 1450px;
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
  padding: 16px;
  box-sizing: border-box;
}

.editor-sk-cases {
  border: 1px solid var(--el-table-border-color, var(--el-border-color-lighter));
  border-bottom: none;
}

.editor-sk-case-row {
  min-height: 76px;
}

.editor-sk-case-col {
  flex: 1;
  min-width: 0;
}

.editor-sk-case-act {
  width: 76px;
  flex-shrink: 0;
}
</style>
