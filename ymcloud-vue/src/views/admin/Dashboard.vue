<template>
  <x-flex v-if="userStore.user" class="admin-page dashboard-container" vertical :size="16">
    <el-card>
      <x-flex align="center" justify="space-between" :size="16">
        <x-flex align="center" :size="16">
          <Avatar
            :text="userStore.user.username"
            :src="userStore.user.avatar"
            :size="56"
          />
          <x-flex align="center" :size="10">
            <el-text size="large" tag="b">{{ userStore.user.username }}</el-text>
            <el-tag type="primary" effect="plain">{{ ROLE_LABELS[userStore.user.role] }}</el-tag>
          </x-flex>
        </x-flex>
        <x-flex class="clock-block" vertical :size="4">
          <el-text type="primary" size="large" tag="b">{{ currentTime }}</el-text>
          <el-text type="info" size="small">{{ currentDate }}</el-text>
        </x-flex>
      </x-flex>
    </el-card>

    <div class="stats-grid">
      <InfoCard
        color="#909399"
        :icon-component="People"
        message="总用户数"
        icon-size="44"
        :value="statsData.totalUsers"
        :loading="statsLoading"
      />
      <InfoCard
        color="#67C23A"
        :icon-component="ReorderFour"
        message="题目总数"
        icon-size="44"
        :value="statsData.totalProblems"
        :loading="statsLoading"
      />
      <InfoCard
        color="#409EFF"
        :icon-component="Trophy"
        message="比赛总数"
        icon-size="44"
        :value="statsData.totalContests"
        :loading="statsLoading"
      />
    </div>

    <div class="dashboard-main">
      <x-flex vertical :size="16">
        <el-card>
          <template #header>
            <el-text tag="b" type="primary" size="large">快速操作</el-text>
          </template>
          <x-flex :size="10">
            <el-button
              v-hasRole="PROBLEM_ROLES"
              type="primary"
              plain
              icon="Plus"
              @click="router.push('/admin/problem/add')"
            >
              添加题目
            </el-button>
            <el-button
              v-hasRole="CONTEST_ROLES"
              type="success"
              plain
              icon="Plus"
              @click="router.push('/admin/contest/add')"
            >
              创建比赛
            </el-button>
            <el-button
              v-hasRole="PLATFORM_ROLES"
              type="warning"
              plain
              icon="User"
              @click="router.push('/admin/user/list')"
            >
              用户管理
            </el-button>
            <el-button
              v-hasRole="['ROOT']"
              type="info"
              plain
              icon="Monitor"
              @click="router.push('/admin/monitor/server')"
            >
              系统监控
            </el-button>
            <el-button
              v-hasRole="PLATFORM_ROLES"
              type="danger"
              plain
              icon="Bell"
              @click="router.push('/admin/announcement/list')"
            >
              公告管理
            </el-button>
            <el-button
              v-hasRole="PROBLEM_ROLES"
              type="primary"
              plain
              icon="CollectionTag"
              @click="router.push('/admin/problem/tag')"
            >
              标签管理
            </el-button>
          </x-flex>
        </el-card>

        <el-card>
          <template #header>
            <x-flex align="center" justify="space-between">
              <el-text tag="b" type="primary" size="large">提交趋势</el-text>
              <el-text type="info" size="small">近 14 天</el-text>
            </x-flex>
          </template>
          <div v-loading="chartLoading">
            <SubmissionChart
              :dates="chartData.dates"
              :total-submissions="chartData.totalSubmissions"
              :accepted-submissions="chartData.acceptedSubmissions"
            />
          </div>
        </el-card>
      </x-flex>

      <x-flex vertical :size="16">
        <el-card>
          <template #header>
            <el-text tag="b" type="primary" size="large">登录信息</el-text>
          </template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="用户名">{{ userStore.user.username }}</el-descriptions-item>
            <el-descriptions-item label="角色">{{ ROLE_LABELS[userStore.user.role] }}</el-descriptions-item>
            <el-descriptions-item label="登录 IP">{{ userStore.user.ipaddr || '—' }}</el-descriptions-item>
            <el-descriptions-item label="登录地点">{{ userStore.user.loginLocation || '—' }}</el-descriptions-item>
            <el-descriptions-item label="浏览器">{{ userStore.user.browser || '—' }}</el-descriptions-item>
            <el-descriptions-item label="操作系统">{{ userStore.user.os || '—' }}</el-descriptions-item>
            <el-descriptions-item label="登录时间">{{ userStore.user.loginDateTime || '—' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>

        <el-card>
          <template #header>
            <x-flex align="center" justify="space-between">
              <el-text tag="b" type="primary" size="large">最新公告</el-text>
              <el-button
                v-hasRole="PLATFORM_ROLES"
                type="primary"
                link
                @click="router.push('/admin/announcement/list')"
              >
                全部
              </el-button>
            </x-flex>
          </template>
          <div v-loading="announcementsLoading">
            <x-flex vertical :size="4">
              <div
                v-for="announcement in latestAnnouncements"
                :key="announcement.id"
                class="announcement-item"
              >
                <x-flex align="center" justify="space-between" :size="8" :wrap="false">
                  <x-flex class="announcement-main" align="center" :size="8" :wrap="false">
                    <el-tag v-if="announcement.pinned" type="danger" size="small" effect="dark">置顶</el-tag>
                    <el-text truncated>{{ announcement.title }}</el-text>
                  </x-flex>
                  <el-text class="announcement-date" type="info" size="small">
                    {{ formatDate(announcement.updatedTime) }}
                  </el-text>
                </x-flex>
              </div>
              <el-empty
                v-if="!latestAnnouncements.length"
                description="暂无公告"
                :image-size="60"
              />
            </x-flex>
          </div>
        </el-card>
      </x-flex>
    </div>
  </x-flex>
</template>

<script lang="ts" setup>
//import
import { ref, onMounted, onUnmounted, defineAsyncComponent } from 'vue';
import { People, ReorderFour, Trophy } from '@vicons/ionicons5';
import { useUserStore } from '@/stores/user';
import { useRouter } from 'vue-router';
import { PROBLEM_ROLES, CONTEST_ROLES, PLATFORM_ROLES, ROLE_LABELS } from '@/constants/role';
import type { PublicAnnouncement } from '@/types/announcement';
import { getAnnouncementTableList } from '@/api/announcement';
import type { SubmissionChartVO } from '@/types/system';
import { getAdminDashboardStats, getAdminSubmissionChart } from '@/api/system';

const SubmissionChart = defineAsyncComponent(
  () => import('@/components/admin/SubmissionChart.vue'),
);
const InfoCard = defineAsyncComponent(
  () => import('@/components/admin/InfoCard.vue'),
);
const Avatar = defineAsyncComponent(
  () => import('@/components/common/Avatar.vue'),
);

//data
const userStore = useUserStore();
const router = useRouter();
const currentTime = ref('');
const currentDate = ref('');
const statsData = ref({
  totalUsers: 0,
  totalProblems: 0,
  totalContests: 0,
});
const statsLoading = ref(false);
const chartData = ref<SubmissionChartVO>({
  dates: [],
  totalSubmissions: [],
  acceptedSubmissions: [],
});
const chartLoading = ref(false);
const latestAnnouncements = ref<PublicAnnouncement[]>([]);
const announcementsLoading = ref(false);

//methods
const updateTime = () => {
  const now = new Date();
  currentTime.value = now.toLocaleTimeString('zh-CN', {
    hour12: false,
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });
  currentDate.value = now.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    weekday: 'long',
  });
};

const timer = setInterval(updateTime, 1000);

const loadStatsData = async () => {
  statsLoading.value = true;
  try {
    const res = await getAdminDashboardStats();
    statsData.value = {
      totalUsers: res.data.data.totalUsers || 0,
      totalProblems: res.data.data.totalProblems || 0,
      totalContests: res.data.data.totalContests || 0,
    };
  } catch {
    // 请求层已提示错误
  } finally {
    statsLoading.value = false;
  }
};

const loadChartData = async () => {
  chartLoading.value = true;
  try {
    const res = await getAdminSubmissionChart();
    chartData.value = {
      dates: res.data.data.dates || [],
      totalSubmissions: res.data.data.totalSubmissions || [],
      acceptedSubmissions: res.data.data.acceptedSubmissions || [],
    };
  } catch {
    // 请求层已提示错误
  } finally {
    chartLoading.value = false;
  }
};

const loadLatestAnnouncements = async () => {
  announcementsLoading.value = true;
  try {
    const res = await getAnnouncementTableList({ pageNo: 1 });
    latestAnnouncements.value = res.data.data.records || [];
  } catch {
    latestAnnouncements.value = [];
  } finally {
    announcementsLoading.value = false;
  }
};

const formatDate = (dateStr: string) => {
  if (!dateStr) return '';
  const date = new Date(dateStr);
  const now = new Date();
  const diff = now.getTime() - date.getTime();
  const days = Math.floor(diff / (1000 * 60 * 60 * 24));
  if (days === 0) return '今天';
  if (days === 1) return '昨天';
  if (days < 7) return `${days}天前`;
  return date.toLocaleDateString('zh-CN');
};

onMounted(() => {
  updateTime();
  loadStatsData();
  loadChartData();
  loadLatestAnnouncements();
});

onUnmounted(() => {
  clearInterval(timer);
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.clock-block {
  text-align: right;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.dashboard-main {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.announcement-item {
  padding: 8px 0;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.announcement-item:last-child {
  border-bottom: none;
}

.announcement-main {
  flex: 1;
  min-width: 0;
}

.announcement-date {
  flex: none;
}

@media (max-width: 960px) {
  .dashboard-main {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
