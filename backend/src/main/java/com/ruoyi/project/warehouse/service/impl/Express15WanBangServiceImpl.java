package com.ruoyi.project.warehouse.service.impl;

import cn.hutool.core.map.MapUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.project.warehouse.input.ExpressOrderInput;
import com.ruoyi.project.warehouse.input.GetExpressFreeInput;
import com.ruoyi.project.warehouse.input.PrintExpressInfoInput;
import com.ruoyi.project.warehouse.output.CountryListVo;
import com.ruoyi.project.warehouse.output.ExpressFeeVo;
import com.ruoyi.project.warehouse.output.OrderResultOutput;
import com.ruoyi.project.warehouse.output.PrintExpressOutput;
import com.ruoyi.project.warehouse.service.ExpressServiceBaseService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 万邦物流服务实现
 * @see http://apidoc.wanbexpress.com/
 */
@Service
@Slf4j
public class Express15WanBangServiceImpl extends ExpressServiceBaseService {

    private static final String SANDBOX_URL = "http://api-sbx.wanbexpress.com/";
    private static final String PRODUCTION_URL = "http://api.wanbexpress.com/";

    @Override
    public AjaxResult queryExpressFree(GetExpressFreeInput expressFreeInput) {
        throw new ServiceException("万邦物流暂不支持运费查询，请先创建订单后确认价格");
    }

    @Override
    public List<PrintExpressOutput> queryInfo(PrintExpressInfoInput printExpressInfoInput) {
        String orderNo = printExpressInfoInput.getOrderNo();
        if (StringUtils.isBlank(orderNo)) {
            throw new ServiceException("万邦物流面单查询需要订单号");
        }

        Map<String, Object> params = MapUtil.ofEntries(
                Pair.of("ProcessCode", orderNo)
        );

        try {
            Map response = request("GET", "/parcels/label", params, null);
            Map data = (Map) response.get("Data");

            PrintExpressOutput output = new PrintExpressOutput();
            if (data != null) {
                Object labelUrl = data.get("LabelUrl");
                if (labelUrl != null) {
                    output.setLableFile(String.valueOf(labelUrl));
                    output.setLableFileType("pdf");
                }
            }
            return Collections.singletonList(output);
        } catch (Exception e) {
            throw new ServiceException("万邦物流获取面单失败: " + e.getMessage());
        }
    }

    @Override
    public List<CountryListVo> queryCountryList() {
        try {
            Map response = request("GET", "/warehouses", null, null);
            Object data = response.get("Data");
            if (data instanceof List) {
                List<Map> list = (List<Map>) data;
                return list.stream().map(item -> CountryListVo.builder()
                        .code(String.valueOf(item.get("WarehouseCode")))
                        .cnname(String.valueOf(item.get("WarehouseName")))
                        .enname(String.valueOf(item.get("WarehouseNameEn")))
                        .build()).collect(Collectors.toList());
            }
        } catch (Exception e) {
            log.warn("万邦物流获取仓库列表失败: {}", e.getMessage());
        }
        return Collections.emptyList();
    }

    @Override
    public List<CountryListVo> getShippingMethod() {
        try {
            Map response = request("GET", "/services", null, null);
            Object data = response.get("Data");
            if (data instanceof List) {
                List<Map> list = (List<Map>) data;
                return list.stream().map(item -> CountryListVo.builder()
                        .code(String.valueOf(item.get("ServiceCode")))
                        .cnname(String.valueOf(item.get("ServiceName")))
                        .enname(String.valueOf(item.get("ServiceNameEn")))
                        .note(String.valueOf(item.get("Description")))
                        .build()).collect(Collectors.toList());
            }
        } catch (Exception e) {
            log.warn("万邦物流获取产品服务失败: {}", e.getMessage());
        }
        return Collections.emptyList();
    }

    @Override
    public OrderResultOutput createOrder(ExpressOrderInput input) {
        if (input.getConsignee() == null) {
            throw new ServiceException("万邦物流创建订单缺少收件人信息");
        }
        if (input.getInvoice() == null || input.getInvoice().length == 0) {
            throw new ServiceException("万邦物流创建订单缺少报关信息");
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("ReferenceId", input.getReferenceNo());
        payload.put("SellingPlatformOrder", null);
        payload.put("ShippingMethod", input.getShippingMethod());
        payload.put("WarehouseCode", "CN"); // 默认使用中国仓库
        payload.put("ItemType", "SPX");
        payload.put("TradeType", "B2C");
        payload.put("WithBatteryType", "NOBattery");
        payload.put("IsMPS", false);
        payload.put("AllowRemoteArea", true);
        payload.put("AutoConfirm", false);

        // 收件人信息 - 按照API文档格式
        Map<String, Object> shippingAddress = new LinkedHashMap<>();
        shippingAddress.put("Company", input.getConsignee().getConsigneeCompany());
        shippingAddress.put("Street1", input.getConsignee().getConsigneeStreet());
        shippingAddress.put("Street2", "");
        shippingAddress.put("Street3", null);
        shippingAddress.put("City", input.getConsignee().getConsigneeCity());
        shippingAddress.put("Province", input.getConsignee().getConsigneeProvince());
        shippingAddress.put("Country", "");
        shippingAddress.put("CountryCode", input.getConsignee().getConsigneeCountryCode());
        shippingAddress.put("Postcode", input.getConsignee().getConsigneePostCode());
        shippingAddress.put("Contacter", input.getConsignee().getConsigneeName());
        shippingAddress.put("Tel", input.getConsignee().getConsigneeTelephone());
        shippingAddress.put("Email", input.getConsignee().getConsigneeEmail());
        shippingAddress.put("TaxId", "");
        payload.put("ShippingAddress", shippingAddress);

        // 货物信息（从invoice中获取）- 按照API文档格式
        List<Map<String, Object>> itemDetails = new ArrayList<>();
        double totalValue = 0.0;
        if (input.getInvoice() != null && input.getInvoice().length > 0) {
            // 计算每个商品的平均重量
            double orderWeight = parseDouble(input.getOrderWeight());
            double avgWeight = input.getInvoice().length > 0 ? orderWeight / input.getInvoice().length : orderWeight;

            for (com.ruoyi.project.warehouse.input.ExpressOrderInvoiceInput invoice : input.getInvoice()) {
                Map<String, Object> itemMap = new LinkedHashMap<>();
                itemMap.put("GoodsId", StringUtils.defaultIfBlank(invoice.getSku(), ""));
                itemMap.put("GoodsTitle", invoice.getInvoiceCnName());
                itemMap.put("DeclaredNameEn", invoice.getInvoiceEnName());
                itemMap.put("DeclaredNameCn", invoice.getInvoiceCnName());

                // 解析单价和数量
                double unitCharge = parseDouble(invoice.getInvoiceUnitCharge());
                int quantity = parseInteger(invoice.getInvoiceQuantity());

                // 声明价值
                Map<String, Object> declaredValue = new LinkedHashMap<>();
                declaredValue.put("Code", StringUtils.defaultIfBlank(invoice.getInvoiceCurrencyCode(), "USD"));
                declaredValue.put("Value", unitCharge);
                itemMap.put("DeclaredValue", declaredValue);

                itemMap.put("WeightInKg", avgWeight);
                itemMap.put("Quantity", quantity);
                itemMap.put("HSCode", StringUtils.defaultIfBlank(invoice.getHsCode(), ""));
                itemMap.put("CaseCode", "");
                itemMap.put("SalesUrl", StringUtils.defaultIfBlank(invoice.getInvoiceUrl(), ""));
                itemMap.put("IsSensitive", "Y".equalsIgnoreCase(invoice.getBattery()));
                itemMap.put("Brand", "");
                itemMap.put("Model", "");
                itemMap.put("MaterialCn", StringUtils.defaultIfBlank(invoice.getInvoiceMaterial(), ""));
                itemMap.put("MaterialEn", "");
                itemMap.put("UsageCn", "");
                itemMap.put("UsageEn", "");
                itemDetails.add(itemMap);

                // 累计总价值
                totalValue += unitCharge * quantity;
            }
        }
        payload.put("ItemDetails", itemDetails);

        // 总价值
        Map<String, Object> totalValueObj = new LinkedHashMap<>();
        totalValueObj.put("Code", "USD");
        totalValueObj.put("Value", totalValue);
        payload.put("TotalValue", totalValueObj);

        // 总体积
        Map<String, Object> totalVolume = new LinkedHashMap<>();
        totalVolume.put("Length", parseDouble(input.getOrderLength()));
        totalVolume.put("Width", parseDouble(input.getOrderLength())); // 使用 length 作为 width 的默认值
        totalVolume.put("Height", parseDouble(input.getOrderHeight()));
        totalVolume.put("Unit", "CM");
        payload.put("TotalVolume", totalVolume);

        // 重量
        payload.put("WeightInKg", parseDouble(input.getOrderWeight()));

        // 备注
        payload.put("Notes", StringUtils.defaultIfBlank(input.getOrder_info(), ""));
        payload.put("BatchNo", "");
        payload.put("TrackingNumber", "");

        // 发件人信息 - 如果有提供
        if (input.getShipper() != null) {
            Map<String, Object> shipperInfo = new LinkedHashMap<>();
            shipperInfo.put("Name", input.getShipper().getShipperName());
            shipperInfo.put("Company", input.getShipper().getShipperCompany());
            shipperInfo.put("Street1", input.getShipper().getShipperStreet());
            shipperInfo.put("City", input.getShipper().getShipperCity());
            shipperInfo.put("Province", input.getShipper().getShipperProvince());
            shipperInfo.put("Postcode", input.getShipper().getShipperPostcode());
            shipperInfo.put("CountryCode", "CN");
            shipperInfo.put("Tel", input.getShipper().getShipperTelephone());
            shipperInfo.put("Email", input.getShipper().getShipperEmail());
            shipperInfo.put("TaxId", "");
            payload.put("ShipperInfo", shipperInfo);
        } else {
            payload.put("ShipperInfo", null);
        }

        Map response = request("POST", "/parcels", null, payload);
        Map data = (Map) response.get("Data");

        if (data == null) {
            throw new ServiceException("万邦物流创建订单失败，响应为空");
        }

        return OrderResultOutput.builder()
                .orderId(String.valueOf(data.get("ProcessCode")))
                .refrenceNo(String.valueOf(data.get("ReferenceId")))
                .shippingMethodNo(String.valueOf(data.get("TrackingNumber")))
                .build();
    }

    private Map request(String method, String path, Map<String, Object> queryParams, Object bodyObj) {
        String baseUrl = getBaseUrl();
        String accountNo = getBusiExpress().getAuthorizationNo();
        String token = getBusiExpress().getAuthorizationCode();
        if (StringUtils.isBlank(accountNo) || StringUtils.isBlank(token)) {
            throw new ServiceException("万邦物流授权账号或Token配置为空");
        }

        String url = baseUrl + path;
        Map<String, String> headers = new HashMap<>();
        // 万邦物流使用自定义认证格式: Authorization: Hc-OweDeveloper AccountNo;Token;Nonce
        String nonce = String.valueOf(System.currentTimeMillis());
        headers.put("Authorization", "Hc-OweDeveloper " + accountNo + ";" + token + ";" + nonce);
        headers.put("Content-Type", "application/json;charset=utf-8");
        headers.put("Accept", "application/json");

        String responseBody;
        try {
            if ("GET".equalsIgnoreCase(method)) {
                if (queryParams != null && !queryParams.isEmpty()) {
                    url = url + "?" + cn.hutool.core.util.URLUtil.buildQuery(queryParams, StandardCharsets.UTF_8);
                }
                responseBody = HttpRequest.get(url).addHeaders(headers).execute().body();
            } else if ("POST".equalsIgnoreCase(method)) {
                String bodyJson = bodyObj == null ? "{}" : JSON.toJSONString(bodyObj);
                responseBody = HttpRequest.post(url).addHeaders(headers).body(bodyJson).execute().body();
            } else {
                throw new ServiceException("万邦物流不支持的请求方法：" + method);
            }
        } catch (Exception e) {
            log.error("万邦物流请求失败: url={}, method={}", url, method, e);
            throw new ServiceException("万邦物流请求失败：" + e.getMessage());
        }

        log.info("万邦物流响应: {}", responseBody);

        Map response = JSON.parseObject(responseBody, Map.class);
        Object succeeded = response.get("Succeeded");
        if (!(succeeded instanceof Boolean) || !((Boolean) succeeded)) {
            Object error = response.get("Error");
            String message = error != null ? String.valueOf(error) : "未知错误";
            throw new ServiceException("万邦物流请求失败: " + message);
        }
        return response;
    }

    private String getBaseUrl() {
        String configuredUrl = getBusiExpress().getApiUrl();
        if (StringUtils.isNotBlank(configuredUrl)) {
            return configuredUrl;
        }
        // 默认使用沙盒环境
        return SANDBOX_URL;
    }

    /**
     * 解析字符串为double值
     */
    private double parseDouble(String value) {
        if (StringUtils.isBlank(value)) {
            return 0.0;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            log.warn("无法解析数字值: {}", value);
            return 0.0;
        }
    }

    /**
     * 解析字符串为int值
     */
    private int parseInteger(String value) {
        if (StringUtils.isBlank(value)) {
            return 0;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            log.warn("无法解析整数值: {}", value);
            return 0;
        }
    }

    @Data
    public static class WanBangResponse {
        private Boolean success;
        private String message;
        private Map<String, Object> result;
    }
}
