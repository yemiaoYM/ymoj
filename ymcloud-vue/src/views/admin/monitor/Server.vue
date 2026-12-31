<template>
  <x-flex v-loading="loading" class="admin-page server-monitor" vertical :size="16">
    <el-card>
      <template #header>
        <x-flex align="center" justify="space-between">
          <el-text tag="b" type="primary" size="large">服务器信息</el-text>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-tooltip content="刷新" placement="top">
              <el-button circle icon="Refresh" :disabled="loading" @click="getList">刷新</el-button>
            </el-tooltip>
          </x-flex>
        </x-flex>
      </template>
      <dl class="info-grid">
        <div class="info-item">
          <dt class="info-label">服务器名称</dt>
          <dd class="info-value">{{ server?.sys?.computerName || '—' }}</dd>
        </div>
        <div class="info-item">
          <dt class="info-label">操作系统</dt>
          <dd class="info-value">{{ server?.sys?.osName || '—' }}</dd>
        </div>
        <div class="info-item">
          <dt class="info-label">服务器 IP</dt>
          <dd class="info-value">{{ server?.sys?.computerIp || '—' }}</dd>
        </div>
        <div class="info-item">
          <dt class="info-label">系统架构</dt>
          <dd class="info-value">{{ server?.sys?.osArch || '—' }}</dd>
        </div>
      </dl>
    </el-card>

    <div class="server-grid">
      <el-card>
        <template #header>
          <el-text tag="b" type="primary" size="large">CPU</el-text>
        </template>
        <el-table :data="cpuRows">
          <el-table-column label="属性" prop="label" />
          <el-table-column label="值" prop="value" align="right" />
        </el-table>
      </el-card>

      <el-card>
        <template #header>
          <el-text tag="b" type="primary" size="large">内存</el-text>
        </template>
        <el-table :data="memoryRows">
          <el-table-column label="属性" prop="label" />
          <el-table-column label="内存" align="right">
            <template #default="{ row }">
              <span :class="{ 'usage-danger': row.memDanger }">{{ row.mem }}</span>
            </template>
          </el-table-column>
          <el-table-column label="JVM" align="right">
            <template #default="{ row }">
              <span :class="{ 'usage-danger': row.jvmDanger }">{{ row.jvm }}</span>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>

    <el-card>
      <template #header>
        <el-text tag="b" type="primary" size="large">Java 虚拟机</el-text>
      </template>
      <dl class="info-grid">
        <div class="info-item">
          <dt class="info-label">Java 名称</dt>
          <dd class="info-value">{{ server?.jvm?.name || '—' }}</dd>
        </div>
        <div class="info-item">
          <dt class="info-label">Java 版本</dt>
          <dd class="info-value">{{ server?.jvm?.version || '—' }}</dd>
        </div>
        <div class="info-item">
          <dt class="info-label">启动时间</dt>
          <dd class="info-value">{{ server?.jvm?.startTime || '—' }}</dd>
        </div>
        <div class="info-item">
          <dt class="info-label">运行时长</dt>
          <dd class="info-value">{{ server?.jvm?.runTime || '—' }}</dd>
        </div>
        <div class="info-item info-item--full">
          <dt class="info-label">安装路径</dt>
          <dd class="info-value">{{ server?.jvm?.home || '—' }}</dd>
        </div>
        <div class="info-item info-item--full">
          <dt class="info-label">项目路径</dt>
          <dd class="info-value">{{ server?.sys?.userDir || '—' }}</dd>
        </div>
        <div class="info-item info-item--full">
          <dt class="info-label">运行参数</dt>
          <dd class="info-value info-value--mono">{{ server?.jvm?.inputArgs || '—' }}</dd>
        </div>
      </dl>
    </el-card>

    <el-card>
      <template #header>
        <el-text tag="b" type="primary" size="large">磁盘状态</el-text>
      </template>
      <el-table :data="server?.sysFiles ?? []">
        <el-table-column label="盘符路径" prop="dirName" min-width="140" show-overflow-tooltip />
        <el-table-column label="文件系统" prop="sysTypeName" min-width="104" show-overflow-tooltip />
        <el-table-column label="盘符类型" prop="typeName" min-width="140" show-overflow-tooltip />
        <el-table-column label="总大小" prop="total" min-width="104" align="right" />
        <el-table-column label="可用大小" prop="free" min-width="104" align="right" />
        <el-table-column label="已用大小" prop="used" min-width="104" align="right" />
        <el-table-column label="使用率" min-width="96" align="right">
          <template #default="{ row }">
            <span :class="{ 'usage-danger': row.usage > 80 }">{{ row.usage }}%</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </x-flex>
</template>

<script setup lang="ts">
//import
import { computed, onMounted, ref } from 'vue';
import { getServerConfig } from '@/api/system';
import { useLoading } from '@/hooks/async/useLoading';
import type { Server } from '@/types/system';

//data
const { loading, withLoading } = useLoading();
const server = ref<Server | null>(null);

const cpuRows = computed(() => {
  const cpu = server.value?.cpu;
  return [
    { label: '核心数', value: cpu ? String(cpu.cpuNum) : '—' },
    { label: '用户使用率', value: cpu ? `${cpu.used}%` : '—' },
    { label: '系统使用率', value: cpu ? `${cpu.sys}%` : '—' },
    { label: '当前空闲率', value: cpu ? `${cpu.free}%` : '—' },
  ];
});

const memoryRows = computed(() => {
  const mem = server.value?.mem;
  const jvm = server.value?.jvm;
  return [
    { label: '总内存', mem: mem ? `${mem.total} G` : '—', jvm: jvm ? `${jvm.total} M` : '—', memDanger: false, jvmDanger: false },
    { label: '已用内存', mem: mem ? `${mem.used} G` : '—', jvm: jvm ? `${jvm.used} M` : '—', memDanger: false, jvmDanger: false },
    { label: '剩余内存', mem: mem ? `${mem.free} G` : '—', jvm: jvm ? `${jvm.free} M` : '—', memDanger: false, jvmDanger: false },
    {
      label: '使用率',
      mem: mem ? `${mem.usage}%` : '—',
      jvm: jvm ? `${jvm.usage}%` : '—',
      memDanger: !!mem && mem.usage > 80,
      jvmDanger: !!jvm && jvm.usage > 80,
    },
  ];
});

//methods
const getList = () => withLoading(async () => {
  try {
    const res = await getServerConfig();
    server.value = res.data.data;
  } catch {
    // 请求层已提示查询失败，保留当前数据
  }
});

onMounted(() => {
  getList();
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.server-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 32px;
  margin: 0;
}

.info-item {
  display: flex;
  align-items: baseline;
  gap: 16px;
  min-width: 0;
  padding: 10px 12px;
  border-bottom: 1px solid var(--el-table-border-color);
  transition: background-color 0.2s;
}

.info-item:hover {
  background-color: var(--el-table-row-hover-bg-color);
}

.info-item--full {
  grid-column: 1 / -1;
}

.info-label {
  flex: none;
  width: 96px;
  color: var(--ym-table-heading);
  font-size: 13px;
  font-weight: 500;
  white-space: nowrap;
}

.info-value {
  flex: 1;
  min-width: 0;
  margin: 0;
  color: var(--el-text-color-regular);
  font-size: 14px;
  overflow-wrap: anywhere;
}

.info-value--mono {
  font-size: 13px;
  line-height: 1.7;
}

.usage-danger {
  color: var(--el-color-danger);
  font-weight: 600;
}

@media (max-width: 960px) {
  .server-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .info-grid {
    grid-template-columns: 1fr;
  }

  .info-label {
    width: 84px;
  }
}
</style>
