# 📮 万邦物流正式环境申请 - 最终版

**申请日期**: 2026-06-24  
**申请单位**: 深圳市速利达物流有限公司  
**系统域名**: https://www.sulianda.com.cn  
**申请状态**: ⏳ 待万邦物流IT确认

---

## 🎯 申请目的

申请万邦物流正式环境的API访问权限，用于生产环境运营。

**当前状态**: 已完成沙盒环境技术对接，现申请正式环境以投入生产使用。

---

## 📊 技术对接完成情况

### ✅ 已完成项目

#### 1. API字段映射修复
- **修复内容**: 万邦物流API字段映射
- **修复文件**: `Express15WanBangServiceImpl.java`
- **修复状态**: ✅ 完成

#### 2. 响应字段解析修复
- **修复前**: `success`/`result` → **修复后**: `Succeeded`/`Data`
- **修复状态**: ✅ 完成

#### 3. 数据类型转换方法
```java
// 新增辅助方法
private Double parseDouble(Object value) { ... }
private Integer parseInteger(Object value) { ... }
```

#### 4. 系统部署状态
- **生产域名**: https://www.sulianda.com.cn
- **系统架构**: Spring Boot + Vue.js
- **部署状态**: ✅ 运行正常
- **SSL证书**: ✅ 有效

---

## 🧪 测试对接数据

### 测试订单信息

| 订单号 | 订单ID | 物流公司 | 运输方式 | 创建时间 | 状态 |
|--------|--------|----------|----------|----------|------|
| WANB-TEST-001 | 26 | 万邦物流(15) | 3HPA | 2026-06-24 19:43 | 已创建 |
| WANB-TEST-002 | 27 | 万邦物流(15) | 3HPA | 2026-06-24 19:44 | 已创建 |

### 订单详情

**WANB-TEST-001:**
```json
{
  "orderNo": "WANB-TEST-001",
  "consigneeName": "Wanb Test Customer",
  "consigneeStreet": "123 Wanb Test Street",
  "consigneeCity": "Test City",
  "consigneeProvince": "CA",
  "consigneeCountryCode": "US",
  "consigneeTelephone": "1234567890",
  "goodsWeight": 1.20,
  "expressId": 15,
  "shippingMethod": "3HPA",
  "invoiceCnName": "测试商品",
  "invoiceEnName": "Test Product",
  "invoiceQuantity": "1",
  "invoiceUnitCharge": "10.00"
}
```

**WANB-TEST-002:**
```json
{
  "orderNo": "WANB-TEST-002",
  "consigneeName": "Sulianda Test",
  "consigneeStreet": "456 Sulianda Ave",
  "consigneeCity": "Shenzhen",
  "consigneeProvince": "Guangdong",
  "consigneeCountryCode": "CN",
  "consigneeTelephone": "8675512345678",
  "goodsWeight": 2.50,
  "expressId": 15,
  "shippingMethod": "3HPA",
  "invoiceCnName": "速利达测试",
  "invoiceEnName": "Sulianda Test",
  "invoiceQuantity": "2",
  "invoiceUnitCharge": "25.00"
}
```

---

## 🔧 技术实现详情

### 万邦物流配置

**当前配置 (沙盒环境):**
```yaml
物流公司ID: 15
物流公司名称: 万邦物流
标识代码: WB
API地址: http://api-sbx.wanbexpress.com/
授权账号: WNB43534
授权令牌: 6jjnseycphxz4we5
启用状态: 1 (启用)
```

**系统技术栈:**
- **后端**: Spring Boot 2.x
- **前端**: Vue.js + Element UI
- **数据库**: MySQL 5.7+
- **认证**: JWT
- **部署**: CentOS + Nginx

---

## 📝 申请事项

### 请求内容

#### 1. 提供正式环境API地址
- **当前沙盒地址**: `http://api-sbx.wanbexpress.com/`
- **需要获取**: 正式环境API地址

#### 2. 提供正式环境授权信息  
- **当前测试账号**: `WNB43534`
- **当前测试令牌**: `6jjnseycphxz4we5`
- **需要获取**: 正式环境授权账号和令牌

#### 3. 数据核对准备
- **测试单号**: WANB-TEST-001, WANB-TEST-002
- **订单数据**: 已准备好完整测试数据
- **核对方式**: 请告知具体要求

---

## 📞 联系信息

### 公司信息
```
公司名称: 深圳市速利达物流有限公司
官方网站: https://www.sulianda.com.cn
业务范围: 国际物流服务
```

### 技术支持
```
生产域名: https://www.sulianda.com.cn
服务器IP: 114.67.220.40
服务端口: 8444
系统状态: 正常运行
```

### 万邦对接信息
```
API文档: http://apidoc.wanbexpress.com/
技术支持: [请万邦提供联系方式]
对接流程: [请万邦提供具体要求]
```

---

## ✅ 声明与保证

**我方确认并保证:**

1. ✅ 已完成万邦物流API沙盒环境技术对接
2. ✅ 系统已部署到生产环境并运行稳定
3. ✅ 所有API字段映射已修复完成
4. ✅ 响应解析逻辑已正确实现
5. ✅ 准备好切换到正式环境
6. ✅ 将遵守万邦物流API使用规范
7. ✅ 保证数据安全和系统稳定运行
8. ✅ 配合万邦进行数据核对工作

---

## 📋 附录

### 附录1: API修复详情

**字段映射修复:**
```
ShippingAddress → ✅ 正确映射收货地址信息
ItemDetails → ✅ 正确映射商品明细
DeclaredValue → ✅ 正确映射申报价值
TotalValue → ✅ 正确映射总价值
TotalVolume → ✅ 正确映射总体积
```

**响应解析修复:**
```
Succeeded → ✅ 正确解析成功状态
Data → ✅ 正确解析返回数据
ProcessCode → ✅ 正确提取处理号
```

### 附录2: 系统功能清单

- ✅ 用户认证和授权
- ✅ 物流公司管理  
- ✅ 订单创建和管理
- ✅ 万邦物流集成
- ✅ 运输方式管理
- ✅ 地址库管理
- ✅ 商品信息管理
- ✅ 系统监控和日志

### 附录3: 接入点说明

**根据万邦官方文档:**
```
沙盒测试地址: http://api-sbx.wanbexpress.com/
正式运作地址: 测试对接完成后，请发单号给我司IT一起做数据核对。
待核对通过之后，我司会将会告知正式环境的API地址以及账号令牌。
```

---

## 🚀 后续行动计划

### 立即行动
1. ✅ 向万邦物流IT提交正式环境申请
2. ✅ 提供测试单号进行数据核对
3. ⏳ 等待万邦IT提供正式环境配置

### 获取正式环境后
1. 更新系统配置为正式环境
2. 验证正式环境API连接
3. 创建生产订单测试
4. 正式投入生产使用

---

## 📧 申请提交信息

**申请单位**: 深圳市速利达物流有限公司  
**申请日期**: 2026-06-24  
**技术联系人**: 系统管理员  
**申请域名**: https://www.sulianda.com.cn  
**测试单号**: WANB-TEST-001, WANB-TEST-002  
**申请状态**: ⏳ 待万邦物流IT确认  

---

**文档版本**: v2.0 (最终版)  
**最后更新**: 2026-06-24 19:45  
**文档状态**: 准备提交  
**下一步**: 等待万邦物流IT审核并提供正式环境配置

---

## 📞 联系方式更新

**万邦物流IT联系方式 (待补充):**
- **对接负责人**: [待提供]
- **技术支持邮箱**: [待提供]  
- **联系电话**: [待提供]
- **申请流程**: [待确认]

**我方联系方式:**
- **技术支持**: admin@sulianda.com.cn
- **系统管理**: root@114.67.220.40
- **紧急联系**: [待提供]

---

**✅ 申请材料准备完成，等待提交给万邦物流IT部门审核。**
