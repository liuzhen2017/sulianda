<template>
  <div class="app-container scan-page">
    <el-row :gutter="12" class="scan-top">
      <el-col :xs="24" :sm="12" :md="8" :lg="7">
        <div class="step-label">① 选择客户（扫过的件都归到这个客户名下）</div>
        <el-select
          v-model="custId"
          filterable
          size="large"
          style="width: 100%;"
          :loading="custLoading"
          placeholder="输入客户名/账号搜索"
          @change="onCustChange"
          @visible-change="onSelectVisibleChange"
        >
          <el-option v-for="c in customers" :key="c.userId" :label="custLabel(c)" :value="c.userId" />
        </el-select>
      </el-col>
      <el-col :xs="24" :sm="12" :md="5" :lg="5">
        <div class="step-label">② 选择快递公司（可手动输入；扫过的件都按它记录）</div>
        <el-select
          v-model="expressCompany"
          size="large"
          filterable
          allow-create
          clearable
          default-first-option
          style="width: 100%;"
          placeholder="不选则自动识别"
          @change="onExpressChange"
          @visible-change="onSelectVisibleChange"
        >
          <el-option v-for="name in expressCompanies" :key="name" :label="name" :value="name" />
        </el-select>
      </el-col>
      <el-col :xs="24" :sm="24" :md="11" :lg="12">
        <div class="step-label">③ 扫描快递单号（光标保持在输入框，扫完自动进入下一条）</div>
        <div class="scan-input-wrap" :class="'flash-' + flash">
          <scanner-input
            ref="scanner"
            :disabled="!custId"
            :placeholder="custId ? '扫描快递单号，或手动输入后回车' : '请先选择客户'"
            @scan="onScan"
          />
        </div>
      </el-col>
    </el-row>

    <div class="scan-stats">
      <span>今日已入库 <b>{{ todayCount }}</b> 件</span>
      <el-divider direction="vertical" />
      <span v-if="custId">当前客户今日 <b>{{ custTodayCount }}</b> 件</span>
      <span class="scan-stats-tip">提示：快递公司自动识别只对带字母前缀的单号（顺丰/京东/圆通/极兔/EMS/邮政）较准，其他建议先在上方选好；电脑上把输入法切到英文状态，扫码枪扫完会自动回车。</span>
    </div>

    <!-- 最新扫描的一条：直接拍照 -->
    <el-card v-if="current" shadow="never" class="current-card" :class="'flash-' + flash">
      <div slot="header" class="current-header">
        <div class="current-title">
          <span class="tracking">{{ current.trackingNo }}</span>
          <dict-tag :options="dict.type.busi_package_status" :value="current.status" />
          <el-tag v-if="wasDuplicate" type="warning" size="small">重复扫码，未再次入库</el-tag>
          <el-tag v-else type="success" size="small">本次新入库</el-tag>
        </div>
        <div class="current-meta">
          <span>客户：<b>{{ current.custName }}</b>（{{ current.custUserName }}）</span>
          <span class="meta-express">
            快递公司：
            <el-select
              v-model="current.expressCompany"
              size="mini"
              filterable
              allow-create
              clearable
              default-first-option
              placeholder="点此选择或输入"
              style="width: 150px;"
              @change="onCardExpressChange"
              @visible-change="onSelectVisibleChange"
            >
              <el-option v-for="name in expressCompanies" :key="name" :label="name" :value="name" />
            </el-select>
          </span>
          <span>入库时间：{{ parseTime(current.inDate) }}</span>
          <el-button v-if="wasDuplicate === false && current.status === '1'" size="mini" type="text" icon="el-icon-delete" @click="handleDelete(current)">扫错了，撤销入库</el-button>
        </div>
      </div>
      <camera-capture
        v-model="current.photos"
        :limit="2"
        :labels="['面单照片', '包裹照片']"
        @change="onPhotosChange"
      />
    </el-card>
    <el-card v-else shadow="never" class="current-card empty-card">
      <i class="el-icon-camera"></i>
      <span>{{ custId ? '扫描第一个快递单号后，这里会出现拍照区' : '先在上方选择客户，再开始扫码' }}</span>
    </el-card>

    <!-- 今日入库记录 -->
    <el-table v-loading="loading" :data="recent" size="small" class="recent-table">
      <el-table-column label="快递单号" prop="trackingNo" min-width="180" />
      <!-- 今天入库的件也能直接在这里改快递公司 -->
      <el-table-column label="快递公司" prop="expressCompany" width="150">
        <template slot-scope="scope">
          <el-select
            v-model="scope.row.expressCompany"
            size="mini"
            filterable
            allow-create
            clearable
            default-first-option
            placeholder="未识别，点此选择"
            style="width: 100%;"
            @change="onRowExpressChange(scope.row, $event)"
            @visible-change="onSelectVisibleChange"
          >
            <el-option v-for="name in expressCompanies" :key="name" :label="name" :value="name" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column label="客户" prop="custName" width="140" />
      <el-table-column label="照片" width="170">
        <template slot-scope="scope">
          <image-preview v-if="scope.row.photos" :src="scope.row.photos" width="44" height="44" />
          <el-tag v-else type="danger" size="mini">缺照片</el-tag>
          <el-tag v-if="scope.row.photos && photoCount(scope.row.photos) < 2" type="warning" size="mini">仅1张</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" prop="status" width="90">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.busi_package_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="入库时间" prop="inDate" width="160">
        <template slot-scope="scope"><span>{{ parseTime(scope.row.inDate) }}</span></template>
      </el-table-column>
      <el-table-column label="操作人" prop="inBy" width="110" />
      <el-table-column label="操作" width="150" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-camera" @click="handlePhoto(scope.row)">拍照</el-button>
          <el-button v-if="scope.row.status === '1'" size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)">撤销</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="total > queryParams.pageSize" class="recent-more">今日共 {{ total }} 条，这里只显示最近 {{ queryParams.pageSize }} 条，完整列表请到「包裹管理」查看</div>
  </div>
</template>

<script>
import { listPackage, scanPackage, updatePackage, updatePackagePhotos, delPackage, customerOptions } from "@/api/warehouse/package";
import ScannerInput from "@/components/ScannerInput";
import CameraCapture from "@/components/CameraCapture";
import { DOMESTIC_EXPRESS_COMPANIES } from "@/utils/express";

const CUST_KEY = "sulianda.scan.custId";
const EXPRESS_KEY = "sulianda.scan.expressCompany";

export default {
  name: "Scan",
  components: { ScannerInput, CameraCapture },
  dicts: ["busi_package_status"],
  data() {
    return {
      loading: false,
      custLoading: false,
      customers: [],
      custId: null,
      expressCompanies: DOMESTIC_EXPRESS_COMPANIES,
      expressCompany: null,
      flash: "",
      flashTimer: null,
      current: null,
      wasDuplicate: false,
      recent: [],
      total: 0,
      todayCount: 0,
      custTodayCount: 0,
      onlyToday: true,
      audioCtx: null,
      queryParams: {
        pageNum: 1,
        pageSize: 50
      }
    };
  },
  created() {
    this.loadCustomers();
    const saved = sessionStorage.getItem(CUST_KEY);
    if (saved) {
      this.custId = Number(saved);
    }
    const savedExpress = sessionStorage.getItem(EXPRESS_KEY);
    if (savedExpress) {
      this.expressCompany = savedExpress;
    }
    this.getList();
  },
  methods: {
    custLabel(c) {
      const phone = c.phonenumber ? ` ${c.phonenumber}` : "";
      return `${c.nickName || c.userName}（${c.userName}）${phone}`;
    },
    loadCustomers() {
      this.custLoading = true;
      customerOptions().then(res => {
        this.customers = res.data || [];
        // 保存的客户已被停用/删除时清掉
        if (this.custId && !this.customers.some(c => c.userId === this.custId)) {
          this.custId = null;
          sessionStorage.removeItem(CUST_KEY);
        }
      }).finally(() => {
        this.custLoading = false;
      });
    },
    onCustChange(val) {
      if (val) {
        sessionStorage.setItem(CUST_KEY, String(val));
      } else {
        sessionStorage.removeItem(CUST_KEY);
      }
      this.loadStats();
      this.refocusScanner();
    },
    /** 当前快递公司：选一次一直沿用，之后扫的件都按它记录 */
    onExpressChange(val) {
      const name = (val || "").trim();
      this.expressCompany = name || null;
      if (name) {
        sessionStorage.setItem(EXPRESS_KEY, name);
      } else {
        sessionStorage.removeItem(EXPRESS_KEY);
      }
      this.refocusScanner();
    },
    /** 卡片上直接改这一件的快递公司 */
    onCardExpressChange(val) {
      if (!this.current) {
        return;
      }
      updatePackage({ id: this.current.id, expressCompany: (val || "").trim() }).then(() => {
        this.syncRow(this.current);
      });
      this.refocusScanner();
    },
    /** 今日列表里直接改某一件的快递公司 */
    onRowExpressChange(row, val) {
      const name = (val || "").trim();
      row.expressCompany = name;
      updatePackage({ id: row.id, expressCompany: name }).then(() => {
        this.$message({ type: "success", message: `已保存：${row.trackingNo} → ${name || "（清空）"}`, duration: 1500 });
        if (this.current && this.current.id === row.id) {
          this.current.expressCompany = name;
        }
      });
    },
    /** 下拉框收起后把焦点还给扫码框，避免下一枪扫进了下拉框 */
    onSelectVisibleChange(visible) {
      if (!visible) {
        this.refocusScanner();
      }
    },
    refocusScanner() {
      this.$nextTick(() => this.$refs.scanner && this.$refs.scanner.focus());
    },
    todayRange() {
      const d = this.parseTime(new Date(), "{y}-{m}-{d}");
      return { beginTime: d, endTime: d };
    },
    getList() {
      this.loading = true;
      listPackage({ ...this.queryParams, params: this.todayRange() }).then(res => {
        this.recent = res.rows || [];
        this.total = res.total || 0;
        this.todayCount = res.total || 0;
        this.loading = false;
      }).catch(() => {
        this.loading = false;
      });
      this.loadStats();
    },
    loadStats() {
      if (!this.custId) {
        this.custTodayCount = 0;
        return;
      }
      listPackage({ pageNum: 1, pageSize: 1, custId: this.custId, params: this.todayRange() }).then(res => {
        this.custTodayCount = res.total || 0;
      });
    },
    photoCount(photos) {
      return (photos || "").split(",").filter(s => s).length;
    },
    onScan(code) {
      if (!this.custId) {
        this.beep("error");
        this.flash = "error";
        this.$message.warning("请先选择客户");
        return;
      }
      scanPackage({ trackingNo: code, custId: this.custId, expressCompany: this.expressCompany || undefined }).then(res => {
        const result = res.data || {};
        const pkg = result.pkg;
        this.current = pkg;
        this.wasDuplicate = !!result.duplicate;
        if (result.duplicate) {
          this.beep("dup");
          this.setFlash("dup");
          this.$message({
            type: "warning",
            message: `单号 ${code} 已于 ${this.parseTime(pkg.inDate)} 入库（客户：${pkg.custName}），未重复入库`,
            duration: 4000
          });
        } else {
          this.beep("ok");
          this.setFlash("ok");
          this.todayCount++;
          this.custTodayCount++;
          this.recent.unshift(pkg);
          if (this.recent.length > this.queryParams.pageSize) {
            this.recent.pop();
          }
        }
        this.scrollToCurrent();
      }).catch(() => {
        this.beep("error");
        this.setFlash("error");
      });
    },
    setFlash(type) {
      this.flash = type;
      clearTimeout(this.flashTimer);
      this.flashTimer = setTimeout(() => {
        this.flash = "";
      }, 600);
    },
    scrollToCurrent() {
      this.$nextTick(() => {
        const el = this.$el.querySelector(".current-card");
        if (el && el.scrollIntoView) {
          el.scrollIntoView({ behavior: "smooth", block: "nearest" });
        }
      });
    },
    onPhotosChange(photos) {
      if (!this.current) {
        return;
      }
      updatePackagePhotos(this.current.id, photos).then(() => {
        this.syncRow(this.current);
      });
    },
    syncRow(pkg) {
      const row = this.recent.find(r => r.id === pkg.id);
      if (row) {
        Object.assign(row, pkg);
      } else {
        this.recent.unshift(pkg);
      }
    },
    handlePhoto(row) {
      this.current = { ...row };
      this.wasDuplicate = null;
      this.scrollToCurrent();
    },
    handleDelete(row) {
      this.$modal.confirm(`确认撤销入库「${row.trackingNo}」？该记录会被删除，可重新扫码入库。`).then(() => {
        return delPackage(row.id);
      }).then(() => {
        this.$modal.msgSuccess("已撤销");
        if (this.current && this.current.id === row.id) {
          this.current = null;
        }
        this.recent = this.recent.filter(r => r.id !== row.id);
        this.todayCount = Math.max(0, this.todayCount - 1);
        this.custTodayCount = Math.max(0, this.custTodayCount - 1);
      }).catch(() => {});
    },
    /** 提示音：成功一声、重复两声、失败低音 */
    beep(type) {
      try {
        const Ctx = window.AudioContext || window.webkitAudioContext;
        if (!Ctx) {
          return;
        }
        if (!this.audioCtx) {
          this.audioCtx = new Ctx();
        }
        if (this.audioCtx.state === "suspended") {
          this.audioCtx.resume();
        }
        const seq = { ok: [[880, 0.12]], dup: [[660, 0.1], [660, 0.1]], error: [[220, 0.3]] }[type];
        let t = this.audioCtx.currentTime;
        seq.forEach(([freq, dur]) => {
          const osc = this.audioCtx.createOscillator();
          const gain = this.audioCtx.createGain();
          osc.type = "sine";
          osc.frequency.value = freq;
          gain.gain.setValueAtTime(0.15, t);
          gain.gain.exponentialRampToValueAtTime(0.001, t + dur);
          osc.connect(gain);
          gain.connect(this.audioCtx.destination);
          osc.start(t);
          osc.stop(t + dur);
          t += dur + 0.04;
        });
      } catch (e) {
        // 提示音失败不影响业务
      }
    }
  }
};
</script>

<style scoped lang="scss">
.scan-page {
  .step-label {
    font-size: 13px;
    color: #606266;
    margin-bottom: 6px;
  }
  .scan-top {
    margin-bottom: 12px;
    .el-col {
      margin-bottom: 8px;
    }
  }
  .scan-input-wrap {
    border-radius: 4px;
    transition: box-shadow 0.2s;
    &.flash-ok {
      box-shadow: 0 0 0 3px #67c23a;
    }
    &.flash-dup {
      box-shadow: 0 0 0 3px #e6a23c;
    }
    &.flash-error {
      box-shadow: 0 0 0 3px #f56c6c;
    }
  }
  .scan-stats {
    font-size: 13px;
    color: #606266;
    margin-bottom: 12px;
    b {
      color: #409eff;
      font-size: 16px;
      margin: 0 2px;
    }
    .scan-stats-tip {
      margin-left: 12px;
      color: #909399;
    }
  }
  .current-card {
    margin-bottom: 12px;
    transition: border-color 0.2s;
    &.flash-ok {
      border-color: #67c23a;
    }
    &.flash-dup {
      border-color: #e6a23c;
    }
    &.flash-error {
      border-color: #f56c6c;
    }
    ::v-deep .el-card__header {
      padding: 10px 16px;
    }
    ::v-deep .el-card__body {
      padding: 14px 16px;
    }
  }
  .current-header {
    display: flex;
    flex-wrap: wrap;
    justify-content: space-between;
    align-items: center;
    gap: 6px;
    .current-title {
      display: flex;
      align-items: center;
      gap: 8px;
      .tracking {
        font-size: 20px;
        font-weight: 600;
        font-family: Consolas, Menlo, monospace;
        letter-spacing: 0.5px;
      }
    }
    .current-meta {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 14px;
      font-size: 13px;
      color: #606266;
      .meta-express {
        display: inline-flex;
        align-items: center;
        gap: 4px;
      }
    }
  }
  .empty-card {
    ::v-deep .el-card__body {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 10px;
      height: 120px;
      color: #909399;
      i {
        font-size: 40px;
      }
    }
  }
  .recent-table ::v-deep .el-image {
    width: 44px;
    height: 44px;
    border-radius: 4px;
    margin-right: 4px;
  }
}
</style>
