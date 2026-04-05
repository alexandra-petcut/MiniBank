package ro.axonsoft.eval.minibank.model.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ErrorResponse {
    private final String status;
    private final String message;

    public static ErrorResponse rejected(String message) {
        return new ErrorResponse("REJECTED", message);
    }
}
