import { fileURLToPath, URL } from 'node:url';
import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';
//仅引入用到的组件与样式
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
//gzip静态资源压缩配置
import viteCompression from 'vite-plugin-compression';

function getPackageName(id: string): string | null {
  const normalized = id.replace(/\\/g, '/');
  const marker = '/node_modules/';
  const index = normalized.lastIndexOf(marker);
  if (index === -1) {
    return null;
  }
  const rest = normalized.slice(index + marker.length);
  const parts = rest.split('/');
  if (!parts[0]) {
    return null;
  }
  return parts[0].startsWith('@') && parts[1] ? `${parts[0]}/${parts[1]}` : parts[0];
}

export default defineConfig({
  plugins: [
    vue(),
    Components({
      resolvers: [ElementPlusResolver()],
    }),
    //gzip静态资源压缩配置
    viteCompression({
      verbose: true,
      disable: false,
      threshold: 10240,
      algorithm: 'gzip',
      ext: '.gz',
    })
  ],
  base: '/',
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
  //只在本地有效
  server: {
    host: true,
    open: false,
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:9091',
        changeOrigin: true,
        secure: false,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      '/files': {
        target: 'http://localhost:9091',
        changeOrigin: true,
        secure: false
      }
    }
  },
  build: {
    sourcemap: false,
    minify: 'terser',
    cssCodeSplit: true,
    chunkSizeWarningLimit: 1000,
    terserOptions: {
      compress: {
        drop_console: true,
        drop_debugger: true
      }
    },
    rollupOptions: {
      input: 'index.html',
      output: {
        //静态资源打包做处理
        chunkFileNames: 'assets/js/[name]-[hash].js',
        entryFileNames: 'assets/js/[name]-[hash].js',
        assetFileNames: 'assets/[ext]/[name]-[hash].[ext]',
        manualChunks(id) {
          if (id.includes('vite/preload-helper') || id.includes('commonjsHelpers')) {
            return 'vue-vendor';
          }
          const pkg = getPackageName(id);
          if (!pkg) {
            return;
          }
          if (
            pkg === 'vue'
            || pkg.startsWith('@vue/')
            || pkg === 'vue-router'
            || pkg === 'pinia'
            || pkg === 'vue-demi'
          ) {
            return 'vue-vendor';
          }
          if (pkg === 'echarts' || pkg === 'zrender') {
            return 'echarts';
          }
          if (pkg === 'katex') {
            return 'katex';
          }
          if (pkg.startsWith('@codemirror/') || pkg.startsWith('@lezer/')) {
            return 'codemirror-v6';
          }
          if (pkg === 'codemirror' || pkg === 'codemirror-editor-vue3') {
            return 'codemirror';
          }
          if (pkg === 'md-editor-v3' || pkg === 'markdown-it' || pkg.startsWith('markdown-it-')) {
            return 'md-editor';
          }
        }
      }
    },
  },
})
