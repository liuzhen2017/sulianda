package com.ruoyi.project.warehouse.output;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ExpressFeeVo {
    private String name;
    private String cost;
    private String unit;
    private String remark;
    private List<ExpressFeeVo> items;
}
