package expenses.model;

import expenses.enums.Category;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExpenseAnalysisTest {
    @Test
    void keepsCategoriesImmutableAfterConstruction() {
        var categories = new ArrayList<>(List.of(Category.MEAL));
        var analysis = ExpenseAnalysis.builder().categories(categories).build();

        categories.clear();

        assertEquals(List.of(Category.MEAL), analysis.categories());
        assertThrows(UnsupportedOperationException.class, () -> analysis.categories().clear());
    }
}
