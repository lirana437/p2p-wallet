package com.liran.p2pwallet.service;

import com.liran.p2pwallet.entity.enums.Currency;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class FxService {

    private final RestClient restClient = RestClient.create();

    public BigDecimal getExchangeRate(Currency from, Currency to) {
        if (from.equals(to)) {
            return BigDecimal.ONE;
        }

        String url = String.format(
                "https://api.frankfurter.dev/v1/latest?base=%s&symbols=%s",
                from.name(),
                to.name()
        );

        FrankfurterResponse response = restClient.get()
                .uri(url)
                .retrieve()
                .body(FrankfurterResponse.class);

        if (response == null || response.rates() == null || !response.rates().containsKey(to.name())) {
            throw new RuntimeException("Failed to fetch exchange rate for " + from + " -> " + to);
        }

        return response.rates().get(to.name());
    }

    private record FrankfurterResponse(Map<String, BigDecimal> rates) {}
}
