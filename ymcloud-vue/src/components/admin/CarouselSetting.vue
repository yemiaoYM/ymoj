<template>
  <x-flex class="admin-page carousel-management" vertical :size="16">
    <el-card v-loading="loading">
      <template #header>
        <x-flex align="center" justify="space-between">
          <x-flex align="center" :size="10">
            <el-text tag="b" type="primary" size="large">首页轮播图</el-text>
            <el-tag v-if="dirty" type="warning" effect="plain">未保存</el-tag>
          </x-flex>
          <x-flex class="list-actions" align="center" justify="flex-end" :size="8">
            <el-tooltip content="刷新" placement="top">
              <el-button circle icon="Refresh" :disabled="loading || busy" @click="onReload">刷新</el-button>
            </el-tooltip>
          </x-flex>
        </x-flex>
      </template>

      <x-flex vertical :size="16">
        <x-flex align="flex-start" :size="16">
          <x-flex v-for="(image, index) in images" :key="image" class="carousel-item" vertical :size="8">
            <el-image
              class="carousel-image"
              fit="cover"
              preview-teleported
              :alt="`轮播图 ${index + 1}`"
              :src="image"
              :preview-src-list="images"
              :initial-index="index"
            />
            <x-flex class="row-actions" justify="center" :size="16" :wrap="false">
              <el-tooltip content="前移" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="ArrowLeft"
                  :disabled="busy || index === 0"
                  @click="onMove(index, -1)"
                >
                  前移
                </el-button>
              </el-tooltip>
              <el-tooltip content="后移" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="ArrowRight"
                  :disabled="busy || index === images.length - 1"
                  @click="onMove(index, 1)"
                >
                  后移
                </el-button>
              </el-tooltip>
              <el-tooltip content="移除" placement="top">
                <el-button
                  link
                  type="primary"
                  icon="Delete"
                  :disabled="busy"
                  @click="onRemove(index)"
                >
                  移除
                </el-button>
              </el-tooltip>
            </x-flex>
          </x-flex>
          <ImageCropUpload
            v-if="images.length < 10"
            :disabled="!loaded || busy"
            :aspect-ratio="[16, 9]"
            :output-width="1600"
            @cropped="onUpload"
          >
            <el-button
              class="carousel-add"
              aria-label="添加轮播图"
              icon="Plus"
              :disabled="!loaded || busy"
              :loading="uploading"
            />
          </ImageCropUpload>
        </x-flex>
        <x-flex v-if="pendingUpload" align="center" :size="8">
          <el-text type="warning">上传失败</el-text>
          <el-button size="small" :disabled="busy" @click="onUpload(pendingUpload)">重试上传</el-button>
        </x-flex>
      </x-flex>

      <template #footer>
        <x-flex class="form-actions" :size="8">
          <el-button type="primary" :loading="saving" :disabled="!loaded || uploading" @click="onSave">
            保存
          </el-button>
        </x-flex>
      </template>
    </el-card>
  </x-flex>
</template>

<script setup lang="ts">
//import
import modal from '@/plugins/modal';
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import ImageCropUpload from '@/components/common/ImageCropUpload.vue';
import { getPublicCarousel, saveCarousel, uploadCarousel } from '@/api/system';
import { useAsyncChange } from '@/hooks/async/useAsyncChange';

//data
const images = ref<string[]>([]);
const loaded = ref(false);
const loading = ref(false);
const { pending: saving, beforeChange: saveImages } = useAsyncChange();
const uploading = ref(false);
const dirty = ref(false);
const pendingUpload = ref<File | null>(null);
const busy = computed(() => saving.value || uploading.value);
let disposed = false;

//methods
async function handleLoad() {
  loading.value = true;
  loaded.value = false;
  try {
    const response = await getPublicCarousel();
    if (!disposed) {
      images.value = response.data.data;
      loaded.value = true;
      dirty.value = false;
      pendingUpload.value = null;
    }
  } catch {
    // 请求层已提示加载失败
  } finally {
    if (!disposed) {
      loading.value = false;
    }
  }
}

async function onReload() {
  if (loading.value || busy.value) {
    return;
  }
  if (dirty.value || pendingUpload.value) {
    try {
      await modal.confirm('重新加载将丢弃未保存的轮播列表，是否继续？', '重新加载');
    } catch {
      return;
    }
  }
  if (!disposed && !busy.value && !loading.value) {
    await handleLoad();
  }
}

async function onUpload(file: File) {
  if (!loaded.value || busy.value || images.value.length >= 10) {
    return;
  }
  uploading.value = true;
  try {
    const response = await uploadCarousel(file);
    if (!disposed) {
      const urls = response.data.data;
      const uploadedUrl = urls[urls.length - 1];
      if (!uploadedUrl) {
        ElMessage.error('未收到轮播图片地址');
        pendingUpload.value = file;
        return;
      }
      images.value.push(uploadedUrl);
      dirty.value = true;
      pendingUpload.value = null;
      ElMessage.success('图片已上传');
    }
  } catch {
    if (!disposed) {
      pendingUpload.value = file;
    }
  } finally {
    if (!disposed) {
      uploading.value = false;
    }
  }
}

function onMove(index: number, offset: number) {
  if (busy.value || !loaded.value) {
    return;
  }
  const image = images.value.splice(index, 1)[0];
  if (image) {
    images.value.splice(index + offset, 0, image);
    dirty.value = true;
  }
}

function onRemove(index: number) {
  if (!busy.value && loaded.value) {
    images.value.splice(index, 1);
    dirty.value = true;
  }
}

async function onSave() {
  if (!loaded.value || busy.value) {
    return;
  }
  const saved = await saveImages(async () => {
    await saveCarousel(images.value);
  });
  if (saved) {
    dirty.value = false;
    ElMessage.success('保存成功');
  }
}

onMounted(handleLoad);
onBeforeUnmount(() => {
  disposed = true;
  pendingUpload.value = null;
});
</script>

<style scoped src="@/assets/styles/admin-page.css"></style>

<style scoped>
.carousel-item,
.carousel-add {
  width: 224px;
}

.carousel-image,
.carousel-add {
  aspect-ratio: 16 / 9;
  height: auto;
}

.carousel-image {
  width: 100%;
  border-radius: var(--el-border-radius-base);
}

.carousel-add {
  font-size: 28px;
  border-style: dashed;
}
</style>
