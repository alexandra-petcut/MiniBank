package ro.axonsoft.eval.minibank.config;

import java.math.BigDecimal;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "exchange")
public class ExchangeRateProperties {
    private Map<String, BigDecimal> rates;
}
