package expenses.exceptions;

import lombok.Getter;

@Getter
public class ClaimReadException extends ExpenseProcessingException {
    private final String fileName;

    public ClaimReadException(String fileName, Throwable cause) {
        super("Could not read claims: " + fileName, cause);
        this.fileName = fileName;
    }
}
