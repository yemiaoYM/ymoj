<template>
  <section ref="sectionRef" class="announcement-section" aria-labelledby="announcement-heading" :aria-busy="loading">
    <el-card shadow="always">
      <template #header>
        <x-flex align="center" :size="16">
          <el-icon color="#ffc107" :size="24"><Bell /></el-icon>
          <h2 id="announcement-heading" class="section-title">公告</h2>
        </x-flex>
      </template>
      <!-- 骨架屏和错误提示-->
      <template v-if="loading && !loaded">
        <el-skeleton v-if="showSkeleton" class="ym-skeleton-fade" animated>
          <template #template>
            <div v-for="idx in 3" :key="idx" class="announcement-sk-item">
              <el-skeleton-item
                variant="h3"
                :style="{ width: titleWidths[idx - 1], height: '24px' }"
              />
              <el-skeleton-item
                variant="text"
                style="width: 168px; height: 16px; margin-top: 10px;"
              />
              <div class="announcement-sk-body">
                <el-skeleton-item variant="text" style="width: 100%; height: 16px;" />
                <el-skeleton-item variant="text" style="width: 92%; height: 16px;" />
                <el-skeleton-item variant="text" style="width: 66%; height: 16px;" />
              </div>
            </div>
          </template>
        </el-skeleton>
        <div v-else class="ym-skeleton-hold announcement-hold" aria-hidden="true" />
      </template>
      <el-alert
        v-if="failed"
        class="load-error"
        title="公告加载失败"
        type="warning"
        show-icon
        :closable="false"
      >
        <p>{{ loaded ? '当前仍为上次加载的内容，请重试。' : '暂时无法获取公告，请稍后重试。' }}</p>
        <el-button type="primary" link :disabled="loading" @click="onRetry">重新加载</el-button>
      </el-alert>

      <div :class="{ 'ym-refreshing': showSkeleton && loaded }">
        <AnnouncementItem
          v-for="announcement in announcements"
          :key="announcement.id"
          :announcement="announcement"
        />
        <el-empty v-if="loaded && !failed && !announcements.length" description="暂无公告" :image-size="80" />
      </div>

      <template v-if="total > pageSize" #footer>
        <x-flex justify="center">
          <el-pagination
            layout="prev, pager, next"
            size="small"
            background
            aria-label="公告分页"
            :current-page="pageNo"
            :page-size="pageSize"
            :total="total"
            :pager-count="5"
            :disabled="loading"
            @current-change="onPageChange"
          />
        </x-flex>
      </template>
    </el-card>
  </section>
</template>

<script setup lang="ts">
import { defineAsyncComponent, onBeforeUnmount, onMounted, ref } from 'vue';
import { Bell } from '@element-plus/icons-vue';
import { getAnnouncementTableList } from '@/api/announcement';
import { useDelayedLoading } from '@/hooks/async/useDelayedLoading';
import type { PublicAnnouncement } from '@/types/announcement';

const AnnouncementItem = defineAsyncComponent(
  () => import('./AnnouncementItem.vue')
);

const pageSize = 5;
const titleWidths = ['56%', '44%', '62%'];
const sectionRef = ref<HTMLElement>();
const announcements = ref<PublicAnnouncement[]>([]);
const pageNo = ref(1);
const total = ref(0);
const loading = ref(true);
const loaded = ref(false);
const failed = ref(false);
const showSkeleton = useDelayedLoading(loading);
let requestedPage = 1;
let disposed = false;

async function handleLoadAnnouncements(targetPage: number, scroll = false) {
  requestedPage = targetPage;
  loading.value = true;
  failed.value = false;
  try {
    const response = await getAnnouncementTableList({ pageNo: targetPage });
    if (disposed) {
      return;
    }
    const page = response.data.data;
    const lastPage = Math.max(1, page.pages);
    if (targetPage > lastPage) {
      // 管理员删除或下架后末页可能消失，重新获取最后一页。
      await handleLoadAnnouncements(lastPage, scroll);
      return;
    }
    announcements.value = page.records;
    total.value = page.total;
    pageNo.value = targetPage;
    loaded.value = true;
    if (scroll) {
      sectionRef.value?.scrollIntoView({ block: 'start' });
    }
  } catch {
    if (!disposed) {
      failed.value = true;
    }
  } finally {
    loading.value = false;
  }
}

function onPageChange(page: number) {
  if (page !== pageNo.value) {
    handleLoadAnnouncements(page, true);
  }
}

function onRetry() {
  handleLoadAnnouncements(requestedPage, loaded.value);
}

onMounted(() => handleLoadAnnouncements(1));
onBeforeUnmount(() => {
  disposed = true;
});
</script>

<style scoped>
.announcement-section {
  min-width: 0;
  scroll-margin-top: 80px;
}
.section-title {
  margin: 0;
  font-size: 20px;
  font-weight: 500;
  color: var(--el-text-color-primary);
}
.announcement-section :deep(.el-card__body) {
  padding: 0 20px;
}
.announcement-hold {
  min-height: 548px;
}
.announcement-sk-item {
  padding: 24px 0;
}
.announcement-sk-item + .announcement-sk-item {
  border-top: 1px solid var(--el-border-color-lighter);
}
.announcement-sk-item :deep(.el-skeleton__item) {
  display: block;
}
.announcement-sk-body {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 16px;
}
.load-error {
  margin: 20px 0;
}
@media (max-width: 600px) {
  .announcement-section :deep(.el-card__header) {
    padding: 16px;
  }
  .announcement-section :deep(.el-card__body) {
    padding: 0 16px;
  }
  .announcement-sk-item {
    padding: 20px 0;
  }
}
</style>
