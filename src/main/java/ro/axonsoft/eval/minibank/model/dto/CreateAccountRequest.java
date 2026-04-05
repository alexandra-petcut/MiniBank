package ro.axonsoft.eval.minibank.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateAccountRequest {

    @NotBlank
    private String ownerName;

    @NotBlank
    private String iban;

    @NotNull
    private String currency;

    @NotNull
    private String accountType;
}
