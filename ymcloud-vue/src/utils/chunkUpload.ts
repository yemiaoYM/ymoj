import type { AxiosProgressEvent } from 'axios';
import type { ApiResult } from '@/types';
import type {
  FileUploadInitDTO,
  FileUploadInitVO,
  FileUploadPartVO,
  StorageFileVO,
} from '@/types/storage';

const HASH_CHUNK_BYTES = 4 * 1024 * 1024;
const PART_CONCURRENCY = 3;
const PART_MAX_RETRIES = 2;

const SHA256_K = new Uint32Array([
  0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
  0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
  0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
  0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
  0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
  0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
  0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
  0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
]);

/**
 * 增量 SHA-256 计算器，恒定内存开销且兼容非 HTTPS 环境
 */
class IncrementalSha256 {
  private readonly state = new Uint32Array([
    0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
    0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19,
  ]);
  private readonly buffer = new Uint8Array(64);
  private readonly words = new Uint32Array(64);
  private bufferLength = 0;
  private totalBytes = 0;

  /**
   * 增量写入一段原始字节
   * @param chunk 当前分块字节数组
   */
  update(chunk: Uint8Array) {
    let offset = 0;
    this.totalBytes += chunk.length;
    if (this.bufferLength > 0) {
      const needed = 64 - this.bufferLength;
      if (chunk.length < needed) {
        this.buffer.set(chunk, this.bufferLength);
        this.bufferLength += chunk.length;
        return;
      }
      this.buffer.set(chunk.subarray(0, needed), this.bufferLength);
      this.compress(this.buffer, 0);
      offset = needed;
      this.bufferLength = 0;
    }
    while (offset + 64 <= chunk.length) {
      this.compress(chunk, offset);
      offset += 64;
    }
    if (offset < chunk.length) {
      this.buffer.set(chunk.subarray(offset), 0);
      this.bufferLength = chunk.length - offset;
    }
  }

  /**
   * 完成填充并输出 64 位小写十六进制摘要
   * @returns 小写 SHA-256 字符串
   */
  digestHex(): string {
    const bitLen = this.totalBytes * 8;
    const highBits = Math.floor(bitLen / 0x100000000);
    const lowBits = bitLen >>> 0;

    this.buffer[this.bufferLength++] = 0x80;
    if (this.bufferLength > 56) {
      this.buffer.fill(0, this.bufferLength, 64);
      this.compress(this.buffer, 0);
      this.bufferLength = 0;
    }
    this.buffer.fill(0, this.bufferLength, 56);
    const view = new DataView(this.buffer.buffer);
    view.setUint32(56, highBits, false);
    view.setUint32(60, lowBits, false);
    this.compress(this.buffer, 0);

    let hex = '';
    for (let i = 0; i < 8; i++) {
      hex += this.state[i].toString(16).padStart(8, '0');
    }
    return hex;
  }

  private compress(block: Uint8Array, offset: number) {
    const w = this.words;
    for (let i = 0; i < 16; i++) {
      const idx = offset + i * 4;
      w[i] = ((block[idx] << 24) | (block[idx + 1] << 16) | (block[idx + 2] << 8) | block[idx + 3]) >>> 0;
    }
    for (let i = 16; i < 64; i++) {
      const s0 = ((w[i - 15] >>> 7) | (w[i - 15] << 25))
        ^ ((w[i - 15] >>> 18) | (w[i - 15] << 14))
        ^ (w[i - 15] >>> 3);
      const s1 = ((w[i - 2] >>> 17) | (w[i - 2] << 15))
        ^ ((w[i - 2] >>> 19) | (w[i - 2] << 13))
        ^ (w[i - 2] >>> 10);
      w[i] = (w[i - 16] + s0 + w[i - 7] + s1) >>> 0;
    }

    let a = this.state[0];
    let b = this.state[1];
    let c = this.state[2];
    let d = this.state[3];
    let e = this.state[4];
    let f = this.state[5];
    let g = this.state[6];
    let h = this.state[7];

    for (let i = 0; i < 64; i++) {
      const s1 = ((e >>> 6) | (e << 26)) ^ ((e >>> 11) | (e << 21)) ^ ((e >>> 25) | (e << 7));
      const ch = (e & f) ^ (~e & g);
      const temp1 = (h + s1 + ch + SHA256_K[i] + w[i]) >>> 0;
      const s0 = ((a >>> 2) | (a << 30)) ^ ((a >>> 13) | (a << 19)) ^ ((a >>> 22) | (a << 10));
      const maj = (a & b) ^ (a & c) ^ (b & c);
      const temp2 = (s0 + maj) >>> 0;

      h = g;
      g = f;
      f = e;
      e = (d + temp1) >>> 0;
      d = c;
      c = b;
      b = a;
      a = (temp1 + temp2) >>> 0;
    }

    this.state[0] = (this.state[0] + a) >>> 0;
    this.state[1] = (this.state[1] + b) >>> 0;
    this.state[2] = (this.state[2] + c) >>> 0;
    this.state[3] = (this.state[3] + d) >>> 0;
    this.state[4] = (this.state[4] + e) >>> 0;
    this.state[5] = (this.state[5] + f) >>> 0;
    this.state[6] = (this.state[6] + g) >>> 0;
    this.state[7] = (this.state[7] + h) >>> 0;
  }
}

/**
 * 分块流式计算本地文件的小写 SHA-256 摘要，避免大文件一次性载入内存
 * @param file 浏览器选中的文件
 * @param onProgress 校验进度回调，取值 0..1
 * @param signal 可选取消信号
 * @returns 64 位小写十六进制 SHA-256
 */
export async function computeFileSha256(
  file: File,
  onProgress?: (ratio: number) => void,
  signal?: AbortSignal,
): Promise<string> {
  const hasher = new IncrementalSha256();
  if (file.size === 0) {
    onProgress?.(1);
    return hasher.digestHex();
  }
  let offset = 0;
  while (offset < file.size) {
    if (signal?.aborted) {
      throw new DOMException('Aborted', 'AbortError');
    }
    const end = Math.min(offset + HASH_CHUNK_BYTES, file.size);
    const buffer = await file.slice(offset, end).arrayBuffer();
    hasher.update(new Uint8Array(buffer));
    offset = end;
    onProgress?.(offset / file.size);
  }
  return hasher.digestHex();
}

export type ChunkUploadStage = 'hashing' | 'uploading' | 'merging' | 'done';

export interface ChunkUploadProgress {
  stage: ChunkUploadStage;
  percentage: number;
  instant?: boolean;
  resumed?: boolean;
}

export interface ChunkUploadEndpoints {
  init: (data: FileUploadInitDTO, signal?: AbortSignal) => Promise<{ data: ApiResult<FileUploadInitVO> }>;
  uploadDirect: (
    data: FormData,
    onProgress?: (event: AxiosProgressEvent) => void,
    signal?: AbortSignal,
  ) => Promise<{ data: ApiResult<StorageFileVO> }>;
  uploadPart: (
    sessionId: string,
    partNumber: number,
    data: FormData,
    onProgress?: (event: AxiosProgressEvent) => void,
    signal?: AbortSignal,
  ) => Promise<{ data: ApiResult<FileUploadPartVO> }>;
  complete: (sessionId: string, signal?: AbortSignal) => Promise<{ data: ApiResult<StorageFileVO> }>;
}

export interface ChunkUploadResult {
  file: StorageFileVO;
  instant: boolean;
  resumed: boolean;
}

/**
 * 统一执行秒传探测、小文件直传与大文件分片断点续传
 * @param file 本地待上传文件
 * @param endpoints 当前业务对应的初始化、直传、分片与合并接口
 * @param onProgress 阶段与总进度回调
 * @param signal 可选取消信号（取消保留已传分片以便下次续传）
 * @returns 已登记文件及是否命中秒传/续传标记
 */
export async function uploadFileWithResume(
  file: File,
  endpoints: ChunkUploadEndpoints,
  onProgress?: (progress: ChunkUploadProgress) => void,
  signal?: AbortSignal,
): Promise<ChunkUploadResult> {
  onProgress?.({ stage: 'hashing', percentage: 0 });
  const sha256 = await computeFileSha256(
    file,
    ratio => onProgress?.({ stage: 'hashing', percentage: Math.round(ratio * 100) }),
    signal,
  );
  if (signal?.aborted) {
    throw new DOMException('Aborted', 'AbortError');
  }

  const initRes = await endpoints.init(
    {
      fileName: file.name,
      contentType: file.type || null,
      fileSize: file.size,
      sha256,
    },
    signal,
  );
  const init = initRes.data.data;

  if (init.status === 'INSTANT' && init.file) {
    onProgress?.({ stage: 'done', percentage: 100, instant: true });
    return { file: init.file, instant: true, resumed: false };
  }

  if (init.status === 'DIRECT') {
    onProgress?.({ stage: 'uploading', percentage: 0 });
    const form = new FormData();
    form.append('file', file);
    const directRes = await endpoints.uploadDirect(
      form,
      event => {
        const pct = Math.min(99, Math.round((event.loaded / Math.max(file.size, 1)) * 100));
        onProgress?.({ stage: 'uploading', percentage: pct });
      },
      signal,
    );
    onProgress?.({ stage: 'done', percentage: 100 });
    return { file: directRes.data.data, instant: false, resumed: false };
  }

  const sessionId = init.sessionId;
  const chunkSize = init.chunkSize;
  const totalParts = init.totalParts;
  if (!sessionId || !chunkSize || !totalParts) {
    throw new Error('分片上传会话参数缺失');
  }

  const resumed = init.status === 'RESUME';
  const uploadedSet = new Set(init.uploadedParts ?? []);
  const partProgress = new Map<number, number>();
  let completedBytes = 0;

  for (let partNumber = 1; partNumber <= totalParts; partNumber++) {
    if (uploadedSet.has(partNumber)) {
      const start = (partNumber - 1) * chunkSize;
      completedBytes += Math.min(chunkSize, file.size - start);
    }
  }

  const emitPartProgress = () => {
    let activeBytes = 0;
    partProgress.forEach(value => {
      activeBytes += value;
    });
    const pct = Math.min(99, Math.round(((completedBytes + activeBytes) / Math.max(file.size, 1)) * 100));
    onProgress?.({ stage: 'uploading', percentage: pct, resumed });
  };

  emitPartProgress();

  const pendingParts: number[] = [];
  for (let partNumber = 1; partNumber <= totalParts; partNumber++) {
    if (!uploadedSet.has(partNumber)) {
      pendingParts.push(partNumber);
    }
  }

  let cursor = 0;
  const uploadSinglePart = async (partNumber: number) => {
    const start = (partNumber - 1) * chunkSize;
    const end = Math.min(start + chunkSize, file.size);
    const slice = file.slice(start, end);
    const size = end - start;

    for (let attempt = 0; attempt <= PART_MAX_RETRIES; attempt++) {
      if (signal?.aborted) {
        throw new DOMException('Aborted', 'AbortError');
      }
      try {
        partProgress.set(partNumber, 0);
        const form = new FormData();
        form.append('file', slice, `${file.name}.part${partNumber}`);
        await endpoints.uploadPart(
          sessionId,
          partNumber,
          form,
          event => {
            partProgress.set(partNumber, Math.min(size, event.loaded));
            emitPartProgress();
          },
          signal,
        );
        partProgress.delete(partNumber);
        completedBytes += size;
        emitPartProgress();
        return;
      } catch (error) {
        partProgress.delete(partNumber);
        if (signal?.aborted || attempt === PART_MAX_RETRIES) {
          throw error;
        }
      }
    }
  };

  const workerCount = Math.min(PART_CONCURRENCY, pendingParts.length);
  const workers = Array.from({ length: workerCount }, async () => {
    while (cursor < pendingParts.length) {
      const partNumber = pendingParts[cursor++];
      await uploadSinglePart(partNumber);
    }
  });
  await Promise.all(workers);

  onProgress?.({ stage: 'merging', percentage: 99, resumed });
  const completeRes = await endpoints.complete(sessionId, signal);
  onProgress?.({ stage: 'done', percentage: 100, resumed });
  return { file: completeRes.data.data, instant: false, resumed };
}
