import { config, XSSPlugin, type GlobalConfig } from 'md-editor-v3';
import katex from 'katex';
import 'katex/dist/katex.min.css';

const color = /^(?:#[\da-f]{3,8}|[a-z]+|rgba?\([\d\s.,%]+\))$/i;

let initialized = false;

/**
 * 原文 HTML 只开放排版属性，不能借 class、定位样式或嵌入内容影响页面
 */
export const configureMarkdown: GlobalConfig['markdownItConfig'] = (md) => {
  md.set({ html: true });
  md.use(XSSPlugin, {
    xss: () => ({
      whiteList: {
        p: ['style', 'align'], div: ['style', 'align'], span: ['style'],
        h1: ['style'], h2: ['style'], h3: ['style'], h4: ['style'], h5: ['style'], h6: ['style'],
        blockquote: ['style'], br: [], hr: [], strong: [], b: [], em: [], i: [],
        u: [], s: [], del: [], sub: [], sup: [], mark: ['style'],
        ul: [], ol: ['start'], li: [], pre: [], code: [],
        table: [], thead: [], tbody: [], tr: [], th: ['align', 'colspan', 'rowspan'],
        td: ['align', 'colspan', 'rowspan'],
        a: ['href', 'title', 'target'], img: ['src', 'alt', 'title', 'width', 'height'],
      },
      stripIgnoreTag: true,
      stripIgnoreTagBody: ['script', 'style', 'iframe', 'object', 'embed', 'form', 'svg', 'math'],
      css: {
        whiteList: {
          color,
          'background-color': color,
          'text-align': /^(left|center|right|justify)$/,
          'font-size': /^(?:[1-4]?\dpx|[0-3](?:\.\d+)?(?:em|rem))$/,
          'font-family': /^[\p{L}\d\s,'"-]+$/u,
          'font-weight': /^(normal|bold|[1-9]00)$/,
          'font-style': /^(normal|italic)$/,
          'text-decoration': /^(none|underline|line-through)$/,
        },
      },
    }),
  });
};

/**
 * 按需初始化 Markdown 渲染器的本地公式引擎与白名单净化配置
 * 仅在首次调用时生效，编辑器与预览器共用同一套实例
 */
export function setupMarkdown() {
  if (initialized) {
    return;
  }
  initialized = true;
  config({
    editorExtensions: { katex: { instance: katex } },
    markdownItConfig: configureMarkdown,
  });
}
