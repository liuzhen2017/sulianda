<template>
  <el-dialog title="打印箱唛" :visible.sync="dialogVisible" width="560px" append-to-body top="4vh" @closed="html = ''">
    <el-form size="small" :inline="true" class="label-options" @submit.native.prevent>
      <el-form-item label="标签纸">
        <el-radio-group v-model="size" @change="onSizeChange">
          <el-radio-button v-for="s in sizes" :key="s.value" :label="s.value">{{ s.label }}<template v-if="s.value !== 'a4'"> mm</template></el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item>
        <el-checkbox v-model="showPackages" @change="rebuild">显示箱内单号</el-checkbox>
      </el-form-item>
    </el-form>
    <div class="label-count">
      共 <b>{{ boxes.length }}</b> 张：<span class="mono">{{ boxNos }}</span>
    </div>
    <div v-loading="building" class="label-preview-wrap">
      <iframe v-if="html" class="label-preview" :srcdoc="html" :style="previewStyle"></iframe>
    </div>
    <div class="label-tip">
      <template v-if="currentSpec.value === 'a4'">打印时纸张选 A4，缩放 100%，关闭“页眉和页脚”。</template>
      <template v-else>打印时纸张尺寸选 {{ currentSpec.width }}×{{ currentSpec.height }} mm（打印机驱动里没有这个规格时先添加），边距选“无”，缩放 100%，关闭“页眉和页脚”。</template>
    </div>
    <div slot="footer" class="dialog-footer">
      <el-button type="primary" icon="el-icon-printer" :loading="printing" :disabled="building || !html" @click="doPrint">打 印</el-button>
      <el-button @click="dialogVisible = false">关 闭</el-button>
    </div>
  </el-dialog>
</template>

<script>
import { buildLabelHtml, printHtml, LABEL_SIZES, getSavedLabelSize, saveLabelSize } from "@/utils/boxLabel";

/**
 * 箱唛打印预览：boxes 为箱详情数组(含 packages)
 * 用法：<box-label-print :visible.sync="printOpen" :boxes="printBoxes" />
 */
export default {
  name: "BoxLabelPrint",
  props: {
    visible: { type: Boolean, default: false },
    boxes: { type: Array, default: () => [] }
  },
  data() {
    return {
      dialogVisible: false,
      sizes: LABEL_SIZES,
      size: getSavedLabelSize(),
      showPackages: true,
      html: "",
      building: false,
      printing: false
    };
  },
  computed: {
    currentSpec() {
      return this.sizes.find(s => s.value === this.size) || this.sizes[0];
    },
    boxNos() {
      return this.boxes.map(b => b.boxNo).join("、");
    },
    /** 单张按实际大小预览；多张固定高度，内部滚动 */
    previewStyle() {
      const height = this.boxes.length > 1 ? "60vh" : `calc(${this.currentSpec.height}mm + 24px)`;
      return { width: `calc(${this.currentSpec.width}mm + 24px)`, height };
    }
  },
  watch: {
    visible(val) {
      this.dialogVisible = val;
      if (val) {
        this.rebuild();
      }
    },
    dialogVisible(val) {
      this.$emit("update:visible", val);
    },
    boxes() {
      if (this.dialogVisible) {
        this.rebuild();
      }
    }
  },
  methods: {
    async rebuild() {
      if (!this.boxes.length) {
        this.html = "";
        return;
      }
      this.building = true;
      try {
        this.html = await buildLabelHtml(this.boxes, {
          size: this.size,
          showPackages: this.showPackages,
          operator: this.$store.state.user.name
        });
      } finally {
        this.building = false;
      }
    },
    onSizeChange(val) {
      saveLabelSize(val);
      this.rebuild();
    },
    async doPrint() {
      this.printing = true;
      try {
        await printHtml(this.html);
      } catch (e) {
        this.$message.error("打印失败，请重试");
      } finally {
        this.printing = false;
      }
    }
  }
};
</script>

<style scoped lang="scss">
.label-options {
  margin-bottom: 4px;
}
.label-count {
  font-size: 13px;
  color: #606266;
  margin-bottom: 8px;
  word-break: break-all;
}
.mono {
  font-family: Consolas, Menlo, monospace;
}
.label-preview-wrap {
  min-height: 200px;
  text-align: center;
}
.label-preview {
  border: 1px solid #dcdfe6;
  background: #e8eaee;
}
.label-tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.6;
  margin-top: 10px;
}
</style>
