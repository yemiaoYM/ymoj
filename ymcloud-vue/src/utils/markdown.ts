import createDOMPurify from 'dompurify';

/**
 * 每个编辑器仅允许自身创建的本地图片，普通预览不开放 Blob URL
 */
export function createMarkdownSanitizer(isLocalImage: (url: string) => boolean = () => false) {
  const purifier = createDOMPurify(window);
  purifier.addHook('uponSanitizeAttribute', (node, attribute) => {
    if (node.tagName === 'IMG' && attribute.attrName === 'src' && isLocalImage(attribute.attrValue)) {
      attribute.forceKeepAttr = true;
    }
  });
  purifier.addHook('afterSanitizeAttributes', (node) => {
    if (node.tagName === 'IMG') {
      const src = node.getAttribute('src');
      if (src && !isLocalImage(src)) {
        const link = document.createElement('a');
        link.href = src;
        if (!['http:', 'https:'].includes(link.protocol)) {
          node.removeAttribute('src');
        }
      }
      node.setAttribute('referrerpolicy', 'no-referrer');
    }
    if (node.tagName === 'A' && node.getAttribute('target') === '_blank') {
      node.setAttribute('rel', 'noopener noreferrer');
    }
  });
  return (html: string): string => purifier.sanitize(html, {
    ADD_ATTR: ['target'],
    FORBID_TAGS: ['style', 'iframe', 'object', 'embed', 'form'],
  });
}

/** 所有预览入口净化最终 HTML，同时保留渲染器生成的公式与代码样式 */
export const sanitizeMarkdown = createMarkdownSanitizer();
