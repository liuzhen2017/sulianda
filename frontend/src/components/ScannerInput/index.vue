<template>
  <div class="scanner-input">
    <el-input
      ref="input"
      v-model="inner"
      :placeholder="placeholder"
      :disabled="disabled"
      :maxlength="maxlength"
      size="large"
      clearable
      autocomplete="off"
      @blur="onBlur"
    >
      <template slot="prepend"><i class="el-icon-full-screen"></i></template>
      <template slot="append">
        <el-button icon="el-icon-plus" :disabled="disabled || !inner.trim()" @click="emitScan(inner)">录入</el-button>
      </template>
    </el-input>
  </div>
</template>

<script>
/**
 * 扫码枪输入框
 *
 * 得力14881S 这类扫码枪是 HID 键盘设备：扫码后把单号逐个字符“打字”到光标所在位置，最后补一个回车。
 * 所以这里在 document 上监听 keydown：
 *  - 焦点在本输入框：回车即提交，取输入框的值（输入法合成时取按键缓冲）
 *  - 焦点不在本输入框（比如刚点过按钮）：按“字符间隔”识别扫码枪的高速输入并提交，同时拦掉回车，防止误触发聚焦的按钮
 *  - 正在其他输入框/下拉框里打字时不处理
 */
const MIN_BURST_LENGTH = 4;

function isEditable(el) {
  if (!el || el.nodeType !== 1) {
    return false;
  }
  const tag = el.tagName;
  if (tag === 'INPUT') {
    return !['button', 'checkbox', 'radio', 'submit', 'reset', 'file', 'range'].includes(el.type) && !el.readOnly && !el.disabled;
  }
  return tag === 'TEXTAREA' || tag === 'SELECT' || el.isContentEditable;
}

function inFloatingPanel(el) {
  return !!(el && el.closest && el.closest('.el-dialog__wrapper, .el-select-dropdown, .el-picker-panel, .el-message-box, .el-popover, .el-dropdown-menu, .el-drawer'));
}

export default {
  name: "ScannerInput",
  props: {
    placeholder: { type: String, default: "请扫描条码" },
    disabled: { type: Boolean, default: false },
    // 字符间隔超过该值(毫秒)视为人工输入，清空缓冲
    maxCharInterval: { type: Number, default: 60 },
    maxlength: { type: Number, default: 64 }
  },
  data() {
    return {
      inner: "",
      buffer: "",
      lastKeyTime: 0,
      timer: null
    };
  },
  mounted() {
    document.addEventListener("keydown", this.onGlobalKeydown, true);
    this.focus();
  },
  beforeDestroy() {
    document.removeEventListener("keydown", this.onGlobalKeydown, true);
    clearTimeout(this.timer);
  },
  methods: {
    focus() {
      this.$nextTick(() => {
        const el = this.inputEl();
        if (el && !el.disabled) {
          el.focus();
        }
      });
    },
    inputEl() {
      const comp = this.$refs.input;
      if (!comp || !comp.$el) {
        return null;
      }
      return comp.$el.querySelector("input");
    },
    resetBuffer() {
      this.buffer = "";
      this.lastKeyTime = 0;
      clearTimeout(this.timer);
    },
    onBlur() {
      // 焦点跑到按钮/空白处时拉回来；跑到别的输入框或弹层里时不抢
      setTimeout(() => {
        const active = document.activeElement;
        if (active && (isEditable(active) || inFloatingPanel(active))) {
          return;
        }
        this.focus();
      }, 150);
    },
    onGlobalKeydown(e) {
      if (this.disabled) {
        return;
      }
      const own = this.inputEl();
      const inOwn = !!own && e.target === own;

      if (e.key === "Enter") {
        if (inOwn) {
          e.preventDefault();
          // 扫码枪的高速输入优先用按键缓冲(不受输入法合成影响)；人工慢慢输入时缓冲会被清空，退回输入框的值
          const typed = this.inner.replace(/\s+/g, "");
          const useBuffer = this.buffer.length >= MIN_BURST_LENGTH && this.buffer.length >= typed.length;
          this.emitScan(useBuffer ? this.buffer : (typed || this.buffer));
        } else if (this.buffer.length >= MIN_BURST_LENGTH) {
          e.preventDefault();
          this.emitScan(this.buffer);
        } else {
          this.resetBuffer();
        }
        return;
      }
      if (e.key === "Escape") {
        this.resetBuffer();
        return;
      }
      if (e.key.length !== 1 || e.ctrlKey || e.metaKey || e.altKey) {
        return;
      }
      if (!inOwn && isEditable(e.target)) {
        this.resetBuffer();
        return;
      }
      const now = Date.now();
      if (this.buffer && now - this.lastKeyTime > this.maxCharInterval) {
        this.buffer = "";
      }
      this.lastKeyTime = now;
      this.buffer += e.key;
      clearTimeout(this.timer);
      this.timer = setTimeout(this.resetBuffer, 200);
      if (!inOwn) {
        // 焦点在按钮上时不要让扫码枪的字符触发页面快捷键/按钮
        e.preventDefault();
      }
    },
    emitScan(code) {
      code = (code || "").replace(/\s+/g, "");
      this.inner = "";
      this.resetBuffer();
      if (!code) {
        this.focus();
        return;
      }
      this.$emit("scan", code);
      this.focus();
    }
  }
};
</script>

<style scoped lang="scss">
.scanner-input {
  .el-input-group__prepend {
    background: #ecf5ff;
    color: #409eff;
    font-size: 20px;
  }
  ::v-deep .el-input__inner {
    height: 48px;
    line-height: 48px;
    font-size: 20px;
    letter-spacing: 1px;
    font-family: Consolas, Menlo, monospace;
  }
}
</style>
