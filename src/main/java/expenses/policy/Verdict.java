package expenses.policy;

import expenses.enums.Decision;

public record Verdict(Decision decision, String reason) {}
