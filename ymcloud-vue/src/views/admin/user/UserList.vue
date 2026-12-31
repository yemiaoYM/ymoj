<template>
  <x-flex class="admin-list-page user-management" vertical :size="16">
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
          <el-form-item label="用户名" prop="username">
            <el-input v-model="queryParams.username" placeholder="请输入用户名" clearable />
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="queryParams.email" placeholder="请输入邮箱" clearable />
          </el-form-item>
          <el-form-item label="角色" prop="role">
            <el-select
              v-model="queryParams.role"
              class="filter-select"
              placeholder="全部"
              clearable
              :value-on-clear="null"
            >
              <el-option
                v-for="(label, role) in ROLE_LABELS"
                :key="role"
                :label="label"
                :value="role"
              />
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
              <el-option label="正常" :value="1" />
              <el-option label="停用" :value="0" />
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
          <el-text tag="b" type="primary" size="large">用户列表</el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-button
              type="primary"
              plain
              icon="Plus"
              :disabled="buttonLoading"
              @click="handleAdd"
            >
              新增用户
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
        :data="userList"
        height="100%"
        row-key="id"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="48" align="center" />
        <el-table-column label="ID" prop="id" width="84" align="center" />
        <el-table-column label="头像" width="72" align="center">
          <template #default="{ row }">
            <Avatar :src="row.avatar" :size="36" :text="row.username" />
          </template>
        </el-table-column>
        <el-table-column label="用户名" prop="username" min-width="130" show-overflow-tooltip />
        <el-table-column label="邮箱" prop="email" min-width="190" show-overflow-tooltip />
        <el-table-column label="角色" width="110" align="center">
          <template #default="{ row }">{{ ROLE_LABELS[(row as User).role] }}</template>
        </el-table-column>
        <el-table-column label="学校" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ row.school || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="96" align="center">
          <template #default="{ row }">
            <AsyncSwitch
              v-model="row.status"
              active-value="正常"
              inactive-value="停用"
              :before-change="() => handleStatusChange(row)"
            />
          </template>
        </el-table-column>
        <el-table-column label="创建时间" prop="createdTime" min-width="172" show-overflow-tooltip />
        <el-table-column label="操作" fixed="right" width="148" align="center">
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
              <el-tooltip content="重置密码" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Key"
                  :disabled="buttonLoading"
                  @click="handleResetPwd(row)"
                >
                  重置密码
                </el-button>
              </el-tooltip>
              <el-tooltip v-if="userStore.hasRole('ROOT')" content="分配角色" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="UserFilled"
                  :disabled="buttonLoading"
                  @click="handleAssignRole(row)"
                >
                  分配角色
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
      width="min(760px, calc(100vw - 32px))"
      align-center
      :close-on-click-modal="false"
      :close-on-press-escape="!buttonLoading"
      :show-close="!buttonLoading"
      destroy-on-close
      append-to-body
    >
      <el-form
        ref="userFormRef"
        label-width="auto"
        :disabled="buttonLoading"
        :model="userForm"
        :rules="userRules"
      >
        <x-flex vertical :size="16">
          <x-flex :size="16">
            <el-form-item class="dialog-field" label="用户名" prop="username">
              <el-input v-model="userForm.username" placeholder="请输入用户名" />
            </el-form-item>
            <el-form-item class="dialog-field" label="昵称" prop="nickname">
              <el-input v-model="userForm.nickname" placeholder="请输入昵称" />
            </el-form-item>
          </x-flex>

          <x-flex :size="16">
            <el-form-item class="dialog-field" label="邮箱" prop="email">
              <el-input v-model="userForm.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item class="dialog-field" label="性别" prop="sex">
              <el-radio-group v-model="userForm.sex">
                <el-radio value="保密">保密</el-radio>
                <el-radio value="男">男</el-radio>
                <el-radio value="女">女</el-radio>
              </el-radio-group>
            </el-form-item>
          </x-flex>

          <el-form-item label="学校" prop="school">
            <el-input v-model="userForm.school" placeholder="请输入学校" />
          </el-form-item>

          <el-form-item label="个性签名" prop="signature">
            <el-input
              v-model="userForm.signature"
              type="textarea"
              :rows="3"
              placeholder="请输入个性签名"
              maxlength="65535"
              show-word-limit
            />
          </el-form-item>

          <el-form-item label="博客链接" prop="blog">
            <el-input v-model="userForm.blog" placeholder="请输入博客链接" />
          </el-form-item>

          <el-form-item v-if="userForm.id !== null" label="头像" prop="avatar">
            <x-flex class="avatar-row" align="center" :size="12">
              <Avatar :src="userForm.avatar" :text="userForm.username" :size="64" />
              <el-input v-model="userForm.avatar" class="dialog-field" disabled />
              <el-button type="primary" plain @click="userForm.avatar = null">重置头像</el-button>
            </x-flex>
          </el-form-item>

          <el-form-item label="状态" prop="status">
            <el-radio-group v-model="userForm.status">
              <el-radio value="正常">正常</el-radio>
              <el-radio value="停用">停用</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item v-if="userForm.id === null" label="密码" prop="password">
            <el-input
              v-model="userForm.password"
              type="password"
              placeholder="请输入密码"
              show-password
              autocomplete="new-password"
            />
          </el-form-item>
        </x-flex>
      </el-form>

      <template #footer>
        <el-button :disabled="buttonLoading" @click="closeDialog">取消</el-button>
        <el-button type="primary" :loading="buttonLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="roleDialogVisible"
      :title="`分配角色：${roleUser?.username || ''}`"
      width="min(460px, calc(100vw - 32px))"
      align-center
      :close-on-click-modal="false"
      :close-on-press-escape="!buttonLoading"
      :show-close="!buttonLoading"
      destroy-on-close
      append-to-body
    >
      <el-form label-width="80px" :disabled="buttonLoading">
        <el-form-item label="用户角色">
          <el-select v-model="selectedRole" class="full-width" placeholder="请选择角色">
            <el-option
              v-for="(label, role) in ROLE_LABELS"
              :key="role"
              :label="label"
              :value="role"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="buttonLoading" @click="roleDialogVisible = false">取消</el-button>
        <el-button
          v-hasRole="['ROOT']"
          type="primary"
          :loading="buttonLoading"
          @click="handleSaveRole"
        >
          保存
        </el-button>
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
import AsyncSwitch from '@/components/common/AsyncSwitch.vue';
import { ref, reactive, onMounted, nextTick, defineAsyncComponent } from 'vue';
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus';
import { useUserStore } from '@/stores/user';
import { useAsyncChange } from '@/hooks/async/useAsyncChange';
import { PLATFORM_ROLES, ROLE_LABELS, type RoleType } from '@/constants/role';
import type { AdminUserPageQuery, User, UserDTO } from '@/types/user';
import {
  getUserTableList,
  getUserById,
  deleteUserByIds,
  changeUserStatus,
  resetUserPassword,
  addUser,
  updateUser,
  updateUserRole,
} from '@/api/user';
import { copyProperties } from '@/utils/common';

const Avatar = defineAsyncComponent(() => import('@/components/common/Avatar.vue'));

//data
const userStore = useUserStore();
const { pending: buttonLoading, beforeChange: runAction } = useAsyncChange();
const roleDialogVisible = ref(false);
const roleUser = ref<User | null>(null);
const selectedRole = ref<RoleType>('USER');
const queryFormRef = ref<FormInstance>();
const userFormRef = ref<FormInstance>();
const userList = ref<User[]>([]);
const { ids: userIds, multiple, handleSelectionChange } = useTableSelection((row: User) => row.id);
const total = ref(0);
const { loading, withLoading } = useLoading();
const queryParams = ref<AdminUserPageQuery>({
  username: null,
  email: null,
  status: null,
  role: null,
  pageNo: 1,
  pageSize: 15,
});

const { dialog, openDialog, closeDialog } = useDialogState();
const userForm = reactive<UserDTO>({
  id: null,
  username: '',
  nickname: null,
  password: '',
  sex: '保密',
  email: '',
  avatar: null,
  school: null,
  signature: '<p>这个家伙很懒，什么也没写…<p>',
  blog: null,
  status: '正常',
});
const userRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度在 2 到 20 个字符', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '用户名只能包含字母、数字和下划线', trigger: 'blur' },
  ],
  nickname: [
    { required: false, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度在 2 到 20 个字符', trigger: 'blur' },
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 5, max: 20, message: '密码长度在 5 到 20 个字符', trigger: 'blur' },
  ],
  sex: [
    { required: true, message: '请选择性别', trigger: 'change' },
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' },
  ],
};

//methods
const getList = () => withLoading(async () => {
  try {
    const { data } = await getUserTableList(queryParams.value);
    userList.value = data.data.records;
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

const handleAssignRole = (row: User) => {
  roleUser.value = row;
  selectedRole.value = row.role;
  roleDialogVisible.value = true;
};

const handleSaveRole = () => runAction(async () => {
  if (!roleUser.value) {
    return;
  }
  await updateUserRole(roleUser.value.id, selectedRole.value);
  if (roleUser.value.id === userStore.user?.id) {
    await userStore.getUserInfo(true);
  }
  if (userStore.hasAnyRole(PLATFORM_ROLES)) {
    await getList();
  }
  ElMessage.success('分配角色成功');
  roleDialogVisible.value = false;
});

const handleStatusChange = async (row: User) => {
  const nextStatus = row.status === '正常' ? '停用' : '正常';
  await modal.confirm(
    `确定要将用户 "${row.username}" 的状态改为 "${nextStatus}" 吗？`,
    '状态修改确认',
  );
  const response = await changeUserStatus(row.id, nextStatus);
  ElMessage.success(response.data.msg);
};

const handleAdd = () => {
  reset();
  openDialog('新增用户');
  userForm.password = '12345';
};

const handleUpdate = (row: User) => runAction(async () => {
  reset();
  const res = await getUserById(row.id);
  copyProperties(userForm, res.data.data);
  openDialog('编辑用户');
});

const handleResetPwd = (row: User) => runAction(async () => {
  const { value } = await ElMessageBox.prompt(
    `请输入 "${row.username}" 的新密码`,
    '重置密码',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      closeOnClickModal: false,
      inputPattern: /^.{5,20}$/,
      inputErrorMessage: '用户密码长度必须介于 5 和 20 之间',
      inputValidator: (input) => {
        if (/<|>|"|'|\||\\/.test(input)) {
          return '不能包含非法字符：< > " \' \\ |';
        }
        return true;
      },
    },
  );
  const res = await resetUserPassword(row.id, value);
  ElMessage.success(res.data.msg);
});

const handleDelete = (row?: User) => runAction(async () => {
  const ids = row ? [row.id] : userIds.value;
  if (!ids.length) {
    return false;
  }
  await modal.confirm(`是否确认删除用户编号为 "${ids.join(', ')}" 的数据项？`, '删除确认', '删除');
  const response = await deleteUserByIds(ids);
  ElMessage.success(response.data.msg);
  await getList();
});

const reset = () => {
  Object.assign(userForm, {
    id: null,
    username: '',
    nickname: null,
    password: '',
    sex: '保密',
    email: '',
    avatar: null,
    school: null,
    signature: '<p>这个家伙很懒，什么也没写…<p>',
    blog: null,
    status: '正常',
  });
  nextTick(() => {
    userFormRef.value?.resetFields();
  });
};

const handleSubmit = () => runAction(async () => {
  const form = userFormRef.value;
  if (!form) {
    return;
  }
  await form.validate();
  const data = { ...userForm };
  const response = data.id === null ? await addUser(data) : await updateUser(data);
  ElMessage.success(response.data.msg);
  closeDialog();
  await getList();
});

onMounted(() => {
  getList();
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.dialog-field {
  flex: 1;
  min-width: 220px;
}

.avatar-row,
.full-width {
  width: 100%;
}
</style>
