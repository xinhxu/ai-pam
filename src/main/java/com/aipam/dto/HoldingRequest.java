package com.aipam.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class HoldingRequest {

    @NotBlank(message = "股票代码不能为空")
    private String symbol;

    @NotBlank(message = "股票名称不能为空")
    private String name;

    @NotBlank(message = "市场不能为空")
    private String market;  // HK / US

    @NotNull(message = "数量不能为空")
    @DecimalMin(value = "0.0001", message = "数量必须大于0")
    private BigDecimal quantity;

    @NotNull(message = "成本价不能为空")
    @DecimalMin(value = "0.0001", message = "成本价必须大于0")
    private BigDecimal costPrice;

    @NotNull(message = "买入日期不能为空")
    private LocalDate buyDate;
}
