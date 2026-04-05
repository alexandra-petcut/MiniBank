package ro.axonsoft.eval.minibank.service;

import java.util.Set;
import org.apache.commons.validator.routines.IBANValidator;
import org.springframework.stereotype.Service;

@Service
public class IbanValidationService {

    private static final IBANValidator IBAN_VALIDATOR = IBANValidator.getInstance();

    private static final Set<String> SEPA_COUNTRIES = Set.of(
            // EU Member States (27)
            "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR",
            "DE", "GR", "HU", "IE", "IT", "LV", "LT", "LU", "MT", "NL",
            "PL", "PT", "RO", "SK", "SI", "ES", "SE",
            // EEA (3)
            "IS", "LI", "NO",
            // Other SEPA participants
            "AD", "AL", "CH", "GB", "GI", "MC", "MD", "ME", "MK", "RS", "SM", "VA"
    );

    public boolean isValidIban(String iban) {
        return iban != null && IBAN_VALIDATOR.isValid(iban.trim().toUpperCase());
    }

    public boolean isSepaCountry(String iban) {
        if (iban == null || iban.length() < 2) {
            return false;
        }
        String countryCode = iban.trim().substring(0, 2).toUpperCase();
        return SEPA_COUNTRIES.contains(countryCode);
    }
}
