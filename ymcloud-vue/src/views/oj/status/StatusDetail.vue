<template>
  <div class="container">
    <template v-if="dataLoading">
      <el-skeleton v-if="showSkeleton" class="ym-skeleton-fade" animated>
        <template #template>
          <x-flex vertical>
            <div class="status-sk-banner">
              <el-skeleton-item variant="circle" style="width: 28px; height: 28px; flex-shrink: 0;" />
              <div class="status-sk-banner-body">
                <el-skeleton-item variant="h1" style="width: 180px; height: 24px;" />
                <div class="status-sk-banner-meta">
                  <el-skeleton-item variant="text" style="width: 120px; height: 18px;" />
                  <el-skeleton-item variant="text" style="width: 120px; height: 18px;" />
                </div>
              </div>
            </div>

            <el-card>
              <el-skeleton-item variant="h3" style="width: 112px; height: 22px; margin-bottom: 16px;" />
              <div class="status-sk-desc-grid">
                <div v-for="(width, idx) in descItemWidths" :key="idx" class="status-sk-desc-item">
                  <el-skeleton-item variant="text" style="width: 56px; height: 14px; flex-shrink: 0;" />
                  <el-skeleton-item
                    :variant="idx === 3 || idx === 8 ? 'rect' : 'text'"
                    :style="idx === 3 || idx === 8
                      ? { width, height: '28px', borderRadius: '4px' }
                      : { width, height: '16px' }"
                  />
                </div>
              </div>
            </el-card>

            <el-card>
              <template #header>
                <el-skeleton-item variant="text" style="width: 88px; height: 18px;" />
              </template>
              <div class="test-case-list status-sk-case-grid">
                <div v-for="idx in 6" :key="idx" class="status-sk-case">
                  <el-skeleton-item variant="text" style="width: 56px; height: 15px;" />
                  <el-skeleton-item variant="text" style="width: 96px; height: 22px;" />
                  <el-skeleton-item variant="text" style="width: 112px; height: 15px;" />
                  <el-skeleton-item variant="text" style="width: 60px; height: 22px;" />
                </div>
              </div>
            </el-card>

            <el-card>
              <template #header>
                <el-skeleton-item variant="text" style="width: 72px; height: 18px;" />
              </template>
              <div class="status-sk-code">
                <el-skeleton-item
                  v-for="(width, idx) in codeLineWidths"
                  :key="idx"
                  variant="text"
                  :style="{ width, height: '16px' }"
                />
              </div>
              <template #footer>
                <x-flex :size="12">
                  <el-skeleton-item variant="button" style="width: 112px; height: 40px; border-radius: 4px;" />
                  <el-skeleton-item variant="button" style="width: 112px; height: 40px; border-radius: 4px;" />
                </x-flex>
              </template>
            </el-card>
          </x-flex>
        </template>
      </el-skeleton>
      <div v-else class="ym-skeleton-hold status-detail-hold" aria-hidden="true" />
    </template>
    <x-flex vertical v-else>
      <!-- 状态显示 -->
      <x-flex>
        <el-alert
          :title="submissionData.status"
          :type="getStatusType(submissionData.status).alter"
          show-icon
          effect="dark"
          :closable="false"
          style="padding: 20px"
        >
          <x-flex style="padding: 10px 0px">
            <x-flex align="center">
              <el-icon size="25"><component :is="TimeOutline" /></el-icon>
              <span
                >运行时间 {{ formatSubmissionTime(submissionData.time) }}</span
              >
            </x-flex>
            <x-flex align="center">
              <el-icon size="25"><component :is="HardwareChipSharp" /></el-icon>
              <span
                >运行内存
                {{ formatBinaryBytes(submissionData.memory, 'KiB') }}</span
              >
            </x-flex>
          </x-flex>
        </el-alert>
      </x-flex>
      <!-- 错误信息展示 -->
      <el-card v-if="submissionData.errorMessage">
        <template #header>
          <div class="card-header">
            <span>错误信息</span>
          </div>
        </template>
        <pre class="error-info">{{ submissionData.errorMessage }}</pre>
      </el-card>
      <!-- 提交详细信息 -->
      <el-card v-if="submissionData && Object.keys(submissionData).length > 0">
        <el-descriptions title="提交详细信息" :column="4">
          <el-descriptions-item label="提交ID">{{
            submissionData.submissionId
          }}</el-descriptions-item>
          <el-descriptions-item label="题目">
            <span
              @click="goProblem(submissionData.displayId)"
              style="color: var(--ym-link); cursor: pointer; font-weight: bold"
            >
              {{
                submissionData.displayId + " - " + submissionData.problemTitle
              }}
            </span>
          </el-descriptions-item>
          <el-descriptions-item label="用户">
            <span
              @click="goUser(submissionData.username)"
              style="color: var(--ym-link); cursor: pointer; font-weight: bold"
            >
              {{ submissionData.username }}
            </span>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag
              :type="getStatusType(submissionData.status).tag"
              effect="dark"
              size="large"
              disable-transitions
            >
              {{ submissionData.status }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="语言">{{
            submissionData.language
          }}</el-descriptions-item>
          <el-descriptions-item label="运行时间">{{
            formatSubmissionTime(submissionData.time)
          }}</el-descriptions-item>
          <el-descriptions-item label="运行内存">{{
            formatBinaryBytes(submissionData.memory, 'KiB')
          }}</el-descriptions-item>
          <el-descriptions-item label="代码长度">{{
            formatSubmissionLength(submissionData.codeLength)
          }}</el-descriptions-item>
          <el-descriptions-item label="分数">
            <el-tag
              :type="getScoreType(submissionData.score)"
              effect="plain"
              size="large"
              disable-transitions
            >
              {{ submissionData.score !== null ? submissionData.score : "- -" }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="提交时间">{{
            submissionData.createdTime
          }}</el-descriptions-item>
        </el-descriptions>
      </el-card>
      <!-- 测试点详情 -->
      <el-card
        v-if="submissionData.judgeCases && submissionData.judgeCases.length > 0"
      >
        <template #header>
          <div class="card-header">
            <span>测试点详情</span>
          </div>
        </template>
        <x-flex class="test-case-list" style="display: grid">
          <div
            v-for="judgeCase in submissionData.judgeCases"
            :key="judgeCase.caseIndex"
            class="test-case-box"
            :class="getTestCaseClass(judgeCase.status)"
          >
            <x-flex justify="center" align="center" vertical :size="0">
              <span style="font-weight: bold">Test #{{ judgeCase.caseIndex }}</span>
              <span style="font-size: 20px; font-weight: bold">{{ judgeCase.status }}</span>
              <span style="font-size: 15px; font-weight: bold; color: var(--ym-muted-text)">
                {{ formatSubmissionTime(judgeCase.time) }} / {{ formatBinaryBytes(judgeCase.memory, 'KiB') }}
              </span>
              <x-flex align="center">
                <span>{{ judgeCase.score !== null ? judgeCase.score : "- -" }}</span>
                <el-icon v-if="judgeCase.status === 'Accepted'" size="25">
                  <component :is="CheckmarkCircleOutline" />
                </el-icon>
                <el-icon v-else size="25"><component :is="CloseCircleOutline" /></el-icon>
              </x-flex>
            </x-flex>
          </div>
        </x-flex>
      </el-card>
      <!-- 代码展示 -->
      <el-card v-if="submissionData.code">
        <template #header>
          <div class="card-header">
            <span>代码展示</span>
          </div>
        </template>
        <CodeHighLight
          :code="submissionData.code"
          :language="submissionData.language"
        />
        <template #footer>
          <el-button
            size="large"
            :icon="Clipboard"
            type="primary"
            @click="copyCode"
            >复制代码</el-button
          >
          <template v-if="userStore.user && userStore.user.username === submissionData.username">
            <el-button
              :loading="shareLoading"
              size="large"
              v-if="submissionData.share"
              :icon="CloseCircleOutline"
              type="warning"
              @click="handleUpdateShareCode"
            >
              取消分享
            </el-button>
            <el-button
              :loading="shareLoading"
              size="large"
              v-else
              :icon="ShareSocialSharp"
              type="primary"
              @click="handleUpdateShareCode"
            >
              分享代码
            </el-button>
          </template>
        </template>
      </el-card>
    </x-flex>
  </div>
</template>

<script setup lang="ts">
//import
import { ref, onMounted, defineAsyncComponent } from "vue";
import { useRoute, useRouter } from "vue-router";
import {
  TimeOutline,
  HardwareChipSharp,
  CheckmarkCircleOutline,
  CloseCircleOutline,
  ShareSocialSharp,
  Clipboard,
} from "@vicons/ionicons5";
import { getSubmissionDetail, updateShareCode } from '@/api/submission';
import type { SubmissionVO } from '@/types/submission';
import {
  formatBinaryBytes,
  getStatusType,
  getScoreType,
  formatSubmissionTime,
  formatSubmissionLength,
} from "@/utils/utils";
import { ElMessage } from "element-plus";
import { useUserStore } from "@/stores/user";
import useClipboard from "vue-clipboard3";
import { useDelayedLoading } from '@/hooks/async/useDelayedLoading';
const CodeHighLight = defineAsyncComponent(
  () => import("@/components/common/CodeHighLight.vue")
);

//data
const descItemWidths = ['64px', '140px', '96px', '104px', '56px', '64px', '72px', '64px', '48px', '148px'];
const codeLineWidths = ['44%', '62%', '36%', '78%', '68%', '52%', '84%', '60%', '42%', '26%'];
const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const dataLoading = ref(true);
const showSkeleton = useDelayedLoading(dataLoading);
const shareLoading = ref(false);
const { toClipboard } = useClipboard();
const submissionData = ref<SubmissionVO>({} as SubmissionVO);

//methods
onMounted(() => {
  const rawId = route.params.submitID;
  //检查ID是否存在
  if (!rawId) {
    dataLoading.value = false;
    ElMessage.warning("提交 ID 不能为空");
    return;
  }
  //转换为数字
  const submitId = Number(rawId);
  if (Number.isNaN(submitId) || submitId <= 0) {
    dataLoading.value = false;
    ElMessage.warning("提交 ID 格式错误");
    return;
  }
  //获取提交详情
  initSubmissionInfo(submitId);
});
//获取提交详情
const initSubmissionInfo = (submitId: number) => {
  dataLoading.value = true;
  getSubmissionDetail(submitId)
    .then((res) => {
      submissionData.value = res.data.data;
    })
    .catch((err) => {
      console.log(err.message);
    })
    .finally(() => {
      dataLoading.value = false;
    });
};
//跳转题目
const goProblem = (problemId: string) => {
  router.push({ name: "ProblemDetail", params: { problemID: problemId } });
};
//跳转用户主页
const goUser = (username: string) => {
  router.push({ name: "UserHome", query: { username: username } });
};
//获取测试点状态
const getTestCaseClass = (status: string) => {
  return status === "Accepted" ? "test-case-box AC" : "test-case-box";
};
//更新分享代码权限
const handleUpdateShareCode = () => {
  if (shareLoading.value) return;
  const nextShare = !submissionData.value.share;
  shareLoading.value = true;
  updateShareCode(submissionData.value.submissionId)
    .then((res) => {
      ElMessage({
        message: nextShare ? "分享成功" : "已取消分享",
        grouping: true,
        type: "success",
        plain: true,
      });
      submissionData.value.share = nextShare;
    })
    .catch((err) => {
      console.log(err.message);
    })
    .finally(() => {
      shareLoading.value = false;
    });
};
//复制代码
const copyCode = async () => {
  try {
    await toClipboard(submissionData.value.code);
    ElMessage.success("代码已复制到剪贴板");
  } catch (err) {
    ElMessage.warning("复制失败,请手动复制");
    console.log(err);
  }
};
</script>

<style lang="css" scoped>
.container {
  width: 100%;
  height: 100%;
}
:deep(.el-descriptions__content) {
  font-size: 15px;
  font-weight: bold;
}
:deep(.el-tag__content) {
  font-size: 14px;
  font-weight: bold;
}
:deep(.el-alert__title) {
  font-size: 22px;
  font-weight: bold;
}
:deep(.el-alert__content) {
  margin-left: 10px;
}
.error-info {
  font-size: 15px;
  font-family: Monaco, Consolas, monospace;
  white-space: pre-wrap;
  color: var(--ym-output-text);
  line-height: 1.5;
}
.test-case-list {
  grid-template-columns: repeat(auto-fill, minmax(min(100%, 280px), 1fr));
}

.test-case-box {
  min-width: 0;
  border: 1px solid var(--ym-danger-color);
  border-left: 3px solid var(--ym-danger-color);
  border-radius: 5px;
  padding: 15px 16px;
  color: var(--ym-danger-color);
  background-color: var(--ym-surface);
  text-align: center;
}

.test-case-box.AC {
  border-color: var(--ym-success-color);
  color: var(--ym-success-color);
}

.status-detail-hold {
  min-height: 920px;
}

.status-sk-banner {
  display: flex;
  align-items: center;
  gap: 14px;
  min-height: 110px;
  padding: 20px;
  box-sizing: border-box;
  border-radius: 4px;
  background-color: var(--el-fill-color-light);
}

.status-sk-banner-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
  flex: 1;
  min-width: 0;
}

.status-sk-banner-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
}

.status-sk-desc-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px 24px;
}

.status-sk-desc-item {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 28px;
}

.status-sk-case-grid {
  display: grid;
  gap: 12px;
}

.status-sk-case {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 118px;
  padding: 15px 16px;
  box-sizing: border-box;
  border: 1px solid var(--el-border-color-lighter);
  border-left: 3px solid var(--el-border-color);
  border-radius: 5px;
  background-color: var(--ym-surface);
}

.status-sk-code {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 4px 0;
}

.status-sk-code :deep(.el-skeleton__item) {
  display: block;
}

@media screen and (max-width: 960px) {
  .status-sk-desc-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media screen and (max-width: 560px) {
  .status-sk-desc-grid {
    grid-template-columns: 1fr;
  }
}

@media screen and (min-width: 1024px) {
  .container {
    padding: 10px 25px;
  }
}
</style>
