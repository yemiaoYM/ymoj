<template>
  <div class="container home-columns">
    <x-flex class="home-main" vertical :size="20">
      <el-card v-if="bannerLoading || bannerList.length" :body-style="{ padding: '0' }">
        <div v-if="bannerLoading" class="home-banner banner-placeholder" aria-hidden="true" />
        <el-carousel v-else class="home-banner" trigger="click" arrow="hover" height="100%">
          <el-carousel-item v-for="(item, index) in bannerList" :key="item">
            <el-image
              class="banner-image"
              alt="YMOJ 首页轮播图"
              fit="cover"
              :src="item"
              :fetchpriority="index === 0 ? 'high' : undefined"
              :lazy="index > 0"
            />
          </el-carousel-item>
        </el-carousel>
      </el-card>
      <AnnouncementFeed />
    </x-flex>
    <x-flex class="home-side" vertical :size="20">
      <!-- 最近一周AC排名 -->
      <el-card class="rank-card">
        <template #header>
          <x-flex align="center" justify="space-between" :size="12" :wrap="false">
            <x-flex align="center" :size="12" :wrap="false">
              <el-icon color="#ffc107" :size="24">
                <Coin />
              </el-icon>
              <h2 class="section-title">用户 AC 数量排名</h2>
              <el-tooltip content="排名在每日凌晨1点更新" placement="top">
                <el-icon aria-label="排名在每日凌晨1点更新" tabindex="0" :size="18">
                  <WarningFilled />
                </el-icon>
              </el-tooltip>
            </x-flex>
            <el-link
              class="rank-more-link"
              type="primary"
              underline="never"
              :href="router.resolve({ name: 'RankList' }).href"
              @click.prevent="router.push({ name: 'RankList' })"
            >
              更多
              <el-icon><ArrowRight /></el-icon>
            </el-link>
          </x-flex>
        </template>
        <template v-if="rankLoading && !rankLoaded">
          <el-skeleton v-if="showRankSkeleton" class="ym-skeleton-fade" animated>
            <template #template>
              <div class="ym-sk-table ym-sk-table--large">
                <div class="ym-sk-table-head">
                  <div class="ym-sk-cell ym-sk-cell--center home-rank-sk-pos">
                    <el-skeleton-item variant="text" style="width: 30px; height: 15px;" />
                  </div>
                  <div class="ym-sk-cell home-rank-sk-user">
                    <el-skeleton-item variant="text" style="width: 46px; height: 15px;" />
                  </div>
                  <div class="ym-sk-cell ym-sk-cell--center home-rank-sk-count">
                    <el-skeleton-item variant="text" style="width: 36px; height: 15px;" />
                  </div>
                </div>
                <div v-for="idx in 10" :key="idx" class="ym-sk-table-row">
                  <div class="ym-sk-cell ym-sk-cell--center home-rank-sk-pos">
                    <el-skeleton-item
                      :variant="idx <= 3 ? 'circle' : 'text'"
                      :style="idx <= 3 ? 'width: 24px; height: 24px;' : 'width: 18px; height: 16px;'"
                    />
                  </div>
                  <div class="ym-sk-cell home-rank-sk-user">
                    <div class="home-rank-sk-user-inner">
                      <el-skeleton-item variant="circle" style="width: 32px; height: 32px; flex-shrink: 0;" />
                      <el-skeleton-item
                        variant="text"
                        :style="{ width: rankNameWidths[(idx - 1) % rankNameWidths.length], height: '16px' }"
                      />
                    </div>
                  </div>
                  <div class="ym-sk-cell ym-sk-cell--center home-rank-sk-count">
                    <el-skeleton-item variant="text" style="width: 28px; height: 16px;" />
                  </div>
                </div>
              </div>
            </template>
          </el-skeleton>
          <div v-else class="ym-skeleton-hold" style="min-height: 618px;" aria-hidden="true" />
        </template>
        <div v-else>
          <el-table
            v-if="userAcRank && userAcRank.length > 0"
            size="large"
            :data="userAcRank"
          >
            <el-table-column label="排名" align="center" width="64">
              <template #default="{ $index }">
                <el-icon
                  v-if="$index === 0"
                  color="#ffc107"
                  :size="24"
                >
                  <component :is="Ribbon" />
                </el-icon>
                <el-icon
                  v-else-if="$index === 1"
                  color="#c0c4cc"
                  :size="24"
                >
                  <component :is="Ribbon" />
                </el-icon>
                <el-icon
                  v-else-if="$index === 2"
                  color="#cd7f32"
                  :size="24"
                >
                  <component :is="Ribbon" />
                </el-icon>
                <span v-else>{{ $index + 1 }}</span>
              </template>
            </el-table-column>
            <el-table-column
              prop="username"
              label="用户名"
              min-width="110"
              align="left"
            >
              <template #default="{ row }">
                <x-flex align="center" :size="8" :wrap="false">
                  <Avatar
                    :src="row.avatar"
                    :text="row.username"
                    :size="32"
                  />
                  <el-link
                    class="user-link"
                    type="primary"
                    underline="never"
                    :href="router.resolve({ name: 'UserHome', query: { username: row.username } }).href"
                    :title="row.username"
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
            <el-table-column prop="count" label="AC 数" align="center" width="84">
              <template #default="{ row }">
                <el-text tag="b">{{ row.count }}</el-text>
              </template>
            </el-table-column>
          </el-table>
          <el-empty
            v-else-if="rankLoaded"
            description="暂无排名，快去解题吧！"
            :image-size="80"
          />
        </div>
      </el-card>
      <!-- 近期比赛 -->
      <el-card>
        <template #header>
          <x-flex align="center" :size="16">
            <el-icon color="#52c41a" :size="24">
              <Calendar />
            </el-icon>
            <h2 class="section-title">近期比赛</h2>
          </x-flex>
        </template>
        <template v-if="contestLoading && !contestLoaded">
          <el-skeleton v-if="showContestSkeleton" class="ym-skeleton-fade" animated>
            <template #template>
              <div v-for="idx in 3" :key="idx" class="contest-item">
                <x-flex justify="space-between" align="center" :size="8" :wrap="false">
                  <el-skeleton-item
                    variant="text"
                    :style="{ width: contestTitleWidths[idx - 1], height: '20px' }"
                  />
                  <el-skeleton-item variant="rect" style="width: 58px; height: 24px; border-radius: 12px; flex-shrink: 0;" />
                </x-flex>
                <x-flex class="contest-tags" :size="8">
                  <el-skeleton-item variant="rect" style="width: 48px; height: 24px; border-radius: 4px;" />
                  <el-skeleton-item variant="rect" style="width: 52px; height: 24px; border-radius: 4px;" />
                  <el-skeleton-item variant="rect" style="width: 44px; height: 24px; border-radius: 4px;" />
                </x-flex>
                <x-flex class="contest-meta" justify="space-between" align="center">
                  <el-skeleton-item variant="text" style="width: 84px; height: 16px;" />
                  <el-skeleton-item variant="text" style="width: 52px; height: 16px;" />
                </x-flex>
              </div>
            </template>
          </el-skeleton>
          <div v-else class="ym-skeleton-hold" style="min-height: 336px;" aria-hidden="true" />
        </template>
        <div v-else>
          <x-flex vertical :size="0">
            <article
              v-for="contest in competitions"
              :key="contest.id"
              class="contest-item"
            >
              <!-- 比赛名称和进行状态 -->
              <x-flex justify="space-between" align="center" :size="8">
                <el-link
                  class="contest-title"
                  underline="never"
                  :href="router.resolve({ name: 'ContestDetail', params: { contestID: contest.id } }).href"
                >
                  {{ contest.title }}
                </el-link>
                <x-flex align="center" :size="8">
                  <el-tooltip
                    v-if="contest.visibility !== 0"
                    effect="light"
                    :content="contest.visibility === 1 ? '需要密码才能加入比赛' : '私有比赛'"
                    placement="top"
                  >
                    <el-icon :size="16">
                      <Lock />
                    </el-icon>
                  </el-tooltip>
                  <el-tag
                    effect="dark"
                    disable-transitions
                    :type="getContestStatusType(contest.status)"
                    round
                  >
                    {{ contest.status }}
                  </el-tag>
                </x-flex>
              </x-flex>

              <x-flex class="contest-tags" :size="8">
                <el-tag disable-transitions type="warning" effect="dark">
                  {{ formatContestMode(contest.mode) }}
                </el-tag>
                <el-tag disable-transitions type="primary" effect="dark">
                  {{ formatContestStyle(contest.style) }}
                </el-tag>
                <el-tag disable-transitions type="success" effect="dark">
                  {{ contest.sourceId === 0 ? "原创" : "重建赛" }}
                </el-tag>
                <el-tag v-if="contest.rated" disable-transitions type="danger" effect="dark">
                  Rated
                </el-tag>
              </x-flex>
              <x-flex class="contest-meta" justify="space-between" align="center">
                <x-flex align="center" :size="6">
                  <el-icon><Clock /></el-icon>
                  <el-text size="small">{{ formatContestDuration(contest.duration) }}</el-text>
                </x-flex>
                <x-flex align="center" :size="6">
                  <el-icon><UserFilled /></el-icon>
                  <el-text size="small">{{ contest.participantCount }} 人</el-text>
                </x-flex>
              </x-flex>
            </article>
            <el-empty
              v-if="contestLoaded && !competitions.length"
              description="暂无比赛"
              :image-size="80"
            />
          </x-flex>
        </div>
      </el-card>
    </x-flex>
  </div>
  <SiteFiling />
</template>

<script setup lang="ts">
//import
import { ref, onMounted, onBeforeUnmount, defineAsyncComponent } from "vue";
import { useRouter } from "vue-router";
import { Ribbon } from "@vicons/ionicons5";
import SiteFiling from "@/components/oj/SiteFiling.vue";
import AnnouncementFeed from "@/components/oj/AnnouncementFeed.vue";
import { getContestTableList } from '@/api/contest';
import { getUserAcRank } from '@/api/user';
import type { UserAcRankVO } from '@/types/user';
import type { ContestTableVO } from '@/types/contest';
import { getPublicCarousel } from '@/api/system';
import { useDelayedLoading } from '@/hooks/async/useDelayedLoading';
import {
  formatContestMode,
  formatContestStyle,
  formatContestDuration,
  getContestStatusType,
} from "@/utils/utils";

const Avatar = defineAsyncComponent(
  () => import("@/components/common/Avatar.vue")
);

//data
const router = useRouter();

const bannerList = ref<string[]>([]);
const bannerLoading = ref<boolean>(true);
let disposed = false;

const competitions = ref<ContestTableVO[]>([] as ContestTableVO[]);
const userAcRank = ref<UserAcRankVO[]>([] as UserAcRankVO[]);
const rankNameWidths = ['58%', '46%', '64%', '50%', '54%'];
const contestTitleWidths = ['68%', '56%', '62%'];

const rankLoading = ref<boolean>(true);
const rankLoaded = ref<boolean>(false);
const contestLoading = ref<boolean>(true);
const contestLoaded = ref<boolean>(false);

const showRankSkeleton = useDelayedLoading(rankLoading);
const showContestSkeleton = useDelayedLoading(contestLoading);

//methods
onMounted(() => {
  handleLoadCarousel();
  //获取用户ac数量排名
  handleGetUserAcRank();
  //获取最近的3场比赛
  handleGetRencentContest();
});

async function handleLoadCarousel() {
  bannerLoading.value = true;
  try {
    const response = await getPublicCarousel();
    if (!disposed) {
      bannerList.value = response.data.data;
    }
  } catch (e) {
    console.log(e);
  } finally {
    if (!disposed) {
      bannerLoading.value = false;
    }
  }
}

onBeforeUnmount(() => { disposed = true; });

//获取最近的3场比赛
const handleGetRencentContest = () => {
  contestLoading.value = true;
  getContestTableList(null, 1, 3)
    .then((res) => {
      if (!disposed) {
        competitions.value = res.data.data.records;
      }
    })
    .catch((err) => {
      console.log(err);
    })
    .finally(() => {
      if (!disposed) {
        contestLoaded.value = true;
        contestLoading.value = false;
      }
    });
};
//获取用户ac数量排名
const handleGetUserAcRank = () => {
  rankLoading.value = true;
  getUserAcRank()
    .then((res) => {
      if (!disposed) {
        userAcRank.value = res.data.data;
      }
    })
    .catch((err) => {
      console.log(err);
    })
    .finally(() => {
      if (!disposed) {
        rankLoaded.value = true;
        rankLoading.value = false;
      }
    });
};
</script>

<style scoped>
.container {
  width: 100%;
  max-width: 1520px;
  margin: 0 auto;
  padding: 24px 40px;
}

.home-banner {
  aspect-ratio: 16 / 9;
}
.banner-placeholder {
  width: 100%;
  background: var(--ym-surface);
}
.banner-image {
  width: 100%;
  height: 100%;
  display: block;
  background: var(--ym-page);
}
.section-title {
  font-size: 20px;
  font-weight: 500;
  color: var(--el-text-color-primary);
}
.rank-more-link {
  flex-shrink: 0;
  font-size: 14px;
}
.rank-more-link :deep(.el-link__inner) {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.home-rank-sk-pos {
  width: 64px;
  flex-shrink: 0;
}
.home-rank-sk-user {
  flex: 1;
  min-width: 0;
}
.home-rank-sk-user-inner {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}
.home-rank-sk-count {
  width: 84px;
  flex-shrink: 0;
}
.home-columns {
  display: flex;
  gap: 20px;
  align-items: flex-start;
}
.home-main {
  flex: 5;
  min-width: 0;
}
.home-side {
  flex: 3;
  min-width: 0;
}

.user-link {
  flex: 1;
  min-width: 0;
  justify-content: flex-start;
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
.contest-title {
  min-width: 0;
  overflow-wrap: anywhere;
  font-size: 16px;
  font-weight: 600;
}
.rank-card :deep(.el-card__body) {
  padding-top: 0;
}
.contest-item {
  padding: 16px 0;
}
.contest-item:first-child {
  padding-top: 0;
}
.contest-item:last-child {
  padding-bottom: 0;
}
.contest-item + .contest-item {
  border-top: 1px solid var(--el-border-color-lighter);
}
.contest-tags {
  margin-top: 12px;
}
.contest-meta {
  margin-top: 12px;
  color: var(--el-text-color-secondary);
}

/* 小屏幕布局 */
@media (max-width: 1000px) {
  .home-columns {
    flex-direction: column;
  }
  .home-main,
  .home-side {
    width: 100%;
  }
  .container {
    padding: 16px;
  }
}
@media (max-width: 600px) {
  .container {
    padding: 12px;
  }
  .home-side :deep(.el-card__header),
  .home-side :deep(.el-card__body) {
    padding: 16px;
  }
  .rank-card :deep(.el-card__body) {
    padding-top: 0;
  }
}
</style>
