package com.ruoyi.project.warehouse.service.impl;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.URLUtil;
import cn.hutool.http.HttpRequest;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.sign.Md5Utils;
import com.ruoyi.framework.redis.RedisCache;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@Slf4j
public class Express08YunTuServiceImpl extends ExpressServiceBaseService {

    @Autowired
    private RedisCache redisCache;

    private volatile TokenResponse tokenResponse;
    private String busiExpressMd5;

    @Override
    public AjaxResult queryExpressFree(GetExpressFreeInput expressFreeInput) {
        String cacheKey = buildFeeCacheKey(expressFreeInput);
        ExpressFeeVo cached = redisCache.getCacheObject(cacheKey);
        if (cached != null) {
            return AjaxResult.success(cached);
        }

        Map<String, Object> params = MapUtil.ofEntries(
                Pair.of("country_code", expressFreeInput.getCountryCode()),
                Pair.of("weight", expressFreeInput.getWeight()),
                Pair.of("weight_unit", "KG")
        );
        if (StringUtils.isNotBlank(expressFreeInput.getCargoType())) {
            params.put("package_type", expressFreeInput.getCargoType());
        }
        if (StringUtils.isNotBlank(expressFreeInput.getPostCode())) {
            params.put("postal_code", expressFreeInput.getPostCode());
        }
        if (StringUtils.isNotBlank(expressFreeInput.getLength())) {
            params.put("length", expressFreeInput.getLength());
        }
        if (StringUtils.isNotBlank(expressFreeInput.getWidth())) {
            params.put("width", expressFreeInput.getWidth());
        }
        if (StringUtils.isNotBlank(expressFreeInput.getHeight())) {
            params.put("height", expressFreeInput.getHeight());
        }
        if (StringUtils.isNotBlank(expressFreeInput.getLocation())) {
            params.put("origin", expressFreeInput.getLocation());
        }

        Map response = request("GET", "/v1/price-trial/get", params, null);
        List<Map> rows = JSON.parseArray(JSON.toJSONString(response.get("result")), Map.class);
        List<ExpressFeeVo> items = rows.stream().map(this::toFeeItem).collect(Collectors.toList());
        ExpressFeeVo result = ExpressFeeVo.builder()
                .name(getBusiExpress().getName())
                .items(items)
                .build();
        redisCache.setCacheObject(cacheKey, result, 7200, TimeUnit.MINUTES);
        return AjaxResult.success(result);
    }

    @Override
    public List<CountryListVo> queryCountryList() {
        Map response = request("GET", "/v1/basic-data/countries/getlist", null, null);
        Map result = (Map) response.get("result");
        List<Map> list = result == null ? Collections.emptyList() : (List<Map>) result.get("list");
        return list.stream().map(item -> CountryListVo.builder()
                .code(String.valueOf(item.get("country_code")))
                .cnname(String.valueOf(item.get("country_name")))
                .enname(String.valueOf(item.get("country_code_three")))
                .build()).collect(Collectors.toList());
    }

    @Override
    public List<CountryListVo> getShippingMethod() {
        Map response = request("GET", "/v1/basic-data/products/getlist", null, null);
        List<Map> detail = (List<Map>) response.get("detail");
        if (detail == null) {
            return Collections.emptyList();
        }
        return detail.stream().map(item -> CountryListVo.builder()
                .code(String.valueOf(item.get("product_code")))
                .cnname(String.valueOf(item.get("product_name")))
                .enname(String.valueOf(item.get("product_name")))
                .build()).collect(Collectors.toList());
    }

    @Override
    public List<PrintExpressOutput> queryInfo(PrintExpressInfoInput printExpressInfoInput) {
        String orderNumber = printExpressInfoInput.getOrderNo();
        if (StringUtils.isBlank(orderNumber) && printExpressInfoInput.getListOrder() != null && printExpressInfoInput.getListOrder().length > 0) {
            orderNumber = printExpressInfoInput.getListOrder()[0].getReferenceNo();
        }
        if (StringUtils.isBlank(orderNumber)) {
            throw new ServiceException("单号不能为空");
        }
        Map<String, Object> params = MapUtil.ofEntries(Pair.of("order_number", orderNumber));
        Map response = request("GET", "/v1/order/label/get", params, null);
        Map result = (Map) response.get("result");
        PrintExpressOutput output = new PrintExpressOutput();
        if (result != null) {
            output.setLableFile((String) result.get("url"));
            output.setLableFileType((String) result.get("label_type"));
        }
        return Collections.singletonList(output);
    }

    @Override
    public OrderResultOutput createOrder(ExpressOrderInput expressOrderInput) {
        throw new ServiceException("云途创建订单待按最新文档补完整请求体");
    }

    private Map request(String method, String path, Map<String, Object> queryParams, Object bodyObj) {
        long now = System.currentTimeMillis();
        String token = getAccessToken();
        String bodyJson = bodyObj == null ? null : JSON.toJSONString(bodyObj);
        String sign = sign(now, method, path, bodyJson);
        Map<String, String> headers = new HashMap<>();
        headers.put("date", String.valueOf(now));
        headers.put("sign", sign);
        headers.put("token", token);
        headers.put("Accept-Language", "zh-CN");
        headers.put("accept", "application/json");
        headers.put("Content-Type", "application/json;charset=utf-8");

        String url = getBusiExpress().getApiUrl() + path;
        String responseBody;
        if (StringUtils.equalsIgnoreCase("GET", method)) {
            if (queryParams != null && !queryParams.isEmpty()) {
                url = url + "?" + URLUtil.buildQuery(queryParams, StandardCharsets.UTF_8);
            }
            responseBody = HttpRequest.get(url).addHeaders(headers).execute().body();
        } else if (StringUtils.equalsIgnoreCase("POST", method)) {
            responseBody = HttpRequest.post(url).addHeaders(headers).body(bodyJson == null ? "{}" : bodyJson).execute().body();
        } else {
            throw new UnsupportedOperationException("不支持的请求方法：" + method);
        }

        Map response = JSON.parseObject(responseBody, Map.class);
        Object success = response.get("success");
        if (!(success instanceof Boolean) || !((Boolean) success)) {
            throw new ServiceException(String.valueOf(response.get("message") != null ? response.get("message") : response.get("msg")));
        }
        return response;
    }

    private synchronized String getAccessToken() {
        String currentMd5 = expressConfigMd5();
        if (!StringUtils.equals(busiExpressMd5, currentMd5) || tokenResponse == null || tokenResponse.getExpiresTime() == null || tokenResponse.getExpiresTime() < System.currentTimeMillis() - 300000L) {
            tokenResponse = requestToken();
            busiExpressMd5 = currentMd5;
        }
        return tokenResponse.getAccessToken();
    }

    private TokenResponse requestToken() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("grantType", "client_credentials");
        payload.put("appId", getBusiExpress().getAuthorizationNo());
        payload.put("appSecret", getBusiExpress().getAuthorizationCode());
        String body = HttpRequest.post(getBusiExpress().getApiUrl() + "/openapi/oauth2/token")
                .header("Content-Type", "application/json;charset=utf-8")
                .header("Accept-Language", "zh-CN")
                .body(JSON.toJSONString(payload))
                .execute()
                .body();
        TokenResponse token = JSON.parseObject(body, TokenResponse.class);
        if (token == null || StringUtils.isBlank(token.getAccessToken())) {
            throw new ServiceException(body);
        }
        token.setExpiresTime(System.currentTimeMillis() + token.getExpiresIn() * 1000);
        return token;
    }

    private String sign(long dateMillis, String method, String path, String bodyJson) {
        String content;
        if (StringUtils.isNotBlank(bodyJson)) {
            TreeMap bodyMap = com.alibaba.fastjson.JSON.parseObject(bodyJson, TreeMap.class);
            String sortedBody = com.alibaba.fastjson.JSON.toJSONString(bodyMap, SerializerFeature.SortField);
            content = String.format("body={%s}&date=%d&method=%s&url=%s", sortedBody, dateMillis, method.toUpperCase(), path);
        } else {
            content = String.format("date=%d&method=%s&url=%s", dateMillis, method.toUpperCase(), path);
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(getBusiExpress().getAuthorizationCode().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new ServiceException("云途签名失败: " + e.getMessage());
        }
    }

    private String expressConfigMd5() {
        try {
            return Md5Utils.to_MD5(JSON.toJSONString(getBusiExpress()));
        } catch (Exception e) {
            throw new ServiceException("生成云途配置摘要失败: " + e.getMessage());
        }
    }

    private String buildFeeCacheKey(GetExpressFreeInput expressFreeInput) {
        try {
            return "express:fee:yuntu:" + getBusiExpress().getId() + ":" + Md5Utils.to_MD5(JSON.toJSONString(expressFreeInput));
        } catch (Exception e) {
            throw new ServiceException("生成云途运费缓存键失败: " + e.getMessage());
        }
    }

    private ExpressFeeVo toFeeItem(Map row) {
        return ExpressFeeVo.builder()
                .name(String.valueOf(row.get("product_name")))
                .cost(String.valueOf(row.get("calculate_amount")))
                .unit((String) row.get("currency"))
                .build();
    }

    @Data
    public static class TokenResponse {
        private String code;
        private String message;
        private String accessToken;
        private Long expiresIn;
        private Long expiresTime;
    }
}
