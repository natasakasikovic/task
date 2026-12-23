package expenses.exceptions;

import lombok.Getter;

@Getter
public class ResultWriteException extends ExpenseProcessingException {
    private final String fileName;

    public ResultWriteException(String fileName, Throwable cause) {
        super("Could not write results: " + fileName, cause);
        this.fileName = fileName;
    }
}
