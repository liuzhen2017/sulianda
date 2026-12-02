<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="箱号" prop="boxNo">
        <el-input v-model="queryParams.boxNo" placeholder="请输入箱号" clearable style="width: 170px;" @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="分类/线路" prop="category">
        <el-select v-model="queryParams.category" placeholder="全部分类" clearable style="width: 140px;">
          <el-option v-for="dict in dict.type.busi_box_category" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 120px;">
          <el-option v-for="dict in dict.type.busi_box_status" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="国外单号" prop="trackingNoAbroad">
        <el-input v-model="queryParams.trackingNoAbroad" placeholder="请输入国外单号" clearable style="width: 180px;" @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="装箱日期">
        <el-date-picker v-model="dateRange" size="small" style="width: 240px" value-format="yyyy-MM-dd" type="daterange" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-printer" size="mini" :disabled="multiple" @click="handlePrintBatch" v-hasPermi="['warehouse:box:query']">批量打印箱唛</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="el-icon-s-promotion" size="mini" :disabled="multiple" @click="handleOutbound" v-hasPermi="['warehouse:box:outbound']">批量出库</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['warehouse:box:export']">导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="boxList" @selection-change="handleSelectionChange">
      <!-- 勾选用于批量出库和批量打印箱唛；已出库的箱也可以勾选(补打箱唛)，批量出库时会自动跳过 -->
      <el-table-column type="selection" width="50" align="center" />
      <el-table-column label="箱号" prop="boxNo" min-width="170">
        <template slot-scope="scope"><span class="box-no">{{ scope.row.boxNo }}</span></template>
      </el-table-column>
      <el-table-column label="路由/线路" prop="category" width="110" show-overflow-tooltip />
      <el-table-column label="包裹数" prop="packageCount" width="70" align="center" />
      <el-table-column label="客户" prop="custNames" min-width="140" show-overflow-tooltip />
      <el-table-column label="国外单号" prop="trackingNoAbroad" min-width="170" show-overflow-tooltip>
        <template slot-scope="scope">
          <span v-if="scope.row.trackingNoAbroad">{{ scope.row.trackingNoAbroad }}</span>
          <el-tag v-else type="info" size="mini">未填</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="重量(kg)" prop="weight" width="90" align="center">
        <template slot-scope="scope">
          <span v-if="scope.row.weight != null">{{ scope.row.weight }}</span>
          <el-tag v-else type="info" size="mini">未填</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="尺寸(cm) 长×宽×高" width="160" align="center">
        <template slot-scope="scope">
          <span v-if="sizeText(scope.row)">{{ sizeText(scope.row) }}</span>
          <el-tag v-else type="info" size="mini">未填</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" prop="status" width="90" align="center">
        <template slot-scope="scope"><dict-tag :options="dict.type.busi_box_status" :value="scope.row.status" /></template>
      </el-table-column>
      <el-table-column label="备注" prop="remark" min-width="150" show-overflow-tooltip />
      <el-table-column label="装箱时间" prop="packDate" width="160">
        <template slot-scope="scope"><span>{{ parseTime(scope.row.packDate) }}</span></template>
      </el-table-column>
      <el-table-column label="出库时间" prop="outDate" width="160">
        <template slot-scope="scope"><span>{{ parseTime(scope.row.outDate) }}</span></template>
      </el-table-column>
      <el-table-column label="操作" width="370" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-view" @click="handleDetail(scope.row)" v-hasPermi="['warehouse:box:query']">详情</el-button>
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['warehouse:box:edit']">编辑</el-button>
          <el-button size="mini" type="text" icon="el-icon-box" @click="handleSize(scope.row)" v-hasPermi="['warehouse:box:edit']">尺寸重量</el-button>
          <el-button size="mini" type="text" icon="el-icon-printer" @click="handlePrint(scope.row)" v-hasPermi="['warehouse:box:query']">打印箱唛</el-button>
          <el-button v-if="scope.row.status === '0'" size="mini" type="text" icon="el-icon-s-promotion" @click="handleOutbound(scope.row)" v-hasPermi="['warehouse:box:outbound']">出库</el-button>
          <el-button v-if="scope.row.status === '1'" size="mini" type="text" icon="el-icon-refresh-left" @click="handleRevert(scope.row)" v-hasPermi="['warehouse:box:revert']">撤销出库</el-button>
          <el-button v-if="scope.row.status === '0'" size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['warehouse:box:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <!-- 编辑：箱号 / 国外单号 / 重量尺寸 / 备注 / 分类 -->
    <el-dialog :title="title" :visible.sync="open" width="560px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="箱号" prop="boxNo">
          <el-input v-model="form.boxNo" maxlength="32" :disabled="form.status === '1'" placeholder="自动生成，可修改" @input="val => (form.boxNo = val.replace(/\s+/g, ''))" />
          <div class="form-tip">{{ form.status === '1' ? '已出库的箱不能修改箱号' : '仅限字母、数字和 - _ .，长度 2~32；箱唛条码按箱号生成' }}</div>
        </el-form-item>
        <el-form-item label="包裹数"><span>{{ form.packageCount }} 个包裹</span></el-form-item>
        <el-form-item label="路由/线路">
          <el-select v-model="form.category" filterable allow-create clearable default-first-option placeholder="选择或输入路由（客户可见）" style="width: 100%;">
            <el-option v-for="dict in dict.type.busi_box_category" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="国外单号">
          <el-input v-model="form.trackingNoAbroad" maxlength="64" placeholder="出库时手动填写最终的国外快递单号（客户可见）" clearable />
        </el-form-item>
        <el-form-item label="重量(kg)">
          <el-input-number v-model="form.weight" :min="0" :max="99999" :precision="3" :step="0.1" controls-position="right" style="width: 180px;" />
        </el-form-item>
        <el-form-item label="尺寸(cm)">
          <el-row :gutter="8" style="width: 100%;">
            <el-col :span="6"><el-input-number v-model="form.length" :min="0" :max="999" :precision="1" controls-position="right" placeholder="长" style="width: 100%;" /></el-col>
            <el-col :span="1" class="size-x">×</el-col>
            <el-col :span="6"><el-input-number v-model="form.width" :min="0" :max="999" :precision="1" controls-position="right" placeholder="宽" style="width: 100%;" /></el-col>
            <el-col :span="1" class="size-x">×</el-col>
            <el-col :span="6"><el-input-number v-model="form.height" :min="0" :max="999" :precision="1" controls-position="right" placeholder="高" style="width: 100%;" /></el-col>
          </el-row>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="4" maxlength="1000" show-word-limit placeholder="客户可以看到这段备注，如：地址改到 xxx" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="saving" @click="submitForm">保 存</el-button>
        <el-button @click="open = false">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 尺寸重量：快捷填写 -->
    <el-dialog :title="'尺寸重量 - 箱 ' + (sizeForm.boxNo || '')" :visible.sync="sizeOpen" width="480px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="重量(kg)">
          <el-input-number v-model="sizeForm.weight" :min="0" :max="99999" :precision="3" :step="0.1" controls-position="right" style="width: 200px;" />
        </el-form-item>
        <el-form-item label="长(cm)">
          <el-input-number v-model="sizeForm.length" :min="0" :max="999" :precision="1" controls-position="right" style="width: 200px;" />
        </el-form-item>
        <el-form-item label="宽(cm)">
          <el-input-number v-model="sizeForm.width" :min="0" :max="999" :precision="1" controls-position="right" style="width: 200px;" />
        </el-form-item>
        <el-form-item label="高(cm)">
          <el-input-number v-model="sizeForm.height" :min="0" :max="999" :precision="1" controls-position="right" style="width: 200px;" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="sizeSaving" @click="submitSize">保 存</el-button>
        <el-button @click="sizeOpen = false">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 详情：箱内包裹 -->
    <el-dialog :title="'箱 ' + (detail.boxNo || '')" :visible.sync="detailOpen" width="900px" append-to-body top="5vh">
      <el-descriptions :column="3" size="small" border class="detail-desc">
        <el-descriptions-item label="路由/线路">{{ detail.category || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态"><dict-tag :options="dict.type.busi_box_status" :value="detail.status" /></el-descriptions-item>
        <el-descriptions-item label="包裹数">{{ (detail.packages || []).length }}</el-descriptions-item>
        <el-descriptions-item label="重量">{{ detail.weight != null ? detail.weight + ' kg' : '未填' }}</el-descriptions-item>
        <el-descriptions-item label="尺寸(长×宽×高)" :span="2">{{ sizeText(detail) ? sizeText(detail) + ' cm' : '未填' }}</el-descriptions-item>
        <el-descriptions-item label="国外单号" :span="3">{{ detail.trackingNoAbroad || '未填' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="3">{{ detail.remark || '-' }}</el-descriptions-item>
      </el-descriptions>

      <div class="detail-section-title">箱内包裹</div>
      <el-table :data="detail.packages || []" size="mini" max-height="320">
        <el-table-column label="快递单号" prop="trackingNo" min-width="180" />
        <el-table-column label="客户" prop="custName" width="120" />
        <el-table-column label="照片" width="100">
          <template slot-scope="scope"><image-preview v-if="scope.row.photos" :src="scope.row.photos" width="36" height="36" /></template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template slot-scope="scope"><dict-tag :options="dict.type.busi_package_status" :value="scope.row.status" /></template>
        </el-table-column>
        <el-table-column label="操作" width="100" v-if="detail.status === '0'">
          <template slot-scope="scope">
            <el-button size="mini" type="text" icon="el-icon-remove-outline" @click="handleRemoveFromBox(scope.row)" v-hasPermi="['warehouse:package:unpack','warehouse:box:edit']">移出</el-button>
          </template>
        </el-table-column>
      </el-table>

      <template v-if="detail.status === '0' && checkPermi(['warehouse:package:pack','warehouse:box:edit'])">
        <div class="detail-section-title">添加包裹到本箱</div>
        <div class="add-packages">
          <el-select
            v-model="addIds"
            multiple
            filterable
            :loading="unboxedLoading"
            :remote-method="searchUnboxed"
            placeholder="输入快递单号搜索未装箱的包裹，可多选"
            style="flex: 1;"
          >
            <el-option v-for="p in unboxedOptions" :key="p.id" :label="`${p.trackingNo}｜${p.custName}`" :value="p.id" />
          </el-select>
          <el-button type="primary" size="small" :disabled="!addIds.length" @click="handleAddToBox">添加</el-button>
        </div>
      </template>

      <div slot="footer" class="dialog-footer">
        <el-button v-if="detail.status === '0'" type="primary" @click="handleOutbound(detail)" v-hasPermi="['warehouse:box:outbound']">出库</el-button>
        <el-button @click="handlePrint(detail)" v-hasPermi="['warehouse:box:query']">打印箱唛</el-button>
        <el-button v-if="detail.status === '0'" @click="openEditFromDetail" v-hasPermi="['warehouse:box:edit']">编辑箱号/备注/重量尺寸</el-button>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </div>
    </el-dialog>

    <box-label-print :visible.sync="printOpen" :boxes="printBoxes" />
  </div>
</template>

<script>
import { listBox, getBox, updateBox, outboundBox, revertBox, delBox } from "@/api/warehouse/box";
import { listPackage, addToBox, removeFromBox } from "@/api/warehouse/package";
import { checkPermi } from "@/utils/permission";
import BoxLabelPrint from "@/components/BoxLabelPrint";

export default {
  name: "Box",
  components: { BoxLabelPrint },
  dicts: ["busi_box_status", "busi_box_category", "busi_package_status"],
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      boxList: [],
      ids: [],
      multiple: true,
      dateRange: [],
      queryParams: {
        pageNum: 1,
        pageSize: 20,
        boxNo: null,
        category: null,
        status: null,
        trackingNoAbroad: null
      },
      open: false,
      saving: false,
      title: "",
      form: {},
      rules: {
        boxNo: [
          { required: true, message: "箱号不能为空", trigger: "blur" },
          { pattern: /^[A-Za-z0-9._-]{2,32}$/, message: "箱号仅限字母、数字和 - _ .，长度 2~32，不能包含空格或中文", trigger: "blur" }
        ]
      },
      detailOpen: false,
      detail: {},
      unboxedLoading: false,
      unboxedOptions: [],
      addIds: [],
      reopenDetailAfterSave: false,
      sizeOpen: false,
      sizeSaving: false,
      sizeForm: {},
      printOpen: false,
      printBoxes: []
    };
  },
  created() {
    const { boxId } = this.$route.query;
    if (boxId) {
      getBox(boxId).then(res => {
        this.openDetail(res.data);
      });
    }
    this.getList();
  },
  methods: {
    checkPermi,
    /** 尺寸文本：长×宽×高，没填返回空串 */
    sizeText(row) {
      if (!row || row.length == null || row.width == null || row.height == null) {
        return "";
      }
      return `${row.length}×${row.width}×${row.height}`;
    },
    handleSize(row) {
      this.sizeForm = { id: row.id, boxNo: row.boxNo, weight: row.weight, length: row.length, width: row.width, height: row.height };
      this.sizeOpen = true;
    },
    submitSize() {
      this.sizeSaving = true;
      // el-input-number 把空值当成 0，没填的要存 null，列表和箱唛上才显示“未填/空白”
      const { id } = this.sizeForm;
      const data = { id };
      ["weight", "length", "width", "height"].forEach(k => (data[k] = this.sizeForm[k] || null));
      updateBox(data).then(() => {
        this.sizeSaving = false;
        this.$modal.msgSuccess("保存成功");
        this.sizeOpen = false;
        if (this.detailOpen && this.detail.id === id) {
          this.refreshDetail(id);
        }
        this.getList();
      }).catch(() => {
        this.sizeSaving = false;
      });
    },
    getList() {
      this.loading = true;
      listBox(this.addDateRange(this.queryParams, this.dateRange)).then(res => {
        this.boxList = res.rows || [];
        this.total = res.total || 0;
        this.loading = false;
      }).catch(() => {
        this.loading = false;
      });
    },
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    resetQuery() {
      this.dateRange = [];
      this.resetForm("queryForm");
      this.handleQuery();
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id);
      this.multiple = !selection.length;
    },
    handleUpdate(row) {
      this.reopenDetailAfterSave = false;
      this.form = {
        id: row.id, boxNo: row.boxNo, packageCount: row.packageCount, status: row.status, category: row.category, trackingNoAbroad: row.trackingNoAbroad, remark: row.remark,
        weight: row.weight, length: row.length, width: row.width, height: row.height
      };
      this.title = "编辑箱";
      this.open = true;
      this.$nextTick(() => this.$refs.form && this.$refs.form.clearValidate());
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          return;
        }
        this.saving = true;
        // el-input-number 把空值当成 0，没填的重量尺寸存 null
        const data = { ...this.form };
        ["weight", "length", "width", "height"].forEach(k => (data[k] = this.form[k] || null));
        updateBox(data).then(() => {
          this.saving = false;
          this.$modal.msgSuccess("保存成功");
          this.open = false;
          if (this.detailOpen && this.detail.id === this.form.id) {
            this.refreshDetail(this.form.id);
          } else if (this.reopenDetailAfterSave) {
            // 从详情点“填写国外单号/备注”进来的，保存后回到详情，方便接着出库
            this.reopenDetailAfterSave = false;
            getBox(this.form.id).then(res => {
              this.detail = res.data || {};
              this.detailOpen = true;
            });
          }
          this.getList();
        }).catch(() => {
          this.saving = false;
        });
      });
    },
    /** 打印箱唛：单箱(列表操作/详情弹窗) */
    handlePrint(row) {
      if (row.packages) {
        // 详情弹窗里传进来的已含箱内包裹
        this.printBoxes = [row];
        this.printOpen = true;
        return;
      }
      getBox(row.id).then(res => {
        this.printBoxes = [res.data];
        this.printOpen = true;
      });
    },
    /** 打印箱唛：勾选的多箱，每箱一张 */
    handlePrintBatch() {
      const rows = this.boxList.filter(b => this.ids.includes(b.id));
      if (!rows.length) {
        return;
      }
      Promise.all(rows.map(r => getBox(r.id))).then(list => {
        this.printBoxes = list.map(r => r.data).filter(Boolean);
        this.printOpen = true;
      });
    },
    handleDetail(row) {
      getBox(row.id).then(res => {
        this.openDetail(res.data);
      });
    },
    openDetail(box) {
      this.detail = box || {};
      this.addIds = [];
      this.unboxedOptions = [];
      this.detailOpen = true;
      this.searchUnboxed("");
    },
    refreshDetail(id) {
      getBox(id).then(res => {
        this.detail = res.data || {};
      });
    },
    openEditFromDetail() {
      this.detailOpen = false;
      this.handleUpdate(this.detail);
      this.reopenDetailAfterSave = true;
    },
    searchUnboxed(keyword) {
      this.unboxedLoading = true;
      listPackage({ pageNum: 1, pageSize: 50, status: "1", trackingNo: keyword || null }).then(res => {
        const inBox = new Set((this.detail.packages || []).map(p => p.id));
        this.unboxedOptions = (res.rows || []).filter(p => !inBox.has(p.id));
        this.unboxedLoading = false;
      }).catch(() => {
        this.unboxedLoading = false;
      });
    },
    handleAddToBox() {
      addToBox({ ids: this.addIds, boxId: this.detail.id }).then(() => {
        this.$modal.msgSuccess(`已添加 ${this.addIds.length} 个包裹`);
        this.refreshDetail(this.detail.id);
        this.addIds = [];
        this.getList();
      });
    },
    handleRemoveFromBox(row) {
      removeFromBox([row.id]).then(() => {
        this.$modal.msgSuccess("已移出");
        this.refreshDetail(this.detail.id);
        this.getList();
      });
    },
    confirmOutbound(boxes, then) {
      const missing = boxes.filter(b => !b.trackingNoAbroad);
      const base = `确认将 ${boxes.length} 个箱出库？箱内包裹会同步标记为“已出库”，客户即可看到国外单号和备注。`;
      const tip = missing.length ? `${base}<br/><b style="color:#e6a23c">注意：${missing.map(b => b.boxNo).join("、")} 还没有填写国外单号。</b>` : base;
      this.$confirm(tip, "出库确认", { dangerouslyUseHTMLString: true, type: missing.length ? "warning" : "info", confirmButtonText: "确定出库" }).then(() => {
        return outboundBox(boxes.map(b => b.id));
      }).then(() => {
        this.$modal.msgSuccess("出库成功");
        if (this.detailOpen) {
          this.refreshDetail(this.detail.id);
        }
        this.getList();
      }).catch(() => {});
    },
    handleOutbound(row) {
      let boxes;
      if (row && row.id) {
        boxes = [row];
      } else {
        const selected = this.boxList.filter(b => this.ids.includes(b.id));
        const shipped = selected.length - selected.filter(b => b.status === "0").length;
        if (shipped > 0) {
          this.$message.warning(`已忽略 ${shipped} 个已出库的箱`);
        }
        boxes = selected.filter(b => b.status === "0");
      }
      if (!boxes.length) {
        return;
      }
      this.confirmOutbound(boxes);
    },
    handleRevert(row) {
      this.$modal.confirm(`确认撤销箱 ${row.boxNo} 的出库？箱内包裹会恢复为“已装箱”。`).then(() => {
        return revertBox([row.id]);
      }).then(() => {
        this.$modal.msgSuccess("已撤销出库");
        this.getList();
      }).catch(() => {});
    },
    handleDelete(row) {
      this.$modal.confirm(`确认删除箱 ${row.boxNo}？箱内包裹会回到“已入库”，可以重新装箱。`).then(() => {
        return delBox(row.id);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    handleExport() {
      this.download("warehouse/box/export", this.addDateRange({ ...this.queryParams }, this.dateRange), `box_${new Date().getTime()}.xlsx`);
    }
  }
};
</script>

<style scoped lang="scss">
.box-no {
  font-family: Consolas, Menlo, monospace;
  font-weight: 600;
}
.sub {
  color: #909399;
  font-size: 12px;
}
.form-tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  margin-top: 4px;
}
.detail-desc {
  margin-bottom: 12px;
}
.detail-section-title {
  font-size: 14px;
  font-weight: 600;
  margin: 10px 0 8px;
}
.add-packages {
  display: flex;
  gap: 8px;
}
.size-x {
  text-align: center;
  line-height: 36px;
  color: #909399;
}
</style>
