package expenses.exceptions;

import lombok.Getter;

@Getter
public class AiServiceException extends ExpenseProcessingException {
    private final String claimId;

    public AiServiceException(String claimId, Throwable cause) {
        super("AI analysis failed for claim: " + claimId, cause);
        this.claimId = claimId;
    }
}
