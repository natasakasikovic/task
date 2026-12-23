package expenses.exceptions;

import lombok.Getter;

@Getter
public class DocumentReadException extends ExpenseProcessingException {
    private final String documentName;

    public DocumentReadException(String documentName, Throwable cause) {
        super("Could not read document: " + documentName, cause);
        this.documentName = documentName;
    }
}
