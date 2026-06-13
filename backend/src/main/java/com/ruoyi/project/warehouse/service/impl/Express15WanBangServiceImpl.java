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
                Pair.of("handle_code", orderNo)
        );

        try {
            Map response = request("GET", "/api/parcels/label", params, null);
            Map result = (Map) response.get("result");

            PrintExpressOutput output = new PrintExpressOutput();
            if (result != null) {
                output.setLableFile(String.valueOf(result.get("label_url")));
                output.setLableFileType("pdf");
            }
            return Collections.singletonList(output);
        } catch (Exception e) {
            throw new ServiceException("万邦物流获取面单失败: " + e.getMessage());
        }
    }

    @Override
    public List<CountryListVo> queryCountryList() {
        try {
            Map response = request("GET", "/api/warehouses", null, null);
            Object warehouses = response.get("warehouses");
            if (warehouses instanceof List) {
                List<Map> list = (List<Map>) warehouses;
                return list.stream().map(item -> CountryListVo.builder()
                        .code(String.valueOf(item.get("warehouse_code")))
                        .cnname(String.valueOf(item.get("warehouse_name")))
                        .enname(String.valueOf(item.get("warehouse_name_en")))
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
            Map response = request("GET", "/api/services", null, null);
            Object shippingMethods = response.get("shippingMethods");
            if (shippingMethods instanceof List) {
                List<Map> list = (List<Map>) shippingMethods;
                return list.stream().map(item -> CountryListVo.builder()
                        .code(String.valueOf(item.get("service_code")))
                        .cnname(String.valueOf(item.get("service_name")))
                        .enname(String.valueOf(item.get("service_name_en")))
                        .note(String.valueOf(item.get("description")))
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
        if (input.getShipper() == null) {
            throw new ServiceException("万邦物流创建订单缺少发件人信息");
        }
        if (input.getInvoice() == null || input.getInvoice().length == 0) {
            throw new ServiceException("万邦物流创建订单缺少报关信息");
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("reference_no", input.getReferenceNo());
        payload.put("product_code", input.getShippingMethod());
        payload.put("warehouse_code", "CN");

        // 收件人信息
        payload.put("consignee_country_code", input.getConsignee().getConsigneeCountryCode());
        payload.put("consignee_name", input.getConsignee().getConsigneeName());
        payload.put("consignee_company", input.getConsignee().getConsigneeCompany());
        payload.put("consignee_address", input.getConsignee().getConsigneeStreet());
        payload.put("consignee_city", input.getConsignee().getConsigneeCity());
        payload.put("consignee_province", input.getConsignee().getConsigneeProvince());
        payload.put("consignee_post_code", input.getConsignee().getConsigneePostCode());
        payload.put("consignee_phone", input.getConsignee().getConsigneeTelephone());
        payload.put("consignee_mobile", input.getConsignee().getConsigneeMobile());
        payload.put("consignee_email", input.getConsignee().getConsigneeEmail());

        // 货物信息（从invoice中获取）
        List<Map<String, Object>> items = new ArrayList<>();
        if (input.getInvoice() != null && input.getInvoice().length > 0) {
            for (com.ruoyi.project.warehouse.input.ExpressOrderInvoiceInput invoice : input.getInvoice()) {
                Map<String, Object> itemMap = new LinkedHashMap<>();
                itemMap.put("sku", invoice.getSku());
                itemMap.put("item_name", invoice.getInvoiceCnName());
                itemMap.put("item_declared_name_en", invoice.getInvoiceEnName());
                itemMap.put("item_declared_value", invoice.getInvoiceUnitCharge());
                itemMap.put("quantity", invoice.getInvoiceQuantity());
                itemMap.put("item_weight", input.getOrderWeight());
                itemMap.put("hs_code", invoice.getHsCode());
                itemMap.put("material", invoice.getInvoiceMaterial());
                items.add(itemMap);
            }
        }
        payload.put("items", items);

        // 包裹信息
        payload.put("weight", input.getOrderWeight());
        payload.put("length", input.getOrderLength());
        payload.put("width", input.getOrderHeight());
        payload.put("height", input.getOrderHeight());
        payload.put("pieces", input.getOrderPieces());

        // 发件人信息
        payload.put("shipper_name", input.getShipper().getShipperName());
        payload.put("shipper_company", input.getShipper().getShipperCompany());
        payload.put("shipper_address", input.getShipper().getShipperStreet());
        payload.put("shipper_city", input.getShipper().getShipperCity());
        payload.put("shipper_province", input.getShipper().getShipperProvince());
        payload.put("shipper_post_code", input.getShipper().getShipperPostcode());
        payload.put("shipper_phone", input.getShipper().getShipperTelephone());
        payload.put("shipper_email", input.getShipper().getShipperEmail());

        Map response = request("POST", "/api/parcels", null, payload);
        Object resultObj = response.get("result");
        Map result = null;
        if (resultObj instanceof Map) {
            result = (Map) resultObj;
        } else if (resultObj instanceof List) {
            List<Map> list = (List<Map>) resultObj;
            if (!list.isEmpty()) {
                result = list.get(0);
            }
        }

        if (result == null) {
            throw new ServiceException("万邦物流创建订单失败，响应为空");
        }

        return OrderResultOutput.builder()
                .orderId(String.valueOf(result.get("handle_code")))
                .refrenceNo(String.valueOf(result.get("reference_no")))
                .shippingMethodNo(String.valueOf(result.get("tracking_number")))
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
        Object success = response.get("success");
        if (!(success instanceof Boolean) || !((Boolean) success)) {
            String message = String.valueOf(response.getOrDefault("message", response.get("msg")));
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

    @Data
    public static class WanBangResponse {
        private Boolean success;
        private String message;
        private Map<String, Object> result;
    }
}
