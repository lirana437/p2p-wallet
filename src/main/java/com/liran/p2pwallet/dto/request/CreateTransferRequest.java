package com.liran.p2pwallet.dto.request;


import com.liran.p2pwallet.entity.enums.Currency;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.math.BigDecimal;

@Builder
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class CreateTransferRequest {
    @NotNull(message = "Source wallet ID is required")
    private Long sourceWalletId;
    @NotNull(message = "Target wallet ID is required")
    private Long targetWalletId;
    @NotNull(message = "Amount is required")
    @Positive(message = "Transfer amount must be positive")
    private BigDecimal amount;
    @NotNull(message = "Currency is required")
    private Currency currency;
}
