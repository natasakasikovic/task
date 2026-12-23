package expenses.io;

import expenses.exceptions.DocumentReadException;
import expenses.model.Receipt;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ReceiptParserTest {
    private final ReceiptParser parser = new ReceiptParser();

    @Test
    void preservesWrappedDescriptionsAndReadsCreditNotes() {
        var receipt = parser.parse("""
                Credit note
                Refund: software 1 -12,50 -12,50
                annual plan
                TOTAL -12,50 EUR
                """, "refund.pdf");

        assertTrue(receipt.reconciles());
        assertEquals(new Receipt.Item("Refund: software annual plan", new BigDecimal("-12.50")),
                receipt.items().get(0));
    }

    @Test
    void flagsInconsistentTotals() {
        var receipt = parser.parse("Lunch 1 10.00 10.00\nTOTAL 15.00 EUR", "meal.pdf");
        assertFalse(receipt.reconciles());
    }

    @Test
    void reportsFilenameWhenTotalIsMissing() {
        var error = assertThrows(DocumentReadException.class, () -> parser.parse("Lunch", "meal.pdf"));
        assertEquals("meal.pdf", error.getDocumentName());
    }
}
