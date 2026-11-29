package com.liran.p2pwallet.dto.request;

import com.liran.p2pwallet.entity.enums.Currency;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Builder
public class DepositRequest {
    @NotNull(message = "Target wallet ID is required")
    private Long targetWalletId;
    @NotNull(message = "Amount is required")
    @Positive(message = "Deposit amount must be positive")
    private BigDecimal amount;
    @NotNull(message = "Currency is required")
    private Currency currency;

}
