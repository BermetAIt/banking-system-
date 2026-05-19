package com.banking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class TransferDto {

    @NotNull(message = "Укажите счёт-источник")
    private Long fromAccountId;

    @NotNull(message = "Укажите счёт-получатель")
    private Long toAccountId;

    @NotNull(message = "Укажите сумму перевода")
    @DecimalMin(value = "0.01", message = "Сумма должна быть больше нуля")
    private BigDecimal amount;
}
