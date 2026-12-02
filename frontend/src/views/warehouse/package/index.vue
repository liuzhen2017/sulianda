<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="快递单号" prop="trackingNo">
        <el-input v-model="queryParams.trackingNo" placeholder="请输入快递单号" clearable style="width: 180px;" @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="客户" prop="custId">
        <el-select v-model="queryParams.custId" filterable clearable placeholder="全部客户" style="width: 200px;">
          <el-option v-for="c in customers" :key="c.userId" :label="c.nickName || c.userName" :value="c.userId" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 120px;">
          <el-option v-for="dict in dict.type.busi_package_status" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="箱号" prop="boxNo">
        <el-input v-model="queryParams.boxNo" placeholder="请输入箱号" clearable style="width: 150px;" @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="国外单号" prop="trackingNoAbroad">
        <el-input v-model="queryParams.trackingNoAbroad" placeholder="请输入国外单号" clearable style="width: 180px;" @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="入库日期">
        <el-date-picker v-model="dateRange" size="small" style="width: 240px" value-format="yyyy-MM-dd" type="daterange" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-full-screen" size="mini" @click="goScan" v-hasPermi="['warehouse:package:scan']">扫码入库</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="el-icon-s-grid" size="mini" :disabled="multiple" @click="handlePack" v-hasPermi="['warehouse:package:pack']">合并装箱</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['warehouse:package:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['warehouse:package:export']">导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="packageList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="50" align="center" :selectable="row => row.status === '1'" />
      <el-table-column label="快递单号" prop="trackingNo" min-width="190" show-overflow-tooltip>
        <template slot-scope="scope"><span class="tracking">{{ scope.row.trackingNo }}</span></template>
      </el-table-column>
      <!-- 入库后可直接在列表里改快递公司（扫描枪自动识别不准时用），需要 warehouse:package:edit -->
      <el-table-column label="快递公司" prop="expressCompany" width="150">
        <template slot-scope="scope">
          <el-select
            v-if="canEditExpress"
            v-model="scope.row.expressCompany"
            size="mini"
            filterable
            allow-create
            clearable
            default-first-option
            placeholder="未识别，点此选择"
            style="width: 100%;"
            @change="onExpressChange(scope.row, $event)"
          >
            <el-option v-for="name in expressCompanies" :key="name" :label="name" :value="name" />
          </el-select>
          <span v-else>{{ scope.row.expressCompany || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="客户" prop="custName" width="130" show-overflow-tooltip>
        <template slot-scope="scope">{{ scope.row.custName }}<span v-if="scope.row.custUserName" class="sub">（{{ scope.row.custUserName }}）</span></template>
      </el-table-column>
      <el-table-column label="照片" width="120">
        <template slot-scope="scope">
          <image-preview v-if="scope.row.photos" :src="scope.row.photos" width="40" height="40" />
          <el-tag v-else type="danger" size="mini">缺照片</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" prop="status" width="90" align="center">
        <template slot-scope="scope"><dict-tag :options="dict.type.busi_package_status" :value="scope.row.status" /></template>
      </el-table-column>
      <el-table-column label="箱号" prop="boxNo" width="170">
        <template slot-scope="scope">
          <el-link v-if="scope.row.boxId" type="primary" @click="goBox(scope.row.boxId)">{{ scope.row.boxNo }}</el-link>
        </template>
      </el-table-column>
      <el-table-column label="国外单号" prop="trackingNoAbroad" min-width="160" show-overflow-tooltip />
      <el-table-column label="备注" prop="remark" min-width="120" show-overflow-tooltip />
      <el-table-column label="入库时间" prop="inDate" width="160">
        <template slot-scope="scope"><span>{{ parseTime(scope.row.inDate) }}</span></template>
      </el-table-column>
      <el-table-column label="入库操作人" prop="inBy" width="100" />
      <el-table-column label="操作" width="190" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-camera" @click="handlePhoto(scope.row)" v-hasPermi="['warehouse:package:edit']">拍照</el-button>
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['warehouse:package:edit']">修改</el-button>
          <el-button v-if="scope.row.status === '2'" size="mini" type="text" icon="el-icon-remove-outline" @click="handleUnbox(scope.row)" v-hasPermi="['warehouse:package:unpack','warehouse:box:edit']">移出箱</el-button>
          <el-button v-if="scope.row.status === '1'" size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['warehouse:package:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <!-- 修改 -->
    <el-dialog :title="title" :visible.sync="open" width="520px" append-to-body>
      <el-form ref="form" :model="form" label-width="100px">
        <el-form-item label="快递单号"><span class="tracking">{{ form.trackingNo }}</span></el-form-item>
        <el-form-item label="快递公司" prop="expressCompany">
          <el-select v-model="form.expressCompany" filterable allow-create clearable default-first-option placeholder="选择或输入快递公司" style="width: 100%;">
            <el-option v-for="name in expressCompanies" :key="name" :label="name" :value="name" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属客户" prop="custId">
          <el-select v-model="form.custId" filterable placeholder="选择客户" style="width: 100%;">
            <el-option v-for="c in customers" :key="c.userId" :label="c.nickName || c.userName" :value="c.userId" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit placeholder="选填" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="open = false">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 拍照 -->
    <el-dialog title="包裹照片" :visible.sync="photoOpen" width="560px" append-to-body>
      <div class="photo-dialog-info">
        <span class="tracking">{{ photoForm.trackingNo }}</span>
        <span>{{ photoForm.custName }}</span>
      </div>
      <camera-capture v-model="photoForm.photos" :limit="2" :labels="['面单照片', '包裹照片']" @change="onPhotoChange" />
      <div slot="footer" class="dialog-footer"><el-button @click="photoOpen = false">关 闭</el-button></div>
    </el-dialog>

    <!-- 合并装箱 -->
    <el-dialog :title="`合并装箱（已勾选 ${ids.length} 个包裹）`" :visible.sync="packOpen" width="560px" append-to-body>
      <el-alert title="已勾选的包裹将合并成一个箱，箱号由系统自动生成（也可在下方手工填写）" type="info" :closable="false" show-icon class="pack-alert" />
      <el-form label-width="100px">
        <el-form-item label="箱号">
          <el-input v-model="packForm.boxNo" maxlength="32" placeholder="留空则自动生成（BOX+日期+流水），也可手工填写" @input="val => (packForm.boxNo = val.replace(/\s+/g, ''))" />
          <div class="form-tip">仅限字母、数字和 - _ .，长度 2~32；生成后仍可在装箱管理里修改</div>
        </el-form-item>
        <el-form-item label="客户">
          <span>{{ packCustNames }}</span>
        </el-form-item>
        <el-form-item label="分类/线路">
          <el-select v-model="packForm.category" filterable allow-create clearable default-first-option placeholder="选择或输入线路（选填）" style="width: 100%;">
            <el-option v-for="dict in dict.type.busi_box_category" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="packForm.remark" type="textarea" :rows="3" maxlength="1000" show-word-limit placeholder="选填，如改地址到哪里；国外单号可在装箱管理里填写" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="packLoading" @click="submitPack">生成箱号并装箱</el-button>
        <el-button @click="packOpen = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listPackage, updatePackage, updatePackagePhotos, packPackages, removeFromBox, delPackage, customerOptions } from "@/api/warehouse/package";
import CameraCapture from "@/components/CameraCapture";
import { DOMESTIC_EXPRESS_COMPANIES } from "@/utils/express";
import { checkPermi } from "@/utils/permission";

export default {
  name: "Package",
  components: { CameraCapture },
  dicts: ["busi_package_status", "busi_box_category"],
  data() {
    return {
      loading: true,
      customers: [],
      expressCompanies: DOMESTIC_EXPRESS_COMPANIES,
      canEditExpress: checkPermi(["warehouse:package:edit"]),
      showSearch: true,
      total: 0,
      packageList: [],
      ids: [],
      multiple: true,
      dateRange: [],
      queryParams: {
        pageNum: 1,
        pageSize: 20,
        trackingNo: null,
        custId: null,
        status: null,
        boxNo: null,
        trackingNoAbroad: null
      },
      open: false,
      title: "",
      form: {},
      photoOpen: false,
      photoForm: {},
      packOpen: false,
      packLoading: false,
      packForm: { boxNo: null, category: null, remark: null }
    };
  },
  computed: {
    packCustNames() {
      const names = [];
      this.packageList.filter(p => this.ids.includes(p.id)).forEach(p => {
        if (p.custName && !names.includes(p.custName)) {
          names.push(p.custName);
        }
      });
      return names.join("、") || "-";
    }
  },
  created() {
    customerOptions().then(res => {
      this.customers = res.data || [];
    });
    this.getList();
  },
  methods: {
    getList() {
      this.loading = true;
      listPackage(this.addDateRange(this.queryParams, this.dateRange)).then(res => {
        this.packageList = res.rows || [];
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
    goScan() {
      this.$router.push("/pkg/scan");
    },
    goBox(boxId) {
      this.$router.push({ path: "/pkg/box", query: { boxId } });
    },
    handlePhoto(row) {
      this.photoForm = { id: row.id, trackingNo: row.trackingNo, custName: row.custName, photos: row.photos || "" };
      this.photoOpen = true;
    },
    onPhotoChange(photos) {
      updatePackagePhotos(this.photoForm.id, photos).then(() => {
        const row = this.packageList.find(p => p.id === this.photoForm.id);
        if (row) {
          row.photos = photos;
        }
      });
    },
    handleUpdate(row) {
      this.form = { id: row.id, trackingNo: row.trackingNo, expressCompany: row.expressCompany, custId: row.custId, remark: row.remark };
      this.open = true;
      this.title = "修改包裹";
    },
    submitForm() {
      updatePackage(this.form).then(() => {
        this.$modal.msgSuccess("修改成功");
        this.open = false;
        this.getList();
      });
    },
    /** 列表里直接改快递公司 */
    onExpressChange(row, val) {
      const name = (val || "").trim();
      row.expressCompany = name;
      updatePackage({ id: row.id, expressCompany: name }).then(() => {
        this.$message({ type: "success", message: `已保存：${row.trackingNo} → ${name || "（清空）"}`, duration: 1500 });
      }).catch(() => {
        this.getList();
      });
    },
    handleUnbox(row) {
      this.$modal.confirm(`确认把「${row.trackingNo}」移出箱 ${row.boxNo}？移出后回到已入库状态。`).then(() => {
        return removeFromBox([row.id]);
      }).then(() => {
        this.$modal.msgSuccess("已移出箱");
        this.getList();
      }).catch(() => {});
    },
    handlePack() {
      if (!this.ids.length) {
        return;
      }
      const selected = this.packageList.filter(p => this.ids.includes(p.id));
      const noPhoto = selected.filter(p => (p.photos || "").split(",").filter(s => s).length < 2).length;
      const doOpen = () => {
        this.packForm = { boxNo: null, category: null, remark: null };
        this.packOpen = true;
      };
      if (noPhoto > 0) {
        this.$modal.confirm(`有 ${noPhoto} 个包裹不足 2 张照片，确定仍然装箱吗？`).then(doOpen).catch(() => {});
      } else {
        doOpen();
      }
    },
    submitPack() {
      this.packLoading = true;
      packPackages({ ids: this.ids, boxNo: (this.packForm.boxNo || "").trim() || undefined, category: this.packForm.category, remark: this.packForm.remark }).then(res => {
        this.packLoading = false;
        this.packOpen = false;
        const box = res.data || {};
        this.$alert(
          `<div style="line-height:1.8">装箱成功<br/>箱号：<b style="font-size:20px;letter-spacing:1px">${box.boxNo}</b><br/>包裹数：${(box.packages || []).length}</div>`,
          "合并装箱",
          { dangerouslyUseHTMLString: true, confirmButtonText: "去填写国外单号", cancelButtonText: "留在本页", showCancelButton: true, type: "success" }
        ).then(() => {
          this.$router.push({ path: "/pkg/box", query: { boxId: box.id } });
        }).catch(() => {});
        this.getList();
      }).catch(() => {
        this.packLoading = false;
      });
    },
    handleDelete(row) {
      const deleteIds = row.id || this.ids;
      this.$modal.confirm('是否确认删除所选的已入库包裹记录？').then(() => {
        return delPackage(deleteIds);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    handleExport() {
      this.download("warehouse/package/export", this.addDateRange({ ...this.queryParams }, this.dateRange), `package_${new Date().getTime()}.xlsx`);
    }
  }
};
</script>

<style scoped lang="scss">
.tracking {
  font-family: Consolas, Menlo, monospace;
  font-weight: 600;
}
.sub {
  color: #909399;
  font-size: 12px;
}
.photo-dialog-info {
  display: flex;
  gap: 14px;
  align-items: center;
  margin-bottom: 14px;
  font-size: 15px;
  .tracking {
    font-size: 18px;
  }
}
.pack-alert {
  margin-bottom: 14px;
}
.form-tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  margin-top: 4px;
}
</style>
