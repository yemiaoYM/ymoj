<template>
  <x-flex class="admin-list-page contest-user-management" vertical :size="16">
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
          <el-form-item label="关键词" prop="keyword">
            <el-input v-model="queryParams.keyword" placeholder="用户名、昵称或学校" clearable />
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
          <x-flex class="contest-user-header" align="center" :size="10" :wrap="false">
            <el-text tag="b" type="primary" size="large">参赛人员</el-text>
            <el-text v-if="contestInfo" class="contest-title" type="info" truncated>
              {{ contestInfo.title }}
            </el-text>
            <el-tag
              v-if="contestInfo"
              effect="plain"
              :type="getVisibilityTagType(contestInfo.visibility)"
            >
              {{ getVisibilityText(contestInfo.visibility) }}
            </el-tag>
          </x-flex>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-button
              type="primary"
              plain
              icon="Plus"
              :disabled="buttonLoading"
              @click="onOpenAdd"
            >
              添加人员
            </el-button>
            <el-button
              type="danger"
              plain
              icon="Delete"
              :disabled="multiple || loading || buttonLoading"
              @click="onRemove()"
            >
              移除
            </el-button>
            <el-tooltip content="返回比赛列表" placement="top">
              <el-button circle icon="ArrowLeft" @click="onBack">返回比赛列表</el-button>
            </el-tooltip>
            <el-tooltip content="刷新" placement="top">
              <el-button circle icon="Refresh" :disabled="loading" @click="getList">刷新</el-button>
            </el-tooltip>
          </x-flex>
        </x-flex>
      </template>

      <el-table
        v-loading="loading"
        :data="userList"
        height="100%"
        row-key="userId"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="48" align="center" />
        <el-table-column label="用户 ID" prop="userId" width="92" align="center" />
        <el-table-column label="用户名" prop="username" min-width="140" show-overflow-tooltip />
        <el-table-column label="昵称" prop="nickname" min-width="140" show-overflow-tooltip />
        <el-table-column label="学校" prop="school" min-width="160" show-overflow-tooltip />
        <el-table-column label="角色" width="116" align="center">
          <template #default="{ row }">{{ ROLE_LABELS[(row as ContestUserTableVO).role] }}</template>
        </el-table-column>
        <el-table-column label="账号状态" width="96" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" effect="dark">
              {{ row.status === 1 ? '正常' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="比赛提交数" prop="submissionCount" width="104" align="right" />
        <el-table-column label="加入时间" prop="joinedTime" min-width="172" show-overflow-tooltip />
        <el-table-column label="操作" fixed="right" width="84" align="center">
          <template #default="{ row }">
            <x-flex class="row-actions" :wrap="false" :size="8" justify="center">
              <el-tooltip content="移除" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Delete"
                  :disabled="buttonLoading || loading"
                  @click="onRemove(row)"
                >
                  移除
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
      v-model="addDialogVisible"
      title="添加参赛人员"
      width="min(520px, calc(100vw - 32px))"
      align-center
      :close-on-click-modal="false"
      :close-on-press-escape="!buttonLoading"
      :show-close="!buttonLoading"
      append-to-body
    >
      <x-flex vertical :size="12">
        <el-input
          v-model="usernameInput"
          type="textarea"
          :rows="6"
          :disabled="buttonLoading"
          placeholder="输入用户名，支持换行、逗号或空格分隔（单次最多 200 人）"
          @input="batchResult = null"
        />
        <x-flex v-if="batchResult" class="batch-result" vertical :size="8">
          <el-text type="info">
            已新增 {{ batchResult.addedCount }} 人
            <template v-if="batchResult.existingUsernames.length">
              ，已存在 {{ batchResult.existingUsernames.length }} 人
            </template>
            <template v-if="batchResult.notFoundUsernames.length">
              ，未找到 {{ batchResult.notFoundUsernames.length }} 人
            </template>
          </el-text>
          <el-text v-if="batchResult.existingUsernames.length" type="warning">
            已在名单：{{ batchResult.existingUsernames.join('、') }}
          </el-text>
          <el-text v-if="batchResult.notFoundUsernames.length" type="danger">
            未找到账号：{{ batchResult.notFoundUsernames.join('、') }}
          </el-text>
        </x-flex>
      </x-flex>
      <template #footer>
        <el-button :disabled="buttonLoading" @click="addDialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :disabled="!parsedUsernames.length"
          :loading="buttonLoading"
          @click="onSubmitAdd"
        >
          添加
        </el-button>
      </template>
    </el-dialog>
  </x-flex>
</template>

<script setup lang="ts">
import modal from '@/plugins/modal';
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, type FormInstance } from 'element-plus';
import { CONTEST_VISIBILITY } from '@/constants/contest';
import { ROLE_LABELS } from '@/constants/role';
import { useAsyncChange } from '@/hooks/async/useAsyncChange';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import {
  addContestUsers,
  getAdminContestById,
  getAdminContestUsers,
  removeContestUsers,
} from '@/api/contest';
import type {
  AdminContestUserPageQuery,
  AdminContestVO,
  ContestUserBatchResultVO,
  ContestUserTableVO,
} from '@/types/contest';

const MAX_BATCH_USERS = 200;

const route = useRoute();
const router = useRouter();
const contestId = ref(0);
const contestInfo = ref<AdminContestVO | null>(null);
const userList = ref<ContestUserTableVO[]>([]);
const total = ref(0);
const queryFormRef = ref<FormInstance>();
const queryParams = ref<AdminContestUserPageQuery>({
  keyword: null,
  pageNo: 1,
  pageSize: 15,
});
const { ids: selectedUserIds, multiple, handleSelectionChange } = useTableSelection(
  (row: ContestUserTableVO) => row.userId,
);
const { loading, withLoading } = useLoading();
const { pending: buttonLoading, beforeChange: runAction } = useAsyncChange();
const addDialogVisible = ref(false);
const usernameInput = ref('');
const batchResult = ref<ContestUserBatchResultVO | null>(null);

const parsedUsernames = computed(() => {
  const seen = new Set<string>();
  const result: string[] = [];
  for (const token of usernameInput.value.split(/[\s,，;；]+/)) {
    const trimmed = token.trim();
    if (trimmed && !seen.has(trimmed)) {
      seen.add(trimmed);
      result.push(trimmed);
    }
  }
  return result;
});

const getVisibilityText = (visibility: number) => {
  switch (visibility) {
    case CONTEST_VISIBILITY.PUBLIC:
      return '公开';
    case CONTEST_VISIBILITY.PASSWORD:
      return '密码';
    case CONTEST_VISIBILITY.PRIVATE:
      return '私有';
    default:
      return '未知';
  }
};

const getVisibilityTagType = (visibility: number) => {
  switch (visibility) {
    case CONTEST_VISIBILITY.PUBLIC:
      return 'success';
    case CONTEST_VISIBILITY.PASSWORD:
      return 'warning';
    case CONTEST_VISIBILITY.PRIVATE:
      return 'info';
    default:
      return 'info';
  }
};

const loadContestInfo = async () => {
  try {
    const response = await getAdminContestById(contestId.value);
    contestInfo.value = response.data.data;
  } catch {
    // 请求层已提示查询失败
  }
};

const getList = () => withLoading(async () => {
  try {
    const response = await getAdminContestUsers(contestId.value, queryParams.value);
    userList.value = response.data.data.records;
    total.value = response.data.data.total;
  } catch {
    // 请求层已提示查询失败，保留当前列表
  }
});

const handleQuery = () => {
  queryParams.value.pageNo = 1;
  return getList();
};

const { resetQuery } = useSearchReset(queryFormRef, queryParams, 15, getList);

const onBack = () => {
  router.push('/admin/contest/list');
};

const onOpenAdd = () => {
  usernameInput.value = '';
  batchResult.value = null;
  addDialogVisible.value = true;
};

const onSubmitAdd = async () => {
  const usernames = parsedUsernames.value;
  if (!usernames.length) {
    ElMessage.warning('请输入至少一个用户名');
    return;
  }
  if (usernames.length > MAX_BATCH_USERS) {
    ElMessage.warning(`单次最多添加 ${MAX_BATCH_USERS} 名参赛人员`);
    return;
  }
  const saved = await runAction(async () => {
    const response = await addContestUsers(contestId.value, { usernames });
    const summary = response.data.data;
    if (!summary.existingUsernames.length && !summary.notFoundUsernames.length) {
      ElMessage.success(`已添加 ${summary.addedCount} 名参赛人员`);
      addDialogVisible.value = false;
      usernameInput.value = '';
      batchResult.value = null;
      return;
    }
    batchResult.value = summary;
    if (summary.addedCount > 0) {
      ElMessage.success(`已添加 ${summary.addedCount} 名参赛人员，部分用户名已跳过或未找到`);
    } else {
      ElMessage.warning('未新增参赛人员，请检查用户名清单');
    }
  });
  if (saved && (!batchResult.value || batchResult.value.addedCount > 0)) {
    await getList();
  }
};

const onRemove = async (row?: ContestUserTableVO) => {
  const ids = row ? [row.userId] : selectedUserIds.value;
  if (!ids.length) {
    return;
  }
  const message = row
    ? `确认移除参赛人员 "${row.username}" 吗？移除后将收回参赛资格，已有提交与榜单记录保留。`
    : `确认移除选中的 ${ids.length} 名参赛人员吗？移除后将收回参赛资格，已有提交与榜单记录保留。`;
  const saved = await runAction(async () => {
    await modal.confirm(message, '移除确认', '移除');
    await removeContestUsers(contestId.value, ids);
    ElMessage.success('移除成功');
  });
  if (saved) {
    await getList();
  }
};

onMounted(() => {
  contestId.value = Number(route.params.id);
  if (contestId.value) {
    loadContestInfo();
    getList();
  }
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.contest-user-header {
  min-width: 0;
}

.contest-title {
  max-width: 280px;
}

.batch-result {
  padding: 10px 12px;
  border-radius: 6px;
  background-color: var(--el-fill-color-light);
  word-break: break-word;
}
</style>
