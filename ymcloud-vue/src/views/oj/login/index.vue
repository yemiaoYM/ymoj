<template>
  <el-scrollbar height="100dvh">
    <x-flex class="login-page" vertical align="center" justify="center" :size="20">
      <svg class="friend flight" viewBox="0 0 480 280" fill="none" aria-hidden="true">
        <path class="art-ground" d="M52 244Q214 234 424 244" />
        <path class="art-trail" d="M45 124C80 94 88 132 62 132S49 55 206 76" />
        <g transform="rotate(7 154 151)">
          <path class="art-character" d="M171 83C139 83 136 96 138 118L140 132Q142 150 120 155Q144 160 142 178L140 196Q137 226 177 224" />
          <path class="art-face" d="M155 120l2 7m19-9 1 7" />
          <path class="art-detail" d="M166 140l8-2M151 220l-26 8-6-11m54 6 20 10 13-4M155 173q33-5 52-36m-28 28 14-26" />
        </g>
        <g transform="rotate(-10 323 153)">
          <path class="art-partner" d="M305 78Q342 76 338 111L336 127Q333 146 356 150Q332 155 334 173L336 193Q339 221 298 219" />
          <path class="art-face" d="M300 113q4-5 8 0m12 1q4-5 8 0" />
          <path class="art-detail" d="M304 133q5 4 10 0m-5 29q-24-1-39-27m45 41-26-13M302 219l-14 13-13-2m50-14 8 23h14" />
        </g>
        <path class="art-paper" d="M193 62 302 28 257 100 232 81 217 96 219 76Z" />
        <path class="art-question" d="M219 76 302 28 232 81 217 96" />
        <path class="art-detail art-small" d="M324 40l9-9m0 20 14-3" />
      </svg>
      <svg class="friend study" viewBox="0 0 480 280" fill="none" aria-hidden="true">
        <path class="art-ground" d="M57 244Q238 233 423 244" />
        <g transform="rotate(6 156 152)">
          <path class="art-character" d="M174 76Q136 73 140 112L142 128Q144 145 121 149Q145 154 143 172L141 190Q138 220 180 217" />
          <path class="art-face" d="M158 114l2 7m19-8-1 7" />
          <path class="art-detail" d="M170 135h7M149 215l-12 24h-14m52-22 13 18h13" />
        </g>
        <g transform="rotate(-5 326 151)">
          <path class="art-partner" d="M306 77Q346 75 342 112L340 128Q338 146 361 150Q337 155 339 173L341 191Q344 220 301 218" />
          <path class="art-face" d="M303 116l-1 7m20-6-1 7" />
          <path class="art-detail" d="M302 139l8 1M305 219l-12 16h-13m51-19 12 24h13" />
        </g>
        <path class="art-detail" d="M165 165Q175 194 204 192M319 164Q306 184 281 180" />
        <path class="art-paper" d="M192 139Q219 138 240 150Q262 137 288 139L283 198Q260 197 240 209Q222 197 197 198Z" />
        <path class="art-map" d="M240 150V209M205 157l17 4m-16 8 10 2m40 0 7 6 12-17" />
        <path class="art-question" d="M239 47l7 17 19 2-14 13 4 19-16-10-16 10 4-19-14-13 19-2Z" />
        <path class="art-detail art-small" d="M198 48l-9-8m92 8 8-10" />
      </svg>
      <x-flex class="login-card" :size="0" :wrap="false">
        <x-flex class="brand-panel" vertical :size="28">
          <router-link to="/" aria-label="YMOJ 首页">
            <BrandLogo class="login-logo" dark />
          </router-link>
          <h1>喵语云在线评测平台</h1>
          <div>
            <h2>从一道题开始，积累每一步成长。</h2>
            <p>练习算法，参与竞赛，探索编程的乐趣。<br />在这里，让每一次思考都有收获。</p>
          </div>
          <svg class="brand-art" viewBox="0 0 480 280" fill="none" aria-hidden="true">
            <path class="art-ground" d="M44 244Q233 234 436 244" />
            <g transform="rotate(6 137 152)">
              <path class="art-character" d="M155 76Q117 73 121 112L123 128Q125 145 102 149Q126 154 124 172L122 190Q119 220 161 217" />
              <path class="art-face" d="M139 114l2 7m19-8-1 7m-15 12q6 7 13 0" />
              <path class="art-detail" d="M130 215l-12 24h-14m52-22 13 18h13" />
            </g>
            <g transform="rotate(-6 345 151)">
              <path class="art-partner" d="M325 77Q365 75 361 112L359 128Q357 146 380 150Q356 155 358 173L360 191Q363 220 320 218" />
              <path class="art-face" d="M322 121q4-8 9 0m12 0q4-8 9 0m-21 13q6 7 12 0" />
              <path class="art-detail" d="M324 219l-12 16h-13m51-19 12 24h13" />
            </g>
            <path class="art-detail" d="M149 161q13 28 45 23m137-23q-14 14-37-7" />
            <g class="art-paper" transform="rotate(-18 240 157)">
              <circle cx="211" cy="157" r="26" />
              <circle class="art-question" cx="211" cy="157" r="14" />
              <path d="M236 150h62v27h-12v-13h-11v9h-12v-9h-27" />
            </g>
            <path class="art-question" d="M230 95l-11-13m23 9 3-21m10 25 13-11" />
          </svg>
          <router-link class="admin-entry" to="/admin/login">
            <x-flex align="center" justify="space-between">
              <span>后台管理 <small>管理员登录入口</small></span>
              <el-icon><ArrowRight /></el-icon>
            </x-flex>
          </router-link>
        </x-flex>

        <x-flex class="form-panel" vertical :size="0">
          <el-alert
            v-if="settingLoaded && !registerEnabled"
            class="register-alert"
            title="系统暂未开放新用户注册"
            type="info"
            show-icon
            :closable="false"
          />
          <el-alert
            v-else-if="!settingLoaded && !settingLoading"
            class="register-alert"
            title="注册状态暂时无法获取，请稍后重试"
            type="warning"
            :closable="false"
          >
            <el-link type="primary" @click="loadSystemSetting">重新加载</el-link>
          </el-alert>
          <LoginForm
            v-if="currentView === 'login'"
            :register-enabled="registerEnabled"
            @switchTo="switchView"
          />
          <RegisterForm
            v-else-if="currentView === 'register' && registerEnabled"
            @switchTo="switchView"
            @refreshSetting="loadSystemSetting"
          />
          <ForgetPasswordForm v-else-if="currentView === 'forget'" @switchTo="switchView" />
          <x-flex class="explore-links" justify="center" align="center" :size="32">
            <el-link type="info" underline="never" @click="router.push('/problem')">
              <x-flex inline align="center" :size="8" :wrap="false">
                <el-icon :size="18"><Reading /></el-icon>
                <span>探索题库</span>
              </x-flex>
            </el-link>
            <el-link type="info" underline="never" @click="router.push('/contest')">
              <x-flex inline align="center" :size="8" :wrap="false">
                <el-icon :size="18"><Trophy /></el-icon>
                <span>发现比赛</span>
              </x-flex>
            </el-link>
          </x-flex>
        </x-flex>
      </x-flex>
      <x-flex class="login-footer" justify="center" align="center" :size="20">
        <el-link type="info" underline="never" @click="router.push('/')">
          <x-flex inline align="center" :size="6" :wrap="false">
            <el-icon :size="14"><Back /></el-icon>
            <span>返回首页</span>
          </x-flex>
        </el-link>
        <ThemeSelect />
        <span>YMOJ 喵语云 · 在线评测平台</span>
      </x-flex>
    </x-flex>
  </el-scrollbar>
</template>

<script lang="ts" setup>
//import
import ThemeSelect from '@/components/common/ThemeSelect.vue';
import { ref, defineAsyncComponent, onMounted } from 'vue';
import { ArrowRight, Back, Reading, Trophy } from '@element-plus/icons-vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { getPublicSystemSetting } from '@/api/system';
import BrandLogo from '@/components/common/BrandLogo.vue';
//login组件不使用异步加载，防止加载慢导致留空
import LoginForm from '@/views/oj/login/child/LoginForm.vue';
const RegisterForm = defineAsyncComponent(() => import('./child/RegisterForm.vue'));
const ForgetPasswordForm = defineAsyncComponent(() => import('./child/ForgetPasswordForm.vue'));

//data
const router = useRouter();
type ViewType = 'login' | 'register' | 'forget';
const currentView = ref<ViewType>('login');
const registerEnabled = ref(false);
const settingLoaded = ref(false);
const settingLoading = ref(true);

//methods
const loadSystemSetting = async () => {
  settingLoading.value = true;
  try {
    const res = await getPublicSystemSetting();
    registerEnabled.value = res.data.data.registerEnabled;
    settingLoaded.value = true;
  } catch {
    registerEnabled.value = false;
    settingLoaded.value = false;
  } finally {
    settingLoading.value = false;
    if (!registerEnabled.value && currentView.value === 'register') {
      currentView.value = 'login';
    }
  }
};

const switchView = async (view: ViewType) => {
  if (view === 'register') {
    await loadSystemSetting();
    if (!registerEnabled.value) {
      if (settingLoaded.value) {
        ElMessage.warning('系统暂未开放新用户注册');
      }
      return;
    }
  }
  currentView.value = view;
};

onMounted(() => {
  loadSystemSetting();
});
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100dvh;
  padding: 20px 24px;
  background: var(--ym-auth-page);
}

.friend {
  /* 每组插画只占卡片与屏幕边缘之间的留白 */
  position: absolute;
  width: min(440px, calc((100% - 1000px) / 2));
  height: auto;
  pointer-events: none;
  stroke-linecap: round;
  stroke-linejoin: round;
  opacity: 0.48;
}

.flight {
  left: calc((100% - 1000px) / 4);
  top: 30%;
  transform: translate(-50%, -50%);
}

.study {
  right: calc((100% - 1000px) / 4);
  bottom: 30%;
  transform: translate(50%, 50%);
}

.art-ground {
  stroke: var(--el-border-color);
  stroke-width: 1.5;
}

.art-character,
.art-partner {
  stroke: var(--el-color-primary);
  stroke-width: 15;
}

.art-partner {
  stroke: var(--el-text-color-secondary);
}

.art-face,
.art-detail,
.art-paper {
  stroke: var(--el-text-color-primary);
  stroke-width: 3;
}

.art-detail {
  stroke-width: 2.5;
}

.art-small {
  opacity: 0.35;
}

.art-paper {
  fill: var(--el-bg-color);
  stroke-width: 2;
}

.art-map,
.art-question {
  stroke: var(--el-color-primary);
  stroke-width: 1.5;
}

.art-question {
  stroke-width: 2.5;
}

.art-trail {
  stroke: var(--el-text-color-placeholder);
  stroke-width: 1.5;
  stroke-dasharray: 3 7;
}

.login-card {
  width: 1000px;
  max-width: 100%;
  min-height: 632px;
  overflow: hidden;
  border-radius: 18px;
  background: var(--ym-surface);
  box-shadow: 0 12px 45px var(--ym-auth-shadow);
}

.brand-panel {
  width: 46%;
  padding: 32px 44px 24px;
  color: var(--el-text-color-primary);
  background: var(--el-color-primary-light-9);
}

.login-logo {
  width: 208px;
  /* 原图自带透明留白，抵消留白以对齐正文的可见左边缘 */
  margin: -12px 0 0 -10px;
}

.brand-panel h1 {
  font-size: 26px;
  font-weight: 500;
}

.brand-panel h2 {
  margin: 10px 0 14px;
  font-size: 18px;
}

.brand-panel p {
  color: var(--el-text-color-regular);
  font-size: 16px;
  line-height: 1.9;
}

.brand-art {
  width: 100%;
  height: 180px;
  margin: auto 0;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.admin-entry {
  padding-top: 20px;
  border-top: 1px solid var(--el-color-primary-light-7);
  min-height: 48px;
  color: var(--el-text-color-primary);
  font-size: 16px;
  text-decoration: none;
}

.admin-entry small {
  margin-left: 12px;
  color: var(--el-text-color-regular);
  font-size: 14px;
}

.admin-entry:hover {
  color: var(--el-color-primary);
}

.form-panel {
  --el-border-radius-base: 8px;
  flex: 1;
  min-width: 0;
  padding: 32px 44px 24px;
}

.register-alert {
  margin-bottom: 16px;
}

.explore-links {
  margin-top: auto;
  padding-top: 20px;
  border-top: 1px solid var(--el-border-color-lighter);
  min-height: 48px;
}

.explore-links .el-link {
  --el-link-text-color: var(--el-text-color-regular);
}

.login-footer {
  color: var(--el-text-color-regular);
  font-size: 14px;
}

.login-footer .el-link {
  font-size: 14px;
}

@media (max-width: 1199px) {
  .friend {
    display: none;
  }
}

@media (max-width: 760px) {
  .login-page {
    padding: 20px 16px;
  }

  .login-card {
    /* XFlex 使用行内方向，窄屏覆盖为纵向 */
    flex-direction: column !important;
    width: 100%;
    max-width: 460px;
    min-height: 0;
  }

  .brand-panel {
    width: 100%;
    padding: 24px;
  }

  .brand-panel > h1,
  .brand-panel > div,
  .brand-art {
    display: none;
  }

  .admin-entry {
    padding-top: 16px;
  }

  .form-panel {
    padding: 20px 24px;
  }

  .explore-links {
    margin-top: 24px;
  }
}
</style>
