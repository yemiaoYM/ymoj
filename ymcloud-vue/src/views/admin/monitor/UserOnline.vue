<template>
  <x-flex class="admin-list-page user-online" vertical :size="16">
    <el-card class="list-card">
      <template #header>
        <x-flex align="center" justify="space-between">
          <el-text tag="b" type="primary" size="large">在线用户</el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-tooltip content="刷新" placement="top">
              <el-button circle icon="Refresh" :disabled="loading" @click="getList">刷新</el-button>
            </el-tooltip>
          </x-flex>
        </x-flex>
      </template>

      <el-table
        v-loading="loading"
        :data="userOnlineList"
        height="100%"
        row-key="token"
      >
        <el-table-column label="会话编号" prop="token" min-width="220" show-overflow-tooltip />
        <el-table-column label="用户名" prop="username" min-width="120" show-overflow-tooltip />
        <el-table-column label="登录 IP" prop="ipaddr" min-width="136" show-overflow-tooltip />
        <el-table-column label="登录地点" prop="loginLocation" min-width="140" show-overflow-tooltip />
        <el-table-column label="浏览器" prop="browser" min-width="120" show-overflow-tooltip />
        <el-table-column label="操作系统" prop="os" min-width="120" show-overflow-tooltip />
        <el-table-column label="登录时间" prop="loginDateTime" min-width="172" show-overflow-tooltip />
        <el-table-column label="操作" fixed="right" width="84" align="center">
          <template #default="{ row }">
            <x-flex class="row-actions" :wrap="false" :size="8" justify="center">
              <el-tooltip v-if="userStore.hasRole('ROOT')" content="强制下线" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="SwitchButton"
                  :disabled="pending || loading"
                  @click="handleForceOffline(row)"
                >
                  强制下线
                </el-button>
              </el-tooltip>
            </x-flex>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </x-flex>
</template>

<script lang="ts" setup>
//import
import { useAsyncChange } from '@/hooks/async/useAsyncChange';
import { useLoading } from '@/hooks/async/useLoading';
import modal from '@/plugins/modal';
import { ref, onMounted } from 'vue';
import { ElMessage } from 'element-plus';
import { useUserStore } from '@/stores/user';
import type { UserOnlineVO } from '@/types/system';
import { getUserOnlineList, forceOffline } from '@/api/system';

//data
const userStore = useUserStore();
const { loading, withLoading } = useLoading();
const { pending, beforeChange: logout } = useAsyncChange();
const userOnlineList = ref<UserOnlineVO[]>([]);

//methods
const getList = () => withLoading(async () => {
  try {
    const response = await getUserOnlineList();
    userOnlineList.value = response.data.data;
  } catch {
    // 请求层已提示查询失败，保留当前列表
  }
});

const handleForceOffline = (row: UserOnlineVO) => logout(async () => {
  await modal.confirm(`是否确认强退名称为 "${row.username}" 的用户？`, '强退确认', '强退');
  const response = await forceOffline(row.token);
  ElMessage.success(response.data.msg);
  await getList();
});

onMounted(() => {
  getList();
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>
