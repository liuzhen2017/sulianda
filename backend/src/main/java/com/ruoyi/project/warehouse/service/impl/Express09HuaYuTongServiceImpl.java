package com.ruoyi.project.warehouse.service.impl;

import cn.hutool.core.map.MapUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import com.alibaba.druid.support.json.JSONUtils;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.annotation.JSONField;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.framework.redis.RedisCache;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.project.warehouse.domain.BusiExpress;
import com.ruoyi.project.warehouse.input.ExpressOrderInput;
import com.ruoyi.project.warehouse.input.GetExpressFreeInput;
import com.ruoyi.project.warehouse.input.PrintExpressInfoInput;
import com.ruoyi.project.warehouse.output.CountryListVo;
import com.ruoyi.project.warehouse.output.ExpressFeeVo;
import com.ruoyi.project.warehouse.output.ExpressFreeDetails;
import com.ruoyi.project.warehouse.output.OrderResultOutput;
import com.ruoyi.project.warehouse.output.PrintExpressOutput;
import com.ruoyi.project.warehouse.output.ShippingMethodVo;
import com.ruoyi.project.warehouse.service.ExpressServiceBaseService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@Slf4j
public class Express09HuaYuTongServiceImpl extends ExpressServiceBaseService {

    @Autowired
    private RedisCache redisCache;

    @Override
    public AjaxResult queryExpressFree(GetExpressFreeInput expressFreeInput) {
        String cacheKey = buildFeeCacheKey(expressFreeInput);
        ExpressFeeVo cached = redisCache.getCacheObject(cacheKey);
        if (cached != null) {
            return AjaxResult.success(cached);
        }

        Map<String, Object> params = new HashMap<>();
        params.put("country_code", expressFreeInput.getCountryCode());
        params.put("weight", expressFreeInput.getWeight());
        params.put("shipping_method", expressFreeInput.getShippingMethod());
        params.put("post_code", expressFreeInput.getPostCode());
        params.put("location", expressFreeInput.getLocation());
        params.put("cargo_type", org.apache.commons.lang3.StringUtils.equalsIgnoreCase("D", expressFreeInput.getCargoType()) ? "D" : "W");
        params.put("extra_service", expressFreeInput.getExtraService());
        params.put("cargo_volume", MapUtil.ofEntries(
                Pair.of("weight", expressFreeInput.getWeight()),
                Pair.of("length", expressFreeInput.getLength()),
                Pair.of("width", expressFreeInput.getWidth()),
                Pair.of("height", expressFreeInput.getHeight())
        ));

        String body = publicRequest(getBusiExpress(), params, "feetrail");
        List<ExpressFreeDetails> details = JSON.parseArray(body, ExpressFreeDetails.class);
        List<ExpressFeeVo> items = details.stream().map(this::toFeeItem).collect(Collectors.toList());
        ExpressFeeVo response = ExpressFeeVo.builder()
                .name(getBusiExpress().getName())
                .items(items)
                .build();
        redisCache.setCacheObject(cacheKey, response, 7200 + cn.hutool.core.util.RandomUtil.randomInt(30), TimeUnit.MINUTES);
        return AjaxResult.success(response);
    }

    @Override
    public List<PrintExpressOutput> queryInfo(PrintExpressInfoInput printExpressInfoInput) {
        String body = publicRequest(getBusiExpress(), printExpressInfoInput.changePrint05(), "getnewlabel");
        return JSONUtil.toList(body, PrintExpressOutput.class);
    }

    @Override
    public List<CountryListVo> queryCountryList() {
        String body = publicRequest(getBusiExpress(), null, "getcountry");
        List<?> rows = JSONObject.parseObject(body, new ArrayList<>().getClass());
        List<CountryListVo> result = new ArrayList<>();
        for (Object row : rows) {
            result.add(JSONObject.parseObject(JSONObject.toJSONString(row), CountryListVo.class));
        }
        return result;
    }

    @Override
    public List<CountryListVo> getShippingMethod() {
        String body = publicRequest(getBusiExpress(), null, "getshippingmethod");
        List<ShippingMethodVo> rows = JSON.parseArray(body, ShippingMethodVo.class);
        return rows.stream().map(item -> CountryListVo.builder()
                .code(item.getCode())
                .cnname(item.getCnname())
                .enname(item.getEnname())
                .note(item.getNote())
                .build()).collect(Collectors.toList());
    }

    @Override
    public OrderResultOutput createOrder(ExpressOrderInput expressOrderInput) {
        String body = publicRequest(getBusiExpress(), expressOrderInput, "createorder");
        return JSONObject.parseObject(body, OrderResultOutput.class);
    }

    public String publicRequest(BusiExpress busiExpress, Object payload, String serviceMethod) {
        Map<String, Object> query = new HashMap<>();
        query.put("appToken", busiExpress.getAuthorizationNo());
        query.put("appKey", busiExpress.getAuthorizationCode());
        query.put("serviceMethod", serviceMethod);
        query.put("paramsJson", JSONObject.toJSONString(payload));
        log.info("====request info ={}=======", JSONObject.toJSONString(query));
        String responseBody = HttpUtil.get(busiExpress.getApiUrl(), query);
        log.info("====response info ={}=======", responseBody);
        Result result = JSONObject.parseObject(responseBody, Result.class);
        if ("0".equals(result.getSuccess())) {
            throw new ServiceException("请求失败!,msg=" + result.getCnmessage());
        }
        if ("createorder".equals(serviceMethod)) {
            JSONObject data = JSONObject.parseObject(result.getData());
            result.setData(JSONUtils.toJSONString(data));
        }
        return result.getData();
    }

    private String buildFeeCacheKey(GetExpressFreeInput expressFreeInput) {
        try {
            return "express:fee:huayutong:" + getBusiExpress().getId() + ":" + com.ruoyi.common.utils.sign.Md5Utils.to_MD5(JSON.toJSONString(expressFreeInput));
        } catch (Exception e) {
            throw new ServiceException("生成华羽通缓存键失败: " + e.getMessage());
        }
    }

    private ExpressFeeVo toFeeItem(ExpressFreeDetails details) {
        return ExpressFeeVo.builder()
                .name(details.getServiceCnName())
                .cost(details.getTotalFee())
                .remark(details.getRemark())
                .build();
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Result {
        private String success;
        private String cnmessage;
        private String enmessage;
        private String data;
        @JSONField(name = "order_id")
        private String orderId;
    }
}
