package expenses.service;

import expenses.model.Claim;
import expenses.model.Receipt;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ReceiptBatchTest {
    @Test
    void readsEachFileOnceAndCountsAllCopiesByContent() {
        var first = Claim.builder().document("a.pdf").build();
        var second = Claim.builder().document("b.pdf").build();
        var reads = new AtomicInteger();

        var batch = new ReceiptBatch(List.of(first, first, second), Path.of("documents"), (dir, name) -> {
            reads.incrementAndGet();
            return new Receipt("same receipt", BigDecimal.TEN, List.of());
        });

        assertEquals(2, reads.get());
        assertTrue(batch.isDuplicate(batch.find(first).orElseThrow()));
        assertTrue(batch.isDuplicate(batch.find(second).orElseThrow()));
    }
}
