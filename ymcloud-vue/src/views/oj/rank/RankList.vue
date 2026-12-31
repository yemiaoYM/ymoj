<template>
  <div class="rank-page">
    <el-card class="rank-card">
      <template #header>
        <x-flex class="rank-header" align="center" justify="space-between" :size="16">
          <x-flex align="center" :size="12" :wrap="false">
            <el-icon color="#ffc107" :size="24">
              <Coin />
            </el-icon>
            <h2>用户排名</h2>
          </x-flex>
          <el-input
            v-model="keywordInput"
            class="rank-search"
            aria-label="搜索用户名、昵称或学校"
            placeholder="搜索用户名、昵称或学校"
            size="large"
            clearable
            :prefix-icon="Search"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          >
            <template #suffix>
              <el-button type="primary" :disabled="loading" @click="handleSearch">搜索</el-button>
            </template>
          </el-input>
        </x-flex>
      </template>

      <template v-if="loading && !loaded">
        <el-skeleton v-if="showSkeleton" class="ym-skeleton-fade" animated>
          <template #template>
            <div class="ym-sk-table ym-sk-table--large">
              <div class="ym-sk-table-head">
                <div class="ym-sk-cell ym-sk-cell--center rank-sk-col-rank">
                  <el-skeleton-item variant="text" style="width: 34px; height: 15px;" />
                </div>
                <div class="ym-sk-cell rank-sk-col-user">
                  <el-skeleton-item variant="text" style="width: 40px; height: 15px;" />
                </div>
                <div class="ym-sk-cell rank-sk-col-school">
                  <el-skeleton-item variant="text" style="width: 36px; height: 15px;" />
                </div>
                <div class="ym-sk-cell ym-sk-cell--center rank-sk-col-metric">
                  <el-skeleton-item variant="text" style="width: 46px; height: 15px;" />
                </div>
                <div class="ym-sk-cell ym-sk-cell--center rank-sk-col-metric rank-sk-col-total">
                  <el-skeleton-item variant="text" style="width: 46px; height: 15px;" />
                </div>
                <div class="ym-sk-cell ym-sk-cell--center rank-sk-col-rate">
                  <el-skeleton-item variant="text" style="width: 46px; height: 15px;" />
                </div>
              </div>
              <div
                v-for="rowIndex in skeletonRowCount"
                :key="rowIndex"
                class="ym-sk-table-row rank-sk-row"
              >
                <div class="ym-sk-cell ym-sk-cell--center rank-sk-col-rank">
                  <el-skeleton-item
                    :variant="rowIndex <= 3 && query.pageNo === 1 ? 'circle' : 'text'"
                    :style="rowIndex <= 3 && query.pageNo === 1
                      ? 'width: 24px; height: 24px;'
                      : 'width: 24px; height: 16px;'"
                  />
                </div>
                <div class="ym-sk-cell rank-sk-col-user">
                  <div class="rank-sk-user">
                    <el-skeleton-item variant="circle" style="width: 36px; height: 36px; flex-shrink: 0;" />
                    <el-skeleton-item
                      variant="text"
                      :style="{ width: userNameWidths[(rowIndex - 1) % userNameWidths.length], height: '16px' }"
                    />
                    <el-skeleton-item
                      v-if="rowIndex % 2 === 1"
                      variant="rect"
                      style="width: 56px; height: 24px; border-radius: 4px; flex-shrink: 0;"
                    />
                  </div>
                </div>
                <div class="ym-sk-cell rank-sk-col-school">
                  <el-skeleton-item
                    variant="text"
                    :style="{ width: schoolWidths[(rowIndex - 1) % schoolWidths.length], height: '15px' }"
                  />
                </div>
                <div class="ym-sk-cell ym-sk-cell--center rank-sk-col-metric">
                  <el-skeleton-item variant="text" style="width: 36px; height: 16px;" />
                </div>
                <div class="ym-sk-cell ym-sk-cell--center rank-sk-col-metric rank-sk-col-total">
                  <el-skeleton-item variant="text" style="width: 40px; height: 16px;" />
                </div>
                <div class="ym-sk-cell ym-sk-cell--center rank-sk-col-rate">
                  <div class="rank-sk-rate">
                    <el-skeleton-item variant="rect" style="flex: 1; height: 10px; border-radius: 5px;" />
                    <el-skeleton-item variant="text" style="width: 44px; height: 14px; flex-shrink: 0;" />
                  </div>
                </div>
              </div>
            </div>
          </template>
        </el-skeleton>
        <div
          v-else
          class="ym-skeleton-hold"
          :style="{ minHeight: `${skeletonHoldHeight}px` }"
          aria-hidden="true"
        />
      </template>

      <div v-else :class="{ 'ym-refreshing': showSkeleton }">
        <el-table
          v-if="rankList.length > 0"
          :data="rankList"
          :row-class-name="getRowClassName"
          size="large"
          style="width: 100%;"
        >
          <el-table-column label="排名" width="88" align="center">
            <template #default="{ row }">
              <el-icon v-if="row.rank === 1" color="#ffc107" :size="24">
                <component :is="Ribbon" />
              </el-icon>
              <el-icon v-else-if="row.rank === 2" color="#c0c4cc" :size="24">
                <component :is="Ribbon" />
              </el-icon>
              <el-icon v-else-if="row.rank === 3" color="#cd7f32" :size="24">
                <component :is="Ribbon" />
              </el-icon>
              <span v-else class="rank-number">{{ row.rank }}</span>
            </template>
          </el-table-column>

          <el-table-column label="用户" min-width="220" align="left">
            <template #default="{ row }">
              <x-flex align="center" :size="10" :wrap="false">
                <Avatar :src="row.avatar" :text="row.username" :size="36" />
                <el-link
                  class="user-link"
                  type="primary"
                  underline="never"
                  :href="router.resolve({ name: 'UserHome', query: { username: row.username } }).href"
                  :title="row.username"
                  @click.prevent="goUserHome(row.username)"
                >
                  {{ row.username }}
                </el-link>
                <el-tag
                  v-if="row.nickname"
                  class="user-nickname"
                  disable-transitions
                  effect="dark"
                  :title="row.nickname"
                >
                  {{ row.nickname }}
                </el-tag>
              </x-flex>
            </template>
          </el-table-column>

          <el-table-column label="学校" min-width="160" align="left" show-overflow-tooltip>
            <template #default="{ row }">
              <span :class="['school-text', { 'is-empty': !row.school }]">
                {{ row.school || '—' }}
              </span>
            </template>
          </el-table-column>

          <el-table-column label="通过数" width="110" align="center">
            <template #default="{ row }">
              <span class="metric-ac">{{ row.acCount }}</span>
            </template>
          </el-table-column>

          <el-table-column label="总提交" width="110" align="center">
            <template #default="{ row }">
              <span class="metric-total">{{ row.totalCount }}</span>
            </template>
          </el-table-column>

          <el-table-column label="通过率" width="200" align="center">
            <template #default="{ row }">
              <el-progress
                class="rate-progress"
                :stroke-width="10"
                :percentage="getAcRate(row)"
                :color="rateColors"
              />
            </template>
          </el-table-column>
        </el-table>

        <el-empty
          v-else-if="loaded"
          :description="query.keyword ? '未找到匹配的用户' : '暂无排名数据'"
          :image-size="80"
        />
      </div>

      <template v-if="total > 0" #footer>
        <x-flex justify="center">
          <el-pagination
            background
            layout="total, sizes, prev, pager, next"
            :page-sizes="[20, 30, 50]"
            :pager-count="5"
            :total="total"
            :page-size="query.pageSize"
            :current-page="query.pageNo"
            :disabled="loading"
            @update:current-page="handlePageChange"
            @update:page-size="handlePageSizeChange"
          />
        </x-flex>
      </template>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, defineAsyncComponent, onBeforeUnmount, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Coin, Search } from '@element-plus/icons-vue';
import { Ribbon } from '@vicons/ionicons5';
import { getUserRankList } from '@/api/user';
import { useDelayedLoading } from '@/hooks/async/useDelayedLoading';
import { useUserStore } from '@/stores/user';
import type { UserRankPageQuery, UserRankVO } from '@/types/user';

const Avatar = defineAsyncComponent(() => import('@/components/common/Avatar.vue'));

const rateColors = [
  { color: '#f56c6c', percentage: 20 },
  { color: '#e6a23c', percentage: 40 },
  { color: '#6f7ad3', percentage: 60 },
  { color: '#1989fa', percentage: 80 },
  { color: '#5cb87a', percentage: 100 },
];
const userNameWidths = ['46%', '58%', '40%', '52%', '62%', '44%'];
const schoolWidths = ['65%', '48%', '72%', '54%', '40%', '60%'];

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();

const rankList = ref<UserRankVO[]>([]);
const total = ref(0);
const loading = ref(true);
const loaded = ref(false);
const showSkeleton = useDelayedLoading(loading);

const query = ref<UserRankPageQuery>({
  pageNo: 1,
  pageSize: 20,
  keyword: '',
});
const keywordInput = ref('');

let latestRequestId = 0;
let disposed = false;

const skeletonRowCount = computed(() => Math.min(Math.max(query.value.pageSize ?? 20, 1), 20));
const skeletonHoldHeight = computed(() => 48 + skeletonRowCount.value * 61);

/**
 * 从当前路由查询参数同步排行榜分页与搜索条件
 */
const syncQueryFromRoute = () => {
  const pageNo = Number(route.query.pageNo);
  const pageSize = Number(route.query.pageSize);
  const keyword = typeof route.query.keyword === 'string' ? route.query.keyword.trim() : '';

  query.value.pageNo = Number.isInteger(pageNo) && pageNo >= 1 ? pageNo : 1;
  query.value.pageSize = [20, 30, 50].includes(pageSize) ? pageSize : 20;
  query.value.keyword = keyword;
  keywordInput.value = keyword;
};

/**
 * 拉取排行榜分页数据，忽略已过期的并发请求结果
 */
const loadRanks = async () => {
  const requestId = ++latestRequestId;
  loading.value = true;
  try {
    const response = await getUserRankList({
      pageNo: query.value.pageNo,
      pageSize: query.value.pageSize,
      keyword: query.value.keyword || undefined,
    });
    if (disposed || requestId !== latestRequestId) {
      return;
    }
    rankList.value = response.data.data.records;
    total.value = response.data.data.total;
    loaded.value = true;
  } catch {
    if (!disposed && requestId === latestRequestId) {
      loaded.value = true;
    }
  } finally {
    if (!disposed && requestId === latestRequestId) {
      loading.value = false;
    }
  }
};

/**
 * 同步排行榜条件至路由参数以触发查询
 */
const pushQuery = () => {
  const pageNo = query.value.pageNo ?? 1;
  const pageSize = query.value.pageSize ?? 20;
  void router.push({
    name: 'RankList',
    query: {
      pageNo: pageNo > 1 ? pageNo : undefined,
      pageSize: pageSize !== 20 ? pageSize : undefined,
      keyword: query.value.keyword || undefined,
    },
  });
};

/**
 * 执行关键字搜索并重置到第一页
 */
const handleSearch = () => {
  const nextKeyword = keywordInput.value.trim();
  const sameQuery = nextKeyword === (query.value.keyword ?? '') && query.value.pageNo === 1;
  query.value.keyword = nextKeyword;
  query.value.pageNo = 1;
  if (sameQuery) {
    void loadRanks();
    return;
  }
  pushQuery();
};

/**
 * 切换排行榜页码
 * @param nextPage 目标页码
 */
const handlePageChange = (nextPage: number) => {
  query.value.pageNo = nextPage;
  pushQuery();
};

/**
 * 切换排行榜每页条数并回到第一页
 * @param nextPageSize 目标每页条数
 */
const handlePageSizeChange = (nextPageSize: number) => {
  query.value.pageSize = nextPageSize;
  query.value.pageNo = 1;
  pushQuery();
};

/**
 * 跳转至对应用户主页
 * @param username 目标用户名
 */
const goUserHome = (username: string) => {
  void router.push({ name: 'UserHome', query: { username } });
};

/**
 * 计算用户通过率百分比，上限收敛到 100%
 * @param row 排行榜行数据
 * @returns 保留 1 位小数的百分比数值
 */
const getAcRate = (row: UserRankVO): number => {
  if (!row.totalCount || row.totalCount <= 0) {
    return 0;
  }
  const rate = Math.min(100, (row.acCount / row.totalCount) * 100);
  return Number(rate.toFixed(1));
};

/**
 * 为当前登录用户行追加高亮样式
 * @param params 表格行回调参数
 * @returns 行样式类名
 */
const getRowClassName = ({ row }: { row: UserRankVO }): string => {
  if (userStore.user && row.username === userStore.user.username) {
    return 'current-user-row';
  }
  return '';
};

watch(
  () => route.query,
  () => {
    syncQueryFromRoute();
    void loadRanks();
  },
  { immediate: true }
);

onBeforeUnmount(() => {
  disposed = true;
});
</script>

<style scoped>
.rank-page {
  width: 100%;
  max-width: 1520px;
  margin: 0 auto;
  padding: 24px 40px;
}

.rank-card {
  --el-card-padding: 24px;
}

.rank-card :deep(.el-card__body) {
  padding-top: 0;
}

.rank-header h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.rank-search {
  width: min(420px, 100%);
  height: 48px;
  --el-border-radius-base: 10px;
  --el-input-border-color: var(--ym-search-border);
}

.rank-search :deep(.el-input__wrapper) {
  padding: 0 8px 0 16px;
}

.rank-search :deep(.el-input__prefix) {
  margin-right: 4px;
  color: var(--ym-search-icon);
  font-size: 20px;
}

.rank-search :deep(.el-button) {
  min-width: 68px;
  height: 34px;
  border-radius: 8px;
}

.rank-search :deep(.el-input__clear) {
  margin-right: 12px;
}

.rank-card :deep(.el-table__header .cell) {
  font-size: 15px;
  font-weight: 600;
  color: var(--ym-table-heading);
}

.rank-card :deep(.current-user-row) {
  background-color: var(--el-color-success-light-9);
}

.rank-number {
  font-size: 15px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  color: var(--el-text-color-regular);
}

.user-link {
  flex: 1;
  min-width: 0;
  justify-content: flex-start;
  font-weight: 600;
}

.user-link :deep(.el-link__inner) {
  display: block;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.user-nickname {
  max-width: 40%;
  flex-shrink: 0;
}

.user-nickname :deep(.el-tag__content) {
  line-height: normal;
  overflow: hidden;
  text-overflow: ellipsis;
}

.school-text {
  color: var(--el-text-color-regular);
}

.school-text.is-empty {
  color: var(--el-text-color-placeholder);
}

.metric-ac {
  font-size: 16px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: var(--el-text-color-primary);
}

.metric-total {
  font-size: 15px;
  font-variant-numeric: tabular-nums;
  color: var(--el-text-color-regular);
}

.rate-progress {
  width: 100%;
}

.rate-progress :deep(.el-progress__text) {
  min-width: 52px;
  margin-left: 8px;
  text-align: right;
  font-size: 13px !important;
  font-family: Consolas, monospace;
  font-variant-numeric: tabular-nums;
  color: var(--el-text-color-regular);
}

.rank-sk-row {
  min-height: 61px;
}

.rank-sk-col-rank {
  width: 88px;
  flex-shrink: 0;
}

.rank-sk-col-user {
  flex: 220;
  min-width: 0;
}

.rank-sk-col-school {
  flex: 160;
  min-width: 0;
}

.rank-sk-col-metric {
  width: 110px;
  flex-shrink: 0;
}

.rank-sk-col-rate {
  width: 200px;
  flex-shrink: 0;
}

.rank-sk-rate {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.rank-sk-user {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-width: 0;
}

@media (max-width: 1000px) {
  .rank-page {
    padding: 16px;
  }

  .rank-sk-col-school {
    display: none;
  }
}

@media (max-width: 640px) {
  .rank-page {
    padding: 12px;
  }

  .rank-card {
    --el-card-padding: 16px;
  }

  .rank-search {
    width: 100%;
  }

  .rank-sk-col-rate,
  .rank-sk-col-total {
    display: none;
  }

  .rank-card :deep(.el-pagination) {
    flex-wrap: wrap;
    justify-content: center;
    gap: 8px;
  }
}
</style>
