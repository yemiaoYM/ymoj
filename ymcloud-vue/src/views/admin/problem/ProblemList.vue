<template>
  <x-flex class="admin-list-page problem-management" vertical :size="16">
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
          <el-form-item label="关键词">
            <el-input v-model="queryParams.keyword" placeholder="题目标题或题号" clearable />
          </el-form-item>
          <el-form-item label="权限">
            <el-select
              v-model="queryParams.visibility"
              class="filter-select"
              placeholder="全部"
              clearable
              :value-on-clear="null"
            >
              <el-option label="公开题目" :value="PROBLEM_VISIBILITY.PUBLIC" />
              <el-option label="私有题目" :value="PROBLEM_VISIBILITY.PRIVATE" />
              <el-option label="比赛专用" :value="PROBLEM_VISIBILITY.CONTEST_EXCLUSIVE" />
            </el-select>
          </el-form-item>
          <el-form-item label="难度">
            <el-select
              v-model="queryParams.difficulty"
              class="filter-select"
              placeholder="全部"
              clearable
              :value-on-clear="null"
            >
              <el-option
                v-for="item in PROBLEM_DIFFICULTIES"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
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
          <el-text tag="b" type="primary" size="large">题目列表</el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-button type="primary" plain icon="Plus" @click="handleAdd">新增题目</el-button>
            <el-button plain icon="Download" @click="onOpenRemoteProblem">远程导入</el-button>
            <el-button
              type="danger"
              plain
              icon="Delete"
              :disabled="multiple || loading || pending"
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
        :data="problemList"
        height="100%"
        row-key="id"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="48" align="center" />
        <el-table-column label="ID" prop="id" width="80" align="center" />
        <el-table-column label="展示 ID" prop="problemId" min-width="116" show-overflow-tooltip />
        <el-table-column label="标题" prop="title" min-width="220" show-overflow-tooltip />
        <el-table-column label="难度" width="92" align="center">
          <template #default="{ row }">
            <el-tag
              v-if="difficultyByValue[row.difficulty]"
              :type="difficultyByValue[row.difficulty].type"
              effect="dark"
            >
              {{ difficultyByValue[row.difficulty].label }}
            </el-tag>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column label="作者" prop="authorUsername" min-width="110" show-overflow-tooltip />
        <el-table-column label="创建时间" prop="createdTime" min-width="172" show-overflow-tooltip />
        <el-table-column label="更新时间" prop="updatedTime" min-width="172" show-overflow-tooltip />
        <el-table-column label="权限" width="132" align="center">
          <template #default="{ row }">
            <AsyncSelect
              v-model="row.visibility"
              class="visibility-select"
              :disabled="row.visibility === PROBLEM_VISIBILITY.CONTEST_EXCLUSIVE"
              :before-change="(value: number) => handleVisibilityChange(row, value)"
            >
              <el-option :value="PROBLEM_VISIBILITY.PUBLIC" label="公开" />
              <el-option :value="PROBLEM_VISIBILITY.PRIVATE" label="私有" />
              <el-option :value="PROBLEM_VISIBILITY.CONTEST_EXCLUSIVE" label="比赛专属" disabled />
            </AsyncSelect>
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="128" align="center">
          <template #default="{ row }">
            <x-flex class="row-actions" :wrap="false" :size="8" justify="center">
              <el-tooltip content="编辑" placement="top">
                <el-button link type="primary" icon="Edit" @click="handleUpdate(row)">编辑</el-button>
              </el-tooltip>
              <el-tooltip content="测试用例" placement="top">
                <el-button link type="primary" icon="Files" @click="handleTestCase(row)">测试用例</el-button>
              </el-tooltip>
              <el-tooltip content="删除" placement="top">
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
          v-model:current-page="queryParams.pageNo"
          v-model:page-size="queryParams.pageSize"
          class="pagination"
          :total="total"
          :page-sizes="[15, 25, 50]"
          :pager-count="5"
          background
          layout="total, sizes, prev, pager, next"
          @current-change="syncAndLoad"
          @size-change="handleQuery"
        />
      </template>
    </el-card>

    <el-dialog
      title="添加远程题目"
      width="min(640px, calc(100vw - 32px))"
      align-center
      :model-value="remoteVisible"
      :close-on-click-modal="!remoteLoading"
      :close-on-press-escape="!remoteLoading"
      :show-close="!remoteLoading"
      append-to-body
      @update:model-value="remoteVisible = $event"
    >
      <el-form
        ref="remoteFormRef"
        class="remote-problem-form"
        label-position="top"
        hide-required-asterisk
        :model="remoteForm"
        :rules="remoteRules"
        :disabled="remoteLoading"
        @submit.prevent="onFetchRemoteProblem"
      >
        <el-form-item label="平台" prop="platform">
          <el-radio-group v-model="remoteForm.platform" class="remote-platforms" @change="onRemotePlatformChange">
            <el-radio v-for="item in remotePlatforms" :key="item.value" border :value="item.value">
              {{ item.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="题目标识" prop="problemId">
          <el-input
            v-model="remoteForm.problemId"
            maxlength="128"
            clearable
            :placeholder="remotePlatform.placeholder"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="remoteLoading" @click="remoteVisible = false">取消</el-button>
        <el-button type="primary" icon="Download" :loading="remoteLoading" @click="onFetchRemoteProblem">
          {{ remoteLoading ? '正在读取' : '导入' }}
        </el-button>
      </template>
    </el-dialog>
  </x-flex>
</template>

<script lang="ts" setup>
//import
import modal from '@/plugins/modal';
import { useAsyncChange } from '@/hooks/async/useAsyncChange';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import { useLoading } from '@/hooks/async/useLoading';
import AsyncSelect from '@/components/common/AsyncSelect.vue';
import { PROBLEM_DIFFICULTIES, PROBLEM_VISIBILITY } from '@/constants/problem';
import { computed, ref, onMounted, onBeforeUnmount, watch } from 'vue';
import { ElMessage } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { fetchRemoteProblem, getAdminProblemList, deleteProblemByIds, updateProblemVisibility } from '@/api/problem';
import type { RemoteProblemRequest, AdminProblemVO } from '@/types/problem';
import { useRemoteProblemStore } from '@/stores/remoteProblem';
import { useRouter, useRoute } from 'vue-router';

//data
const router = useRouter();
const route = useRoute();
const problemList = ref<AdminProblemVO[]>([]);
const { ids: problemIds, multiple, handleSelectionChange } = useTableSelection((row: AdminProblemVO) => row.id);
const total = ref(0);
const { pending, beforeChange: remove } = useAsyncChange();
const { loading, withLoading } = useLoading();
const difficultyByValue = Object.fromEntries(
  PROBLEM_DIFFICULTIES.map(item => [item.value, item]),
);
const remoteStore = useRemoteProblemStore();
const remoteVisible = ref(false);
const remoteLoading = ref(false);
const remoteFormRef = ref<FormInstance>();
const remoteForm = ref<RemoteProblemRequest>({ platform: 'luogu', problemId: '' });
const remotePlatforms = [
  { value: 'luogu', label: '洛谷', placeholder: '例如 P1002' },
  { value: 'leetcode', label: '力扣', placeholder: '例如 two-sum' },
  { value: 'atcoder', label: 'AtCoder', placeholder: '例如 abc480_a 或 abc480/abc480_a' },
  { value: 'codeforces', label: 'Codeforces', placeholder: '例如 2194A' },
  { value: 'nowcoder', label: '牛客', placeholder: '题库 NC326157，比赛 142115/A' },
];
const remotePlatform = computed(() => remotePlatforms.find(item => item.value === remoteForm.value.platform)!);
const remoteRules: FormRules<RemoteProblemRequest> = {
  platform: [{ required: true, message: '请选择题目平台', trigger: 'change' }],
  problemId: [
    { required: true, message: '请输入题号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_/-]{1,128}$/, message: '请输入题目标识，不支持完整网址', trigger: 'blur' },
  ],
};
let disposed = false;

const defaults = {
  keyword: null as string | null,
  visibility: null as number | null,
  difficulty: null as number | null,
  pageNo: 1,
  pageSize: 15,
};

const parseFromUrl = () => {
  const { query } = route;
  return {
    keyword: (query.keyword as string) || defaults.keyword,
    visibility: query.visibility ? Number(query.visibility) : defaults.visibility,
    difficulty: query.difficulty ? Number(query.difficulty) : defaults.difficulty,
    pageNo: query.pageNo ? Number(query.pageNo) : defaults.pageNo,
    pageSize: query.pageSize ? Number(query.pageSize) : defaults.pageSize,
  };
};

const syncToUrl = (params: typeof defaults) => {
  const query = Object.entries(params).reduce((acc, [key, value]) => {
    if (value !== null && value !== undefined && value !== '' && value !== defaults[key as keyof typeof defaults]) {
      acc[key] = String(value);
    }
    return acc;
  }, {} as Record<string, string>);
  router.replace({ query: Object.keys(query).length ? query : undefined });
};

const queryParams = ref(parseFromUrl());

//methods
const getList = () => withLoading(async () => {
  try {
    const { data } = await getAdminProblemList(queryParams.value);
    problemList.value = data.data.records;
    total.value = data.data.total;
  } catch {
    // 请求层已提示查询失败，保留当前列表
  }
});

const syncAndLoad = () => {
  syncToUrl(queryParams.value);
  return getList();
};

const handleQuery = () => {
  queryParams.value.pageNo = 1;
  return syncAndLoad();
};

const resetQuery = () => {
  queryParams.value = { ...defaults };
  return syncAndLoad();
};

const onOpenRemoteProblem = () => {
  remoteVisible.value = true;
};

const onRemotePlatformChange = () => {
  remoteForm.value.problemId = '';
  remoteFormRef.value?.clearValidate('problemId');
};

const onFetchRemoteProblem = async () => {
  if (!remoteFormRef.value || remoteLoading.value) {
    return;
  }
  remoteLoading.value = true;
  try {
    remoteForm.value.problemId = remoteForm.value.problemId.trim();
    const valid = await remoteFormRef.value.validate(() => {});
    if (!valid || disposed) {
      return;
    }
    const response = await fetchRemoteProblem({ ...remoteForm.value });
    if (disposed) {
      return;
    }
    remoteStore.draft = response.data.data;
    await router.push({ path: '/admin/problem/add', query: { remote: '1' } });
  } catch {
    // 请求层统一提示失败，保留题号供用户重试
  } finally {
    if (!disposed) {
      remoteLoading.value = false;
    }
  }
};

const getVisibilityText = (visibility: number) => {
  switch (visibility) {
    case PROBLEM_VISIBILITY.PUBLIC: return '公开题目';
    case PROBLEM_VISIBILITY.PRIVATE: return '私有题目';
    case PROBLEM_VISIBILITY.CONTEST_EXCLUSIVE: return '比赛专用';
    default: return '未知';
  }
};

const handleAdd = () => {
  router.push('/admin/problem/add');
};

const handleUpdate = (row: AdminProblemVO) => {
  router.push(`/admin/problem/edit/${row.id}`);
};

const handleTestCase = (row: AdminProblemVO) => {
  router.push(`/admin/problem/${row.id}/testcases`);
};

const handleDelete = (row?: AdminProblemVO) => remove(async () => {
  const ids = row ? [row.id] : problemIds.value;
  if (!ids.length) {
    return false;
  }
  await modal.confirm(`是否确认删除题目编号为 "${ids.join(', ')}" 的数据项？`, '删除确认', '删除');
  const response = await deleteProblemByIds(ids);
  ElMessage.success(response.data.msg);
  await getList();
});

const handleVisibilityChange = async (row: AdminProblemVO, newVisibility: number) => {
  await modal.confirm(
    `确认将题目 "${row.title}" 的权限从 "${getVisibilityText(row.visibility)}" 修改为 "${getVisibilityText(newVisibility)}" 吗？`,
    '权限修改确认',
  );
  const response = await updateProblemVisibility(row.id, newVisibility);
  ElMessage.success(response.data.msg);
};

watch(
  () => route.query,
  () => {
    const newParams = parseFromUrl();
    const hasChanged = Object.keys(newParams).some(
      key => newParams[key as keyof typeof newParams] !== queryParams.value[key as keyof typeof queryParams.value],
    );
    if (hasChanged) {
      Object.assign(queryParams.value, newParams);
      getList();
    }
  },
);

onMounted(() => {
  syncAndLoad();
});

onBeforeUnmount(() => {
  disposed = true;
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.visibility-select {
  width: 104px;
}

.remote-problem-form {
  padding-top: 8px;
}

.remote-platforms {
  width: 100%;
  gap: 8px;
}

.remote-platforms :deep(.el-radio) {
  flex: 1 1 100px;
  margin-right: 0;
  padding: 0 12px;
}

.remote-problem-form :deep(.el-form-item:last-child) {
  margin-bottom: 0;
}

@media (max-width: 600px) {
  .remote-platforms :deep(.el-radio) {
    flex-basis: calc(50% - 4px);
  }
}
</style>
