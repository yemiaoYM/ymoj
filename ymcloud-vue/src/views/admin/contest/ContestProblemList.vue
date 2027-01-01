<template>
  <x-flex class="admin-list-page contest-problem-management" vertical :size="16">
    <el-card class="list-card">
      <template #header>
        <x-flex align="center" justify="space-between">
          <x-flex align="center" :size="10">
            <el-text tag="b" type="primary" size="large">比赛题目</el-text>
            <el-tag type="info" effect="plain">
              {{ contestProblemList.length }} / {{ MAX_CONTEST_PROBLEMS }}
            </el-tag>
            <el-tag v-if="!loading && structureLocked" type="info" effect="plain">结构已锁定</el-tag>
          </x-flex>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-button
              type="primary"
              plain
              icon="Plus"
              :disabled="structureLocked || loading || buttonLoading || contestProblemList.length >= MAX_CONTEST_PROBLEMS"
              :loading="problemSearchLoading"
              @click="handleAddProblem"
            >
              添加题目
            </el-button>
            <el-button
              plain
              icon="Sort"
              :disabled="structureLocked || loading || buttonLoading || contestProblemList.length < 2"
              @click="onOpenOrder"
            >
              调整顺序
            </el-button>
            <el-button
              type="danger"
              plain
              icon="Delete"
              :disabled="structureLocked || multiple || loading || buttonLoading"
              @click="handleDeleteProblem()"
            >
              移除
            </el-button>
            <el-tooltip content="返回比赛列表" placement="top">
              <el-button circle icon="ArrowLeft" @click="handleBack">返回比赛列表</el-button>
            </el-tooltip>
            <el-tooltip content="刷新" placement="top">
              <el-button circle icon="Refresh" :disabled="loading" @click="getList">刷新</el-button>
            </el-tooltip>
          </x-flex>
        </x-flex>
      </template>

      <el-table
        v-loading="loading"
        :data="contestProblemList"
        height="100%"
        row-key="id"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="48" align="center" />
        <el-table-column label="题号" width="84" align="center">
          <template #default="{ row }">
            <el-tag effect="dark">{{ row.displayId }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="比赛标题" prop="displayTitle" min-width="200" show-overflow-tooltip />
        <el-table-column label="原题号" prop="problemDisplayId" min-width="116" show-overflow-tooltip />
        <el-table-column label="原题标题" prop="problemDisplayTitle" min-width="200" show-overflow-tooltip />
        <el-table-column label="气球" width="84" align="center">
          <template #default="{ row }">
            <el-icon :size="24" :color="row.color || undefined"><Balloon /></el-icon>
          </template>
        </el-table-column>
        <el-table-column label="作者" prop="authorUsername" min-width="116" show-overflow-tooltip />
        <el-table-column label="操作" fixed="right" width="96" align="center">
          <template #default="{ row }">
            <x-flex class="row-actions" :wrap="false" :size="8" justify="center">
              <el-tooltip content="编辑" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Edit"
                  :disabled="buttonLoading"
                  @click="handleEditProblem(row)"
                >
                  编辑
                </el-button>
              </el-tooltip>
              <el-tooltip content="移除" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Delete"
                  :disabled="structureLocked || buttonLoading || loading"
                  @click="handleDeleteProblem(row)"
                >
                  移除
                </el-button>
              </el-tooltip>
            </x-flex>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog
      v-model="addProblemDialogVisible"
      title="添加题目"
      width="min(1120px, calc(100vw - 32px))"
      align-center
      :close-on-click-modal="false"
      :close-on-press-escape="!buttonLoading"
      :show-close="!buttonLoading"
      append-to-body
    >
      <x-flex vertical :size="16">
        <x-flex align="center" :size="12">
          <el-input
            v-model="problemSearchParams.keyword"
            class="problem-keyword"
            clearable
            placeholder="题目标题或题号"
            prefix-icon="Search"
            @keyup.enter="searchProblems(1)"
          />
          <el-select
            v-model="problemSearchParams.difficulty"
            class="problem-difficulty"
            placeholder="全部难度"
            clearable
            aria-label="难度"
          >
            <el-option
              v-for="item in PROBLEM_DIFFICULTIES"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
          <el-button type="primary" icon="Search" @click="searchProblems(1)">搜索</el-button>
        </x-flex>
        <x-flex class="problem-selection" :size="16" :wrap="false">
          <el-table
            v-loading="problemSearchLoading"
            class="available-problems"
            height="var(--problem-table-height)"
            :data="availableProblems"
            row-key="id"
          >
            <el-table-column width="46" align="center">
              <template #default="{ row }">
                <el-checkbox
                  :model-value="problemIds.includes(row.id)"
                  :disabled="!problemIds.includes(row.id) && selectedProblems.length >= remainingSlots"
                  :aria-label="`选择 ${row.problemId}`"
                  @change="onSelectProblem(row, $event)"
                />
              </template>
            </el-table-column>
            <el-table-column label="展示 ID" prop="problemId" width="120" show-overflow-tooltip />
            <el-table-column label="标题" prop="title" min-width="200" show-overflow-tooltip />
            <el-table-column label="难度" width="96" align="center">
              <template #default="{ row }">
                <el-tag
                  v-if="difficultyByValue[row.difficulty]"
                  effect="dark"
                  :type="difficultyByValue[row.difficulty].type"
                >
                  {{ difficultyByValue[row.difficulty].label }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="作者" prop="authorUsername" width="120" show-overflow-tooltip />
          </el-table>
          <x-flex class="selected-problems" vertical :size="12">
            <el-text>已选题目 ({{ selectedProblems.length }})</el-text>
            <el-scrollbar height="100%">
              <x-flex class="selected-tags" :size="8">
                <el-tag
                  v-for="problem in selectedProblems"
                  :key="problem.id"
                  effect="dark"
                  closable
                  disable-transitions
                  @close="onSelectProblem(problem, false)"
                >
                  {{ problem.problemId }} · {{ problem.title }}
                </el-tag>
              </x-flex>
            </el-scrollbar>
          </x-flex>
        </x-flex>
      </x-flex>
      <template #footer>
        <x-flex class="problem-dialog-footer" align="center" justify="space-between" :size="12">
          <el-pagination
            background
            layout="total, prev, pager, next"
            :page-size="problemSearchParams.pageSize"
            :current-page="problemSearchParams.pageNo"
            :total="problemSearchTotal"
            :pager-count="5"
            @update:current-page="searchProblems"
          />
          <x-flex :size="8">
            <el-button :disabled="buttonLoading" @click="addProblemDialogVisible = false">取消</el-button>
            <el-button
              type="primary"
              :disabled="problemIds.length === 0 || selectedProblems.length > remainingSlots"
              :loading="buttonLoading"
              @click="confirmAddProblems"
            >
              添加
            </el-button>
          </x-flex>
        </x-flex>
      </template>
    </el-dialog>

    <el-dialog
      v-model="orderDialogVisible"
      title="调整顺序"
      width="min(520px, calc(100vw - 32px))"
      align-center
      :close-on-click-modal="false"
      :close-on-press-escape="!buttonLoading"
      :show-close="!buttonLoading"
      append-to-body
    >
      <el-scrollbar max-height="55vh">
        <x-flex
          v-for="(problem, index) in orderedProblems"
          :key="problem.id"
          class="order-row"
          align="center"
          :wrap="false"
        >
          <el-tag effect="dark">{{ String.fromCharCode(65 + index) }}</el-tag>
          <span class="order-title">{{ problem.displayTitle }}</span>
          <el-button
            aria-label="上移"
            icon="ArrowUp"
            :disabled="index === 0 || buttonLoading"
            @click="onMoveProblem(index, -1)"
          />
          <el-button
            aria-label="下移"
            icon="ArrowDown"
            :disabled="index === orderedProblems.length - 1 || buttonLoading"
            @click="onMoveProblem(index, 1)"
          />
        </x-flex>
      </el-scrollbar>
      <template #footer>
        <el-button :disabled="buttonLoading" @click="orderDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="buttonLoading" @click="onSaveOrder">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="editProblemDialogVisible"
      title="编辑比赛题目"
      width="min(480px, calc(100vw - 32px))"
      align-center
      :close-on-click-modal="false"
      :close-on-press-escape="!buttonLoading"
      :show-close="!buttonLoading"
      append-to-body
    >
      <el-form
        ref="editFormRef"
        label-width="80px"
        :model="editingProblem"
        :rules="editProblemRules"
        :disabled="buttonLoading"
      >
        <el-form-item label="题目标题" prop="displayTitle">
          <el-input v-model="editingProblem.displayTitle" placeholder="在比赛中显示的题目标题" />
        </el-form-item>
        <el-form-item label="气球颜色" prop="color">
          <x-flex align="center" :size="12">
            <el-color-picker v-model="editingProblem.color" />
            <el-input v-model="editingProblem.color" class="color-input" placeholder="#ff4757" />
          </x-flex>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="buttonLoading" @click="editProblemDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="buttonLoading" @click="confirmEditProblem">保存</el-button>
      </template>
    </el-dialog>
  </x-flex>
</template>

<script setup lang="ts">
//import
import modal from '@/plugins/modal';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import { useLoading } from '@/hooks/async/useLoading';
import { MAX_CONTEST_PROBLEMS } from '@/constants/contest';
import { PROBLEM_DIFFICULTIES } from '@/constants/problem';
import { computed, ref, onMounted } from 'vue';
import { ElMessage } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import type { AdminContestProblemVO, ContestProblemPageQuery } from '@/types/contest';
import type { AdminProblemVO } from '@/types/problem';
import {
  getAdminContestProblems,
  getAdminContestById,
  getAvailableProblemsForContest,
  addProblemsToContest,
  updateContestProblem,
  removeContestProblems,
  reorderContestProblems,
} from '@/api/contest';
import { useRoute, useRouter } from 'vue-router';
import { useAsyncChange } from '@/hooks/async/useAsyncChange';
import { Balloon } from '@vicons/ionicons5';

//data
const route = useRoute();
const router = useRouter();
const contestId = ref(0);
const contestProblemList = ref<AdminContestProblemVO[]>([]);
const { ids: contestProblemIds, multiple, handleSelectionChange } = useTableSelection((row: AdminContestProblemVO) => row.id);
const { loading, withLoading } = useLoading();
const structureLocked = ref(true);
const difficultyByValue = Object.fromEntries(
  PROBLEM_DIFFICULTIES.map(item => [item.value, item]),
);
const addProblemDialogVisible = ref(false);
const availableProblems = ref<AdminProblemVO[]>([]);
const selectedProblems = ref<AdminProblemVO[]>([]);
const problemIds = computed(() => selectedProblems.value.map(problem => problem.id));
const remainingSlots = computed(() => Math.max(0, MAX_CONTEST_PROBLEMS - contestProblemList.value.length));
const { pending: buttonLoading, beforeChange: runAction } = useAsyncChange();
const orderDialogVisible = ref(false);
const orderedProblems = ref<AdminContestProblemVO[]>([]);
const problemSearchLoading = ref(false);
const problemSearchTotal = ref(0);
const editProblemDialogVisible = ref(false);
const editingProblem = ref<Pick<AdminContestProblemVO, 'id' | 'displayTitle'> & { color: string }>({
  id: 0,
  displayTitle: '',
  color: '',
});
const editFormRef = ref<FormInstance>();

const problemSearchParams = ref<ContestProblemPageQuery>({
  keyword: '',
  difficulty: undefined,
  pageNo: 1,
  pageSize: 10,
});

const editProblemRules: FormRules<typeof editingProblem.value> = {
  displayTitle: [
    { required: true, message: '题目标题不能为空', trigger: 'blur' },
    { max: 100, message: '题目标题长度不能超过100个字符', trigger: 'blur' },
  ],
  color: [
    { required: true, message: '气球颜色不能为空', trigger: 'blur' },
  ],
};

//methods
const getList = () => withLoading(async () => {
  try {
    const [problems, contest] = await Promise.all([
      getAdminContestProblems(contestId.value),
      getAdminContestById(contestId.value),
    ]);
    contestProblemList.value = problems.data.data;
    structureLocked.value = contest.data.data.structureLocked;
  } catch {
    // 请求层已提示查询失败，保留当前列表
  }
});

const handleBack = () => {
  router.push('/admin/contest/list');
};

const handleAddProblem = async () => {
  const loaded = await searchProblems(1);
  if (loaded) {
    selectedProblems.value = [];
    addProblemDialogVisible.value = true;
  }
};

const searchProblems = async (pageNo = problemSearchParams.value.pageNo) => {
  problemSearchLoading.value = true;
  try {
    const res = await getAvailableProblemsForContest(contestId.value, { ...problemSearchParams.value, pageNo });
    availableProblems.value = res.data.data.records;
    problemSearchTotal.value = res.data.data.total;
    problemSearchParams.value.pageNo = pageNo;
    return true;
  } catch {
    return false;
  } finally {
    problemSearchLoading.value = false;
  }
};

const onSelectProblem = (problem: AdminProblemVO, selected: boolean | string | number) => {
  if (selected) {
    selectedProblems.value.push(problem);
  } else {
    selectedProblems.value = selectedProblems.value.filter(item => item.id !== problem.id);
  }
};

const confirmAddProblems = async () => {
  const saved = await runAction(async () => {
    await addProblemsToContest(contestId.value, problemIds.value);
  });
  if (saved) {
    addProblemDialogVisible.value = false;
    selectedProblems.value = [];
    getList();
  }
};

const onOpenOrder = () => {
  orderedProblems.value = [...contestProblemList.value];
  orderDialogVisible.value = true;
};

const onMoveProblem = (index: number, offset: number) => {
  const movedProblems = orderedProblems.value.splice(index, 1);
  orderedProblems.value.splice(index + offset, 0, ...movedProblems);
};

const onSaveOrder = async () => {
  const saved = await runAction(async () => {
    await reorderContestProblems(
      contestId.value,
      orderedProblems.value.map(item => item.id),
    );
  });
  if (saved) {
    orderDialogVisible.value = false;
    getList();
  }
};

const handleEditProblem = (row: AdminContestProblemVO) => {
  editingProblem.value = {
    id: row.id,
    displayTitle: row.displayTitle,
    color: row.color ?? '',
  };
  editProblemDialogVisible.value = true;
};

const confirmEditProblem = async () => {
  const form = editFormRef.value;
  if (!form) {
    return;
  }
  const saved = await runAction(async () => {
    await form.validate();
    const response = await updateContestProblem(
      contestId.value,
      editingProblem.value.id,
      editingProblem.value.displayTitle,
      editingProblem.value.color,
    );
    ElMessage.success(response.data.msg);
  });
  if (saved) {
    editProblemDialogVisible.value = false;
    getList();
  }
};

const handleDeleteProblem = async (row?: AdminContestProblemVO) => {
  const ids = row ? [row.id] : contestProblemIds.value;
  if (!ids.length) {
    return;
  }
  const saved = await runAction(async () => {
    await modal.confirm(
      `确认将题目 "${ids.join(', ')}" 从比赛中移除吗？`,
      '移除确认',
      '移除',
    );
    const res = await removeContestProblems(contestId.value, ids);
    ElMessage.success(res.data.msg);
  });
  if (saved) {
    getList();
  }
};

onMounted(() => {
  contestId.value = Number(route.params.id);
  if (contestId.value) {
    getList();
  }
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
:deep(.el-color-picker) {
  height: 32px;
}

:deep(.el-color-picker__trigger) {
  width: 32px;
  height: 32px;
}

.color-input {
  width: 120px;
}

.problem-keyword {
  flex: 1;
  min-width: 180px;
}

.problem-difficulty {
  width: 140px;
}

.problem-selection {
  --problem-table-height: min(540px, calc(92dvh - 180px));
  height: var(--problem-table-height);
}

.available-problems {
  flex: 1;
  min-width: 0;
}

.selected-problems {
  width: 280px;
  min-height: 0;
  flex-shrink: 0;
  padding-left: 16px;
  border-left: 1px solid var(--el-border-color-lighter);
}

.selected-tags {
  padding-right: 12px;
}

.selected-tags .el-tag {
  max-width: 100%;
  height: auto;
  min-height: 28px;
}

.selected-tags :deep(.el-tag__content) {
  white-space: normal;
  overflow-wrap: anywhere;
}

.problem-dialog-footer .el-button {
  margin-left: 0;
}

.order-row {
  padding: 8px 0;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.order-title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-row .el-button {
  margin-left: 0;
}

@media (max-width: 760px) {
  /* 窄屏覆盖 XFlex 的内联方向，已选区移到表格下方 */
  .problem-selection {
    --problem-table-height: min(540px, calc(92dvh - 350px));
    flex-direction: column !important;
    height: auto;
  }

  .available-problems {
    flex: none;
  }

  .selected-problems {
    width: 100%;
    height: 120px;
    padding-left: 0;
    border-left: 0;
  }
}

@media (max-width: 600px) {
  .problem-keyword {
    flex-basis: 100%;
  }

  .problem-difficulty {
    flex: 1;
  }

  /* 窄屏覆盖 XFlex 的内联对齐，让换行后的操作区靠右 */
  .problem-dialog-footer {
    justify-content: flex-end !important;
  }
}
</style>
