package com.banking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class DepositDto {

    @NotNull(message = "Укажите счёт для пополнения")
    private Long accountId;

    @NotNull(message = "Укажите сумму пополнения")
    @DecimalMin(value = "0.01", message = "Сумма должна быть больше нуля")
    private BigDecimal amount;
}
