package ro.axonsoft.eval.minibank.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ro.axonsoft.eval.minibank.config.ExchangeRateProperties;
import ro.axonsoft.eval.minibank.model.Currency;

@Service
@RequiredArgsConstructor
public class ExchangeRateService {

    private final ExchangeRateProperties exchangeRateProperties;

    public Map<String, BigDecimal> getAllRates() {
        return exchangeRateProperties.getRates();
    }

    public BigDecimal getRate(Currency currency) {
        return exchangeRateProperties.getRates().get(currency.name());
    }

    public BigDecimal getExchangeRate(Currency source, Currency target) {
        BigDecimal sourceToRon = getRate(source);
        BigDecimal targetToRon = getRate(target);
        return sourceToRon.divide(targetToRon, 6, RoundingMode.HALF_EVEN);
    }

    public BigDecimal convert(BigDecimal amount, Currency source, Currency target) {
        BigDecimal sourceToRon = getRate(source);
        BigDecimal targetToRon = getRate(target);
        return amount.multiply(sourceToRon)
                .divide(targetToRon, 2, RoundingMode.HALF_EVEN);
    }

    public BigDecimal convertToEur(BigDecimal amount, Currency currency) {
        if (currency == Currency.EUR) {
            return amount.setScale(2, RoundingMode.HALF_EVEN);
        }
        return convert(amount, currency, Currency.EUR);
    }
}
