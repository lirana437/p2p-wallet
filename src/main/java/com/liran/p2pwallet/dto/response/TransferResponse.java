package com.liran.p2pwallet.dto.response;

import com.liran.p2pwallet.entity.enums.Currency;
import com.liran.p2pwallet.entity.enums.TransferStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@NoArgsConstructor
@AllArgsConstructor
@Getter
@Builder
public class TransferResponse {
    private Long id;
    private Long sourceWalletId;
    private Long targetWalletId;
    private BigDecimal amount;
    private Currency currency;
    private BigDecimal receivedAmount;
    private Currency targetCurrency;
    private BigDecimal exchangeRate;
    private TransferStatus status;
    private LocalDateTime createdAt;

}
