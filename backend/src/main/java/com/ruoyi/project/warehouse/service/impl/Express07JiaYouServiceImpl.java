package com.ruoyi.project.warehouse.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.sign.Md5Utils;
import com.ruoyi.framework.redis.RedisCache;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.project.warehouse.domain.BusiExpress;
import com.ruoyi.project.warehouse.input.ExpressOrderInput;
import com.ruoyi.project.warehouse.input.GetExpressFreeInput;
import com.ruoyi.project.warehouse.input.PrintExpressInfoInput;
import com.ruoyi.project.warehouse.output.CountryListVo;
import com.ruoyi.project.warehouse.output.ExpressFeeVo;
import com.ruoyi.project.warehouse.output.PrintExpressOutput;
import com.ruoyi.project.warehouse.service.ExpressServiceBaseService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@Slf4j
public class Express07JiaYouServiceImpl extends ExpressServiceBaseService {

    @Autowired
    private RedisCache redisCache;

    private final Map<String, CountryListVo> shippingMethodCache = new ConcurrentHashMap<>();

    @Override
    public AjaxResult queryExpressFree(GetExpressFreeInput expressFreeInput) {
        String cacheKey = buildFeeCacheKey(expressFreeInput);
        ExpressFeeVo cached = redisCache.getCacheObject(cacheKey);
        if (cached != null) {
            return AjaxResult.success(cached);
        }

        String remark = StringUtils.EMPTY;
        List<String> channelCodes = StringUtils.isBlank(expressFreeInput.getShippingMethod())
                ? Collections.emptyList()
                : Collections.singletonList(expressFreeInput.getShippingMethod());
        Map<String, Object> payload = MapUtil.ofEntries(
                Pair.of("iso2", expressFreeInput.getCountryCode()),
                Pair.of("channelCode", channelCodes),
                Pair.of("weight", expressFreeInput.getWeight()),
                Pair.of("length", expressFreeInput.getLength()),
                Pair.of("width", expressFreeInput.getWidth()),
                Pair.of("height", expressFreeInput.getHeight()),
                Pair.of("postCode", expressFreeInput.getPostCode())
        );

        if (channelCodes.isEmpty()
                || StringUtils.isBlank(expressFreeInput.getHeight())
                || StringUtils.isBlank(expressFreeInput.getWeight())
                || StringUtils.isBlank(expressFreeInput.getPostCode())
                || StringUtils.isBlank(expressFreeInput.getCountryCode())) {
            remark = "参数:(渠道代码、高(cm)、重量(kg)、邮编、国家编码)为必填项";
        }

        String url = String.format("%s/outerApi/costCal", getBusiExpress().getApiUrl());
        Result result = publicRequest(getBusiExpress(), payload, url);
        List<Map<String, Object>> rows = JSON.parseArray(result.getData(), Map.class);

        ExpressFeeVo response;
        if (rows == null || rows.isEmpty()) {
            response = ExpressFeeVo.builder()
                    .name(getBusiExpress().getName())
                    .remark("msg:" + result.getMessage() + "," + remark)
                    .items(null)
                    .build();
        } else {
            getShippingMethod();
            List<ExpressFeeVo> items = rows.stream().map(this::toJiaYouFeeItem).collect(Collectors.toList());
            response = ExpressFeeVo.builder()
                    .name(getBusiExpress().getName())
                    .remark("msg:" + result.getMessage() + "," + remark)
                    .items(items)
                    .build();
        }

        redisCache.setCacheObject(cacheKey, response, 7200 + cn.hutool.core.util.RandomUtil.randomInt(30), TimeUnit.MINUTES);
        return AjaxResult.success(response);
    }

    @Override
    public List<PrintExpressOutput> queryInfo(PrintExpressInfoInput printExpressInfoInput) {
        throw new ServiceException("佳邮物流暂不支持面单查询");
    }

    @Override
    public List<CountryListVo> queryCountryList() {
        throw new ServiceException("佳邮物流暂不支持国家列表查询");
    }

    @Override
    public List<CountryListVo> getShippingMethod() {
        if (!shippingMethodCache.isEmpty()) {
            return new ArrayList<>(shippingMethodCache.values());
        }

        String url = String.format("%s/api/orderNew/getChannelList", getBusiExpress().getApiUrl());
        Result result = publicRequest(getBusiExpress(), null, url);
        List<Map<String, Object>> rows = JSON.parseArray(result.getData(), Map.class);
        List<CountryListVo> methods = rows.stream().map(row -> toJiaYouMethod((Map<String, Object>) row)).collect(Collectors.toList());
        methods.forEach(item -> shippingMethodCache.put(item.getCode(), item));
        return methods;
    }

    @Override
    public com.ruoyi.project.warehouse.output.OrderResultOutput createOrder(ExpressOrderInput expressOrderInput) {
        throw new ServiceException("佳邮物流暂不支持当前创建订单逻辑");
    }

    private Result publicRequest(BusiExpress busiExpress, Object payload, String url) {
        Map<String, String> headers = new java.util.HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("code", busiExpress.getAuthorizationNo());
        headers.put("apiKey", busiExpress.getAuthorizationCode());
        headers.put("timestamp", LocalDateTimeUtil.formatNormal(LocalDateTime.now()));
        try {
            headers.put("sign", Md5Utils.to_MD5(busiExpress.getAuthorizationNo() + busiExpress.getAuthorizationCode()).toLowerCase());
        } catch (Exception e) {
            throw new ServiceException("生成佳邮签名失败: " + e.getMessage());
        }
        log.info("====request info ={}=======", JSON.toJSONString(payload));
        String body;
        try {
            try (HttpResponse response = HttpUtil.createPost(url)
                    .addHeaders(headers)
                    .body(JSON.toJSONString(payload))
                    .execute()) {
                body = response.body();
            }
        } catch (Exception e) {
            log.error("{} 请求API接口[{}]出错", busiExpress.getName(), url, e);
            throw new ServiceException("请求失败，" + e.getMessage());
        }
        log.info("====response info ={}=======", JSON.toJSONString(body));
        Result result = JSON.parseObject(body, Result.class);
        if (result.getCode() != null && result.getCode().intValue() == 0) {
            throw new ServiceException("请求失败，" + result.getMessage());
        }
        return result;
    }

    private String buildFeeCacheKey(GetExpressFreeInput expressFreeInput) {
        try {
            return "express:fee:jiayou:" + getBusiExpress().getId() + ":" + Md5Utils.to_MD5(JSON.toJSONString(expressFreeInput));
        } catch (Exception e) {
            throw new ServiceException("生成佳邮缓存键失败: " + e.getMessage());
        }
    }

    private ExpressFeeVo toJiaYouFeeItem(Map<String, Object> row) {
        String channelCode = Objects.toString(row.get("channelCode"), null);
        CountryListVo shippingMethod = shippingMethodCache.get(channelCode);
        return ExpressFeeVo.builder()
                .name(shippingMethod == null ? channelCode : shippingMethod.getCnname())
                .cost(Objects.toString(row.get("totalFee"), null))
                .unit(Objects.toString(row.get("currencyCode"), null))
                .remark(Objects.toString(row.get("errMsg"), null))
                .build();
    }

    private CountryListVo toJiaYouMethod(Map<String, Object> row) {
        return CountryListVo.builder()
                .code(Objects.toString(row.get("code"), null))
                .cnname(Objects.toString(row.get("name"), null))
                .enname(Objects.toString(row.get("nameEn"), null))
                .build();
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Result {
        private Integer code;
        private String message;
        private String data;
    }
}
