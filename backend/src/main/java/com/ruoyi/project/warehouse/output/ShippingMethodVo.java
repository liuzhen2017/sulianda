package com.ruoyi.project.warehouse.output;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ShippingMethodVo {
    private String code;
    private String cnname;
    private String enname;
    private String note;
}
