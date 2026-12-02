<template>
  <div class="app-container my-package-page">
    <div class="my-summary">
      <el-tag type="primary" size="medium">已入库 {{ summary.in }}</el-tag>
      <el-tag type="warning" size="medium">已装箱 {{ summary.boxed }}</el-tag>
      <el-tag type="success" size="medium">已出库 {{ summary.out }}</el-tag>
      <span class="my-summary-tip">包裹到仓后这里会显示“已入库”和照片；装箱后能看到箱号、重量尺寸，出库后能看到国外单号和备注。</span>
      <el-switch v-model="autoRefresh" active-text="自动刷新" style="margin-left: auto;" @change="onAutoRefreshChange" />
    </div>

    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" label-width="68px" @submit.native.prevent>
      <el-form-item label="快递单号" prop="trackingNo">
        <el-input v-model="queryParams.trackingNo" placeholder="输入或扫码，回车查找" clearable style="width: 190px;" @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="箱号" prop="boxNo">
        <el-input v-model="queryParams.boxNo" placeholder="请输入箱号" clearable style="width: 170px;" @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 120px;">
          <el-option v-for="dict in dict.type.busi_package_status" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="入库日期">
        <el-date-picker
          v-model="dateRange"
          size="small"
          style="width: 240px"
          value-format="yyyy-MM-dd"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          :picker-options="pickerOptions"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="packageList">
      <el-table-column label="快递单号" prop="trackingNo" min-width="190" show-overflow-tooltip>
        <template slot-scope="scope"><span class="tracking">{{ scope.row.trackingNo }}</span></template>
      </el-table-column>
      <el-table-column label="入库时间" prop="inDate" width="160">
        <template slot-scope="scope"><span>{{ parseTime(scope.row.inDate) }}</span></template>
      </el-table-column>
      <el-table-column label="照片" width="120">
        <template slot-scope="scope">
          <image-preview v-if="scope.row.photos" :src="scope.row.photos" width="44" height="44" />
          <span v-else class="muted">暂无</span>
        </template>
      </el-table-column>
      <el-table-column label="快递公司" prop="expressCompany" width="100" />
      <el-table-column label="状态" prop="status" width="90" align="center">
        <template slot-scope="scope"><dict-tag :options="dict.type.busi_package_status" :value="scope.row.status" /></template>
      </el-table-column>
      <el-table-column label="所在箱" prop="boxNo" min-width="165">
        <template slot-scope="scope">
          <span v-if="scope.row.boxNo" class="box-no">{{ scope.row.boxNo }}</span>
          <span v-else class="muted">{{ scope.row.status === '1' ? '未装箱' : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="路由" prop="boxCategory" min-width="100" show-overflow-tooltip>
        <template slot-scope="scope"><span>{{ scope.row.boxCategory || '-' }}</span></template>
      </el-table-column>
      <el-table-column label="重量/尺寸" width="180">
        <template slot-scope="scope">
          <span v-if="scope.row.boxNo && boxSizeText(scope.row)">{{ boxSizeText(scope.row) }}</span>
          <span v-else class="muted">{{ scope.row.status === '2' || scope.row.status === '3' ? '待仓库填写' : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="国外单号" prop="trackingNoAbroad" min-width="170" show-overflow-tooltip>
        <template slot-scope="scope">
          <a v-if="scope.row.trackingNoAbroad" :href="'https://t.17track.net/zh-cn#nums=' + scope.row.trackingNoAbroad" target="_blank" rel="noopener" style="color: #409eff;">{{ scope.row.trackingNoAbroad }}</a>
          <span v-else class="muted">{{ scope.row.status === '3' ? '待仓库填写' : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="备注" prop="boxRemark" min-width="150" show-overflow-tooltip>
        <template slot-scope="scope"><span>{{ scope.row.boxRemark || '-' }}</span></template>
      </el-table-column>
      <el-table-column label="操作" width="80" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-view" @click="handleDetail(scope.row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog title="包裹详情" :visible.sync="open" width="720px" append-to-body>
      <el-descriptions :column="2" size="small" border>
        <el-descriptions-item label="快递单号"><span class="tracking">{{ detail.trackingNo }}</span></el-descriptions-item>
        <el-descriptions-item label="快递公司">{{ detail.expressCompany || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态"><dict-tag :options="dict.type.busi_package_status" :value="detail.status" /></el-descriptions-item>
        <el-descriptions-item label="入库时间">{{ parseTime(detail.inDate) }}</el-descriptions-item>
        <el-descriptions-item label="出库时间">{{ detail.outDate ? parseTime(detail.outDate) : '-' }}</el-descriptions-item>
        <el-descriptions-item label="所在箱"><span v-if="detail.boxNo" class="box-no">{{ detail.boxNo }}</span><span v-else>-</span></el-descriptions-item>
        <el-descriptions-item label="路由">{{ detail.boxCategory || '-' }}</el-descriptions-item>
        <el-descriptions-item label="重量/尺寸">{{ detail.boxNo ? (boxSizeText(detail) || '待仓库填写') : '-' }}</el-descriptions-item>
        <el-descriptions-item label="国外单号" :span="2">
          <a v-if="detail.trackingNoAbroad" :href="'https://t.17track.net/zh-cn#nums=' + detail.trackingNoAbroad" target="_blank" rel="noopener">{{ detail.trackingNoAbroad }}</a>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ detail.boxRemark || '-' }}</el-descriptions-item>
      </el-descriptions>
      <div class="detail-photos-title">包裹照片</div>
      <div class="detail-photos">
        <el-image
          v-for="(photo, index) in photoList"
          :key="index"
          :src="resolveResourceUrl(photo)"
          :preview-src-list="photoList.map(resolveResourceUrl)"
          fit="cover"
          style="width: 200px; height: 200px; border-radius: 6px;"
        />
        <span v-if="!photoList.length" class="muted">仓库暂未上传照片</span>
      </div>
      <div slot="footer" class="dialog-footer"><el-button @click="open = false">关 闭</el-button></div>
    </el-dialog>
  </div>
</template>

<script>
import { listMyPackage, getMyPackage } from "@/api/warehouse/package";

// 自动刷新间隔（毫秒）
const AUTO_REFRESH_MS = 60 * 1000;

export default {
  name: "Mypackage",
  dicts: ["busi_package_status"],
  data() {
    return {
      loading: true,
      total: 0,
      packageList: [],
      summary: { in: 0, boxed: 0, out: 0 },
      open: false,
      detail: {},
      dateRange: [],
      autoRefresh: true,
      refreshTimer: null,
      // 常用日期快捷选择：今天 / 昨天 / 最近7天 / 本月 / 上月
      pickerOptions: {
        shortcuts: [
          { text: "今天", onClick(picker) { const d = new Date(); picker.$emit("pick", [d, d]); } },
          { text: "昨天", onClick(picker) { const d = new Date(); d.setTime(d.getTime() - 3600 * 1000 * 24); picker.$emit("pick", [d, d]); } },
          { text: "最近7天", onClick(picker) { const e = new Date(); const s = new Date(); s.setTime(s.getTime() - 3600 * 1000 * 24 * 6); picker.$emit("pick", [s, e]); } },
          { text: "本月", onClick(picker) { const e = new Date(); const s = new Date(e.getFullYear(), e.getMonth(), 1); picker.$emit("pick", [s, e]); } },
          { text: "上月", onClick(picker) { const now = new Date(); const s = new Date(now.getFullYear(), now.getMonth() - 1, 1); const e = new Date(now.getFullYear(), now.getMonth(), 0); picker.$emit("pick", [s, e]); } }
        ]
      },
      queryParams: {
        pageNum: 1,
        pageSize: 20,
        trackingNo: null,
        boxNo: null,
        status: null
      }
    };
  },
  computed: {
    photoList() {
      return (this.detail.photos || "").split(",").map(s => s.trim()).filter(s => s);
    }
  },
  created() {
    this.getList();
    this.loadSummary();
    this.startAutoRefresh();
  },
  beforeDestroy() {
    this.stopAutoRefresh();
  },
  methods: {
    /** 箱的重量/尺寸文本，如 "12.5 kg  60×40×40" */
    boxSizeText(row) {
      const parts = [];
      if (row.boxWeight != null) {
        parts.push(`${row.boxWeight} kg`);
      }
      if (row.boxLength != null && row.boxWidth != null && row.boxHeight != null) {
        parts.push(`${row.boxLength}×${row.boxWidth}×${row.boxHeight}`);
      }
      return parts.join("  ");
    },
    getList() {
      this.loading = true;
      listMyPackage(this.addDateRange(this.queryParams, this.dateRange)).then(res => {
        this.packageList = res.rows || [];
        this.total = res.total || 0;
        this.loading = false;
      }).catch(() => {
        this.loading = false;
      });
    },
    loadSummary() {
      [["1", "in"], ["2", "boxed"], ["3", "out"]].forEach(([status, key]) => {
        listMyPackage({ pageNum: 1, pageSize: 1, status }).then(res => {
          this.summary[key] = res.total || 0;
        });
      });
    },
    startAutoRefresh() {
      this.stopAutoRefresh();
      if (!this.autoRefresh) {
        return;
      }
      this.refreshTimer = setInterval(() => {
        // 页面在后台、正在加载或开着弹窗时不刷新，避免打断
        if (document.hidden || this.open || this.loading) {
          return;
        }
        this.getList();
        this.loadSummary();
      }, AUTO_REFRESH_MS);
    },
    stopAutoRefresh() {
      if (this.refreshTimer) {
        clearInterval(this.refreshTimer);
        this.refreshTimer = null;
      }
    },
    onAutoRefreshChange(val) {
      if (val) {
        this.startAutoRefresh();
      } else {
        this.stopAutoRefresh();
      }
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
    handleDetail(row) {
      getMyPackage(row.id).then(res => {
        this.detail = res.data || {};
        this.open = true;
      });
    }
  }
};
</script>

<style scoped lang="scss">
.my-summary {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  .my-summary-tip {
    font-size: 12px;
    color: #909399;
    margin-left: 8px;
  }
}
.tracking,
.box-no {
  font-family: Consolas, Menlo, monospace;
  font-weight: 600;
}
.muted {
  color: #909399;
}
.detail-photos-title {
  font-size: 14px;
  font-weight: 600;
  margin: 14px 0 8px;
}
.detail-photos {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
/* 表格里的缩略图 */
.app-container ::v-deep .el-table .el-image {
  width: 44px;
  height: 44px;
  border-radius: 4px;
}
</style>
