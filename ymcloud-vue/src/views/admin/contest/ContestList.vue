<template>
  <x-flex class="admin-list-page contest-management" vertical :size="16">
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
            <el-input v-model="queryParams.keyword" placeholder="比赛标题或创建者" clearable />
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
          <el-text tag="b" type="primary" size="large">比赛列表</el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-button type="primary" plain icon="Plus" @click="handleAdd">创建比赛</el-button>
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
        :data="contestList"
        height="100%"
        row-key="id"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="48" align="center" />
        <el-table-column label="ID" prop="id" width="76" align="center" />
        <el-table-column label="比赛标题" prop="title" min-width="200" show-overflow-tooltip />
        <el-table-column label="创建者" prop="creatorUsername" min-width="116" show-overflow-tooltip />
        <el-table-column label="赛制" width="88" align="center">
          <template #default="{ row }">
            <el-tag :type="getModeTagType(row.mode)" effect="dark">
              {{ getModeText(row.mode) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="92" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusTagType(row)" effect="dark">
              {{ getContestStatus(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="开始时间" prop="startTime" min-width="172" show-overflow-tooltip />
        <el-table-column label="结束时间" prop="endTime" min-width="172" show-overflow-tooltip />
        <el-table-column label="时长(分钟)" prop="duration" width="96" align="right" />
        <el-table-column label="访问权限" width="116" align="center">
          <template #default="{ row }">
            <AsyncSelect
              v-model="row.visibility"
              class="visibility-select"
              :before-change="(value: number) => handleVisibilityChange(row, value)"
            >
              <el-option :value="CONTEST_VISIBILITY.PUBLIC" label="公开" />
              <el-option :value="CONTEST_VISIBILITY.PASSWORD" label="密码" />
              <el-option :value="CONTEST_VISIBILITY.PRIVATE" label="私有" />
            </AsyncSelect>
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="176" align="center">
          <template #default="{ row }">
            <x-flex class="row-actions" :wrap="false" :size="8" justify="center">
              <el-tooltip content="编辑" placement="top">
                <el-button link type="primary" icon="Edit" @click="handleUpdate(row)">编辑</el-button>
              </el-tooltip>
              <el-tooltip content="管理题目" placement="top">
                <el-button link type="primary" icon="List" @click="handleManageProblems(row)">管理题目</el-button>
              </el-tooltip>
              <el-tooltip content="参赛人员" placement="top">
                <el-button link type="primary" icon="User" @click="handleManageUsers(row)">参赛人员</el-button>
              </el-tooltip>
              <el-tooltip content="克隆" placement="top">
                <el-button link type="primary" icon="CopyDocument" @click="handleClone(row)">克隆</el-button>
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
          @current-change="getList"
          @size-change="handleQuery"
        />
      </template>
    </el-card>

    <CloneContestDialog
      v-model="cloneVisible"
      :source-id="cloneSource.id"
      :title="cloneSource.title"
      @created="getList"
    />
  </x-flex>
</template>

<script lang="ts" setup>
//import
import modal from '@/plugins/modal';
import { useAsyncChange } from '@/hooks/async/useAsyncChange';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import type { AdminContest, ContestPageQuery } from '@/types/contest';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import { useLoading } from '@/hooks/async/useLoading';
import { CONTEST_VISIBILITY, CONTEST_MODE } from '@/constants/contest';
import AsyncSelect from '@/components/common/AsyncSelect.vue';
import CloneContestDialog from '@/components/admin/CloneContestDialog.vue';
import { ref, onMounted } from 'vue';
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus';
import { useRouter } from 'vue-router';
import { getAdminContestList, deleteContestByIds, updateContestVisibility } from '@/api/contest';

//data
const router = useRouter();
const contestList = ref<AdminContest[]>([]);
const { ids: contestIds, multiple, handleSelectionChange } = useTableSelection((row: AdminContest) => row.id);
const total = ref(0);
const { pending, beforeChange: remove } = useAsyncChange();
const { loading, withLoading } = useLoading();
const cloneVisible = ref(false);
const cloneSource = ref({ id: 0, title: '' });
const queryFormRef = ref<FormInstance>();
const queryParams = ref<ContestPageQuery>({
  keyword: null,
  pageNo: 1,
  pageSize: 15,
});

//methods
const getList = () => withLoading(async () => {
  try {
    const { data } = await getAdminContestList(queryParams.value);
    contestList.value = data.data.records;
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

const getModeText = (mode: number) => {
  switch (mode) {
    case CONTEST_MODE.ACM: return 'ACM';
    case CONTEST_MODE.OI: return 'OI';
    case CONTEST_MODE.IOI: return 'IOI';
    default: return '未知';
  }
};

const getModeTagType = (mode: number) => {
  switch (mode) {
    case CONTEST_MODE.ACM: return 'primary';
    case CONTEST_MODE.OI: return 'success';
    case CONTEST_MODE.IOI: return 'warning';
    default: return 'primary';
  }
};

const getContestStatus = (contest: AdminContest) => {
  const now = new Date();
  const startTime = new Date(contest.startTime);
  const endTime = new Date(contest.endTime);
  if (now < startTime) {
    return '未开始';
  }
  if (now < endTime) {
    return '进行中';
  }
  return '已结束';
};

const getStatusTagType = (contest: AdminContest) => {
  const status = getContestStatus(contest);
  switch (status) {
    case '未开始': return 'info';
    case '进行中': return 'success';
    case '已结束': return 'danger';
    default: return 'info';
  }
};

const getVisibilityText = (visibility: number) => {
  switch (visibility) {
    case CONTEST_VISIBILITY.PUBLIC: return '公开';
    case CONTEST_VISIBILITY.PASSWORD: return '密码';
    case CONTEST_VISIBILITY.PRIVATE: return '私有';
    default: return '未知';
  }
};

const handleAdd = () => {
  router.push('/admin/contest/add');
};

const handleUpdate = (row: AdminContest) => {
  router.push(`/admin/contest/edit/${row.id}`);
};

const handleManageProblems = (row: AdminContest) => {
  router.push(`/admin/contest/${row.id}/problems`);
};

const handleManageUsers = (row: AdminContest) => {
  router.push(`/admin/contest/${row.id}/users`);
};

const handleClone = (row: AdminContest) => {
  cloneSource.value = { id: row.id, title: row.title };
  cloneVisible.value = true;
};

const handleDelete = (row?: AdminContest) => remove(async () => {
  const ids = row ? [row.id] : contestIds.value;
  if (!ids.length) {
    return false;
  }
  await modal.confirm(`是否确认删除比赛编号为 "${ids.join(', ')}" 的数据项？`, '删除确认', '删除');
  const response = await deleteContestByIds(ids);
  ElMessage.success(response.data.msg);
  await getList();
});

const handleVisibilityChange = async (row: AdminContest, newVisibility: number) => {
  let password: string | null = null;
  if (newVisibility === CONTEST_VISIBILITY.PASSWORD) {
    const result = await ElMessageBox.prompt(
      `将比赛 "${row.title}" 设置为密码比赛需要设置访问密码：`,
      '设置比赛密码',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputType: 'password',
        inputPlaceholder: '请输入5-20位密码',
        inputValidator: (value: string) => {
          if (!value || value.trim() === '') {
            return '密码不能为空';
          }
          if (value.length < 5 || value.length > 20) {
            return '密码长度应为5-20位';
          }
          return true;
        },
      },
    );
    password = result.value;
  } else {
    await modal.confirm(
      `确认将比赛 "${row.title}" 的访问权限从 "${getVisibilityText(row.visibility)}" 修改为 "${getVisibilityText(newVisibility)}" 吗？`,
      '权限修改确认',
    );
  }
  const response = await updateContestVisibility(row.id, newVisibility, password);
  ElMessage.success(response.data.msg);
};

onMounted(() => {
  getList();
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.visibility-select {
  width: 88px;
}
</style>
