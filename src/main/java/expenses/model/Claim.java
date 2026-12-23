package expenses.model;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;

@Builder
public record Claim(
        String id,
        String employee,
        LocalDate submittedDate,
        BigDecimal amountEur,
        String description,
        String document
) {}
