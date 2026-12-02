<template>
  <div class="camera-capture">
    <div class="slots">
      <div v-for="(photo, index) in slotList" :key="index" class="slot" :class="{ 'is-empty': !photo }">
        <template v-if="photo">
          <image-preview :src="photo" width="96" height="96" />
          <div class="slot-actions">
            <i class="el-icon-refresh" title="重拍" @click="openPicker(index)"></i>
            <i class="el-icon-delete" title="删除" @click="removeAt(index)"></i>
          </div>
        </template>
        <div v-else class="slot-empty">
          <div class="slot-label">{{ labels[index] || ('照片' + (index + 1)) }}</div>
          <el-button size="mini" type="primary" plain icon="el-icon-camera" @click="openPicker(index)">拍照</el-button>
          <el-button size="mini" plain icon="el-icon-folder-opened" @click="pickFile(index, false)">选图</el-button>
        </div>
        <div v-if="uploadingIndex === index" class="slot-uploading"><i class="el-icon-loading"></i></div>
      </div>
      <div v-if="showTip" class="slots-tip">已拍 {{ count }}/{{ limit }} 张</div>
    </div>

    <el-dialog title="摄像头拍照" :visible.sync="cameraVisible" :width="isMobile() ? '95%' : '760px'" append-to-body :close-on-click-modal="false" @closed="stopCamera">
      <div class="camera-wrap">
        <video ref="video" autoplay playsinline muted class="camera-video"></video>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" icon="el-icon-camera" :loading="uploading" :disabled="!cameraReady" @click="capture">拍照并上传</el-button>
        <el-button @click="cameraVisible = false">关 闭</el-button>
      </div>
    </el-dialog>

    <!-- 手机上 capture 会直接调起后置摄像头；电脑上等同于选图 -->
    <input ref="fileCapture" type="file" accept="image/jpeg,image/png" capture="environment" hidden @change="onFile" />
    <input ref="filePick" type="file" accept="image/jpeg,image/png" hidden @change="onFile" />
  </div>
</template>

<script>
import request from "@/utils/request";

const MAX_EDGE = 1600;
const JPEG_QUALITY = 0.82;

export default {
  name: "CameraCapture",
  props: {
    // 逗号分隔的照片地址(与项目 image-upload 组件保持一致)
    value: { type: String, default: "" },
    limit: { type: Number, default: 2 },
    // 每个位置的说明文字，如 ['面单照片', '包裹照片']
    labels: { type: Array, default: () => [] },
    showTip: { type: Boolean, default: true }
  },
  data() {
    return {
      list: [],
      cameraVisible: false,
      cameraReady: false,
      stream: null,
      pendingIndex: 0,
      uploading: false,
      uploadingIndex: -1
    };
  },
  computed: {
    slotList() {
      const arr = [];
      for (let i = 0; i < this.limit; i++) {
        arr.push(this.list[i] || "");
      }
      return arr;
    },
    count() {
      return this.list.filter(p => p).length;
    },
    hasWebcam() {
      return !!(navigator.mediaDevices && navigator.mediaDevices.getUserMedia);
    }
  },
  watch: {
    value: {
      handler(val) {
        this.list = (val || "").split(",").map(s => s.trim()).filter(s => s);
      },
      immediate: true
    }
  },
  beforeDestroy() {
    this.stopCamera();
  },
  methods: {
    emitChange() {
      const val = this.list.join(",");
      this.$emit("input", val);
      this.$emit("change", val);
    },
    /** “拍照”：电脑调摄像头，手机直接调相机 */
    openPicker(index) {
      if (navigator.mediaDevices && navigator.mediaDevices.getUserMedia && !this.isMobile()) {
        this.openCamera(index);
      } else {
        this.pickFile(index, true);
      }
    },
    isMobile() {
      return /Android|iPhone|iPad|iPod|Mobile/i.test(navigator.userAgent);
    },
    pickFile(index, useCapture) {
      this.pendingIndex = index;
      const input = useCapture ? this.$refs.fileCapture : this.$refs.filePick;
      input.value = "";
      input.click();
    },
    async openCamera(index) {
      this.pendingIndex = index;
      this.cameraReady = false;
      this.cameraVisible = true;
      try {
        await this.$nextTick();
        const constraints = {
          audio: false,
          video: { facingMode: { ideal: "environment" }, width: { ideal: 1920 }, height: { ideal: 1080 } }
        };
        this.stream = await navigator.mediaDevices.getUserMedia(constraints);
        const video = this.$refs.video;
        video.srcObject = this.stream;
        await video.play();
        this.cameraReady = true;
      } catch (e) {
        this.$message.error("无法打开摄像头：" + (e && e.name === "NotAllowedError" ? "浏览器拒绝了摄像头权限" : e.message));
        this.cameraVisible = false;
        this.stopCamera();
      }
    },
    stopCamera() {
      if (this.stream) {
        this.stream.getTracks().forEach(t => t.stop());
        this.stream = null;
      }
      this.cameraReady = false;
    },
    capture() {
      const video = this.$refs.video;
      if (!video || !video.videoWidth) {
        this.$message.warning("摄像头还没准备好");
        return;
      }
      const canvas = document.createElement("canvas");
      const scale = Math.min(1, MAX_EDGE / Math.max(video.videoWidth, video.videoHeight));
      canvas.width = Math.round(video.videoWidth * scale);
      canvas.height = Math.round(video.videoHeight * scale);
      canvas.getContext("2d").drawImage(video, 0, 0, canvas.width, canvas.height);
      canvas.toBlob(blob => this.upload(blob), "image/jpeg", JPEG_QUALITY);
    },
    onFile(e) {
      const file = e.target.files && e.target.files[0];
      if (!file) {
        return;
      }
      if (!/^image\/(jpeg|png|webp|heic|heif)$/.test(file.type)) {
        this.$message.error("请上传 jpg / png 图片");
        return;
      }
      this.compress(file).then(blob => this.upload(blob)).catch(() => this.$message.error("图片读取失败"));
    },
    /** 前端压缩：最长边 1600px，jpg 82% 质量，手机原图不会被 10MB 上传限制卡住 */
    compress(file) {
      return new Promise((resolve, reject) => {
        const url = URL.createObjectURL(file);
        const img = new Image();
        img.onload = () => {
          URL.revokeObjectURL(url);
          const scale = Math.min(1, MAX_EDGE / Math.max(img.width, img.height));
          const canvas = document.createElement("canvas");
          canvas.width = Math.max(1, Math.round(img.width * scale));
          canvas.height = Math.max(1, Math.round(img.height * scale));
          canvas.getContext("2d").drawImage(img, 0, 0, canvas.width, canvas.height);
          canvas.toBlob(blob => (blob ? resolve(blob) : reject(new Error("compress failed"))), "image/jpeg", JPEG_QUALITY);
        };
        img.onerror = () => {
          URL.revokeObjectURL(url);
          reject(new Error("load failed"));
        };
        img.src = url;
      });
    },
    async upload(blob) {
      if (this.uploading) {
        return;
      }
      const index = this.pendingIndex;
      if (index >= this.limit) {
        return;
      }
      const fd = new FormData();
      fd.append("file", blob, "photo.jpg");
      this.uploading = true;
      this.uploadingIndex = index;
      try {
        const res = await request({ url: "/common/upload", method: "post", data: fd, timeout: 60000 });
        this.$set(this.list, index, res.fileName);
        this.emitChange();
        this.$message.success("照片已保存");
      } catch (e) {
        this.$message.error("照片上传失败，请重试");
      } finally {
        this.uploading = false;
        this.uploadingIndex = -1;
      }
    },
    removeAt(index) {
      this.$set(this.list, index, "");
      this.list = this.list.filter(p => p);
      this.emitChange();
    }
  }
};
</script>

<style scoped lang="scss">
.camera-capture {
  .slots {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 12px;
  }
  .slot {
    position: relative;
    width: 96px;
    height: 96px;
    border-radius: 6px;
    overflow: visible;
    ::v-deep .el-image {
      width: 96px;
      height: 96px;
      border-radius: 6px;
    }
  }
  .slot-actions {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    display: flex;
    justify-content: space-around;
    padding: 3px 0;
    background: rgba(0, 0, 0, 0.5);
    border-radius: 0 0 6px 6px;
    i {
      color: #fff;
      font-size: 16px;
      cursor: pointer;
      &:hover {
        color: #409eff;
      }
    }
  }
  .slot-empty {
    width: 96px;
    height: 96px;
    border: 1px dashed #c0c4cc;
    border-radius: 6px;
    background: #fafafa;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 4px;
    .slot-label {
      font-size: 12px;
      color: #909399;
    }
    .el-button {
      margin-left: 0;
      padding: 5px 8px;
    }
  }
  .slot-uploading {
    position: absolute;
    top: 0;
    right: 0;
    bottom: 0;
    left: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(255, 255, 255, 0.7);
    border-radius: 6px;
    i {
      font-size: 28px;
      color: #409eff;
    }
  }
  .slots-tip {
    font-size: 13px;
    color: #909399;
  }
  .camera-wrap {
    background: #000;
    border-radius: 4px;
    overflow: hidden;
    min-height: 300px;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .camera-video {
    width: 100%;
    max-height: 60vh;
    display: block;
  }
}
</style>
