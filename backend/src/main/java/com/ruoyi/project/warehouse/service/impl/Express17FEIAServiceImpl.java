package com.ruoyi.project.warehouse.service.impl;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@Slf4j
public class Express17FEIAServiceImpl extends ExpressServiceBaseService {

    @Autowired
    private RedisCache redisCache;

    private final Map<String, CountryListVo> shippingMethodCache = new ConcurrentHashMap<>();

    @Override
    public AjaxResult queryExpressFree(GetExpressFreeInput expressFreeInput) {
        String cacheKey;
        try {
            cacheKey = "express:fee:17feia:" + getBusiExpress().getId() + ":" + Md5Utils.to_MD5(JSON.toJSONString(expressFreeInput));
        } catch (Exception e) {
            throw new ServiceException("生成 17FEIA 缓存键失败: " + e.getMessage());
        }
        ExpressFeeVo cached = redisCache.getCacheObject(cacheKey);
        if (cached != null) {
            return AjaxResult.success(cached);
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("destinationCode", expressFreeInput.getCountryCode());
        payload.put("weight", expressFreeInput.getWeight());
        payload.put("length", expressFreeInput.getLength());
        payload.put("width", expressFreeInput.getWidth());
        payload.put("height", expressFreeInput.getHeight());

        String body = publicRequest(payload, "/calFreight");
        Map result = JSON.parseObject(body, Map.class);
        List<Map> rows = JSON.parseArray(JSON.toJSONString(result.get("rows")), Map.class);
        List<ExpressFeeVo> items = rows.stream().map(this::toFeeItem).collect(Collectors.toList());
        ExpressFeeVo response = ExpressFeeVo.builder()
                .name(getBusiExpress().getName())
                .items(items)
                .build();
        redisCache.setCacheObject(cacheKey, response, 7200 + cn.hutool.core.util.RandomUtil.randomInt(30), TimeUnit.MINUTES);
        return AjaxResult.success(response);
    }

    @Override
    public List<PrintExpressOutput> queryInfo(PrintExpressInfoInput printExpressInfoInput) {
        throw new ServiceException("17FEIA 暂不支持面单查询");
    }

    @Override
    public List<CountryListVo> queryCountryList() {
        throw new ServiceException("17FEIA 暂不支持国家列表查询");
    }

    @Override
    public List<CountryListVo> getShippingMethod() {
        if (!shippingMethodCache.isEmpty()) {
            return shippingMethodCache.values().stream().collect(Collectors.toList());
        }
        String body = publicRequest(Collections.emptyMap(), "/products");
        Map result = JSON.parseObject(body, Map.class);
        List<Map> infos = JSON.parseArray(JSON.toJSONString(result.get("productInfos")), Map.class);
        List<CountryListVo> methods = infos.stream().map(this::toShippingMethod).collect(Collectors.toList());
        methods.forEach(item -> shippingMethodCache.put(item.getCode(), item));
        return methods;
    }

    @Override
    public OrderResultOutput createOrder(ExpressOrderInput expressOrderInput) {
        throw new ServiceException("17FEIA 暂不支持当前创建订单逻辑");
    }

    public String publicRequest(Map<String, Object> payload, String path) {
        Map<String, Object> request = new HashMap<>();
        request.put("apiName", getBusiExpress().getAuthorizationNo());
        request.put("apiToken", getBusiExpress().getAuthorizationCode());
        request.putAll(payload);
        String url = getBusiExpress().getApiUrl() + path;
        String response = cn.hutool.http.HttpUtil.post(url, JSON.toJSONString(request));
        Result result = JSON.parseObject(response, Result.class);
        if (Boolean.FALSE.equals(result.getFlag())) {
            log.error("response => {}", response);
            throw new ServiceException("请求失败!，msg=" + result.getMsg());
        }
        return response;
    }

    private CountryListVo toShippingMethod(Map row) {
        return CountryListVo.builder()
                .code(String.valueOf(row.get("productCode")))
                .cnname(String.valueOf(row.get("productName")))
                .enname(String.valueOf(row.get("productName")))
                .build();
    }

    private ExpressFeeVo toFeeItem(Map row) {
        String result = String.valueOf(row.get("calFreightResult"));
        return ExpressFeeVo.builder()
                .name(String.valueOf(row.get("productName")))
                .cost(String.valueOf(row.get("totalPrice")))
                .remark(com.ruoyi.common.utils.StringUtils.equalsIgnoreCase("success", result) ? null : String.valueOf(row.get("failReson")))
                .build();
    }

    @Data
    public static class Result {
        private Boolean flag;
        private String msg;
    }
}
