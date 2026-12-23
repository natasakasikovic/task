package expenses.model;

import expenses.enums.Category;
import expenses.enums.Decision;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseResult {
    private String id;
    private Category category;
    private BigDecimal amountEur;
    private Decision decision;
    private String reasoning;
}
