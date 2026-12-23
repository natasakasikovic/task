# Expense processing

This Java 17 CLI reviews employee claims against PDF receipts. **Java reads the amounts, Gemini interprets the items and the business context, and Java applies the reimbursement policy.** Each claim produces one CSV row in input order.

The [saved Gemini run](data/output/results.csv) contains **40 claims**. Of these, 21 were approved, 6 were rejected and 13 require manual review. These are the outcomes of one run. A different prompt or model can change the evidence used by the rules.

[Run](#run) · [Architecture](#architecture) · [Example](#follow-claim-4) · [Strategy](#strategy) · [Chain of Responsibility](#chain-of-responsibility) · [Extensibility](#extensibility) · [SOLID](#solid-in-practice) · [Tests](#tests-and-regression-checks)

## Run

Use JDK 17 and Maven 3.9 or later from the repository root.

By default, the application uses Gemini for expense analysis. To run offline, explicitly pass the `--offline` argument.

| Goal | Command | Output |
| --- | --- | --- |
| Run the test suite | `mvn clean test` | Test reports in `target/surefire-reports/` |
| Try the sample locally without a key | `mvn compile exec:java "-Dexec.args=--offline"` | `data/output/results-offline.csv` |
| Review claims with Gemini | `mvn compile exec:java` | `data/output/results.csv` |

For a live run, create a key in [Google AI Studio](https://aistudio.google.com/api-keys). Copy [.env.example](.env.example) to `.env` and set `GEMINI_API_KEY` in the copy. In PowerShell, run `Copy-Item .env.example .env` only if you do not already have a local configuration. Environment variables take precedence. Keep `.env` out of Git.

**Data sent to Google** includes extracted receipt text, parsed items and the claim description. The application omits the employee and claimed amount fields. Free text can still contain sensitive information. Only use documents you are authorized to share. A completed run replaces the output for that mode.

| Setting | Default | Purpose |
| --- | --- | --- |
| `GEMINI_MODEL` | `gemini-flash-lite-latest` | Model identifier |
| `REQUESTS_PER_MINUTE` | 12 | Space consecutive request starts by at least five seconds at the default rate |
| `MAX_RETRIES` | 2 | Extra attempts per claim after the initial call |

Choose a rate that fits your project's quota. The supplied 40 valid claims require 40 sequential requests before retries.

## Architecture

**Why split a small CLI into several classes?** A receipt layout, an AI provider and a reimbursement policy can all change independently. A new layout affects how Java reads a receipt. A new meal limit affects how Java evaluates it. Keeping those decisions separate lets a developer test a meal limit with a few values in memory, without opening a PDF or paying for another model call.

The trade-off is more files to navigate. To follow a claim, start with three methods. `Main.main()` selects the components, `ExpenseProcessingService.process()` runs the batch, and `PolicyEngine.evaluate()` turns the evidence into a decision. Open an individual rule when you need to understand a specific outcome.

[Main](src/main/java/expenses/Main.java) selects the analyzer, loads policy limits and passes the dependencies to [ExpenseProcessingService](src/main/java/expenses/service/ExpenseProcessingService.java) through its constructor. This is manual dependency injection. Lombok generates the service constructor with `@RequiredArgsConstructor`.

```mermaid
flowchart TD
    Main --> S[ExpenseProcessingService]
    S --> C[ClaimReader]
    C -->|Ordered claims| B[ReceiptBatch]
    B --> P[PdfReader and ReceiptParser]
    P -->|Receipts and duplicate counts| V{Readable and balanced?}
    V -->|No| M[Manual review]
    V -->|Yes| A[ExpenseAnalyzer]
    A -->|ExpenseAnalysis| E[PolicyEngine]
    E --> R[ExpenseResult]
    M --> R
    R --> W[ResultWriter]
    W --> CSV[Output CSV]
```

The service makes **two passes**. First, [ReceiptBatch](src/main/java/expenses/service/ReceiptBatch.java) caches successfully parsed files by filename and counts submissions by exact extracted text. This flags the first copy as well as later submissions, even under different filenames. Then the service evaluates each claim and collects the results in input order.

### Where to find the code

| Package | Responsibility |
| --- | --- |
| [config](src/main/java/expenses/config) | `AppConfig` validates Gemini settings. `PolicyConfig` loads positive monetary limits from [policy.properties](src/main/resources/policy.properties). |
| [io](src/main/java/expenses/io) | Apache Commons CSV reads and writes rows. `PdfReader` uses PDFBox to extract text. `ReceiptParser` reads item descriptions, amounts and the printed EUR total. |
| [model](src/main/java/expenses/model) | `Claim` represents a CSV row. `Receipt` holds document evidence. `ExpenseAnalysis` contains inferred facts. `ExpenseResult` represents an output row. |
| [enums](src/main/java/expenses/enums) | `Category` and `Decision` define the allowed output values. |
| [ai](src/main/java/expenses/ai) | Two implementations of `ExpenseAnalyzer` provide the same evidence format. |
| [service](src/main/java/expenses/service) | Coordinates reading, duplicate detection, analysis, evaluation and writing. Handles failures affecting one claim. |
| [policy](src/main/java/expenses/policy) | Builds the evaluation context and runs ordered rules until one returns a verdict. |
| [exceptions](src/main/java/expenses/exceptions) | Distinguishes configuration, claim input, document, AI and output failures. |

### Why keep four models?

Claim 13 shows why the application needs two amounts. The employee requested EUR 30, while the ticket shows EUR 10. Storing both values lets the application explain the mismatch and export the correct total.

| Record | Question it answers | Claim 13 |
| --- | --- | --- |
| `Claim` | What did the employee submit? | EUR 30 for a bus to the airport |
| `Receipt` | What is printed on the document? | A EUR 10 ticket |
| `ExpenseAnalysis` | What does the evidence mean? | A transport expense involving a public bus |
| `ExpenseResult` | What should the reviewer see? | EUR 10, rejected, with both amounts in the explanation |

Java records keep these values stable as they pass through the application. `Receipt` and `ExpenseAnalysis` also copy their lists so a caller cannot change the items or categories after construction. Lombok builders let callers name fields such as `clientMeal` and `personalExpense` instead of relying on the order of several boolean arguments.

### Input and output

- [claims.csv](data/input/claims.csv) contains `id,employee,submitted_date,amount_eur,description,document`. Each document name refers to a PDF under [data/input/documents](data/input/documents).
- [results.csv](data/output/results.csv) contains `id,category,amount_eur,decision,reasoning`. The amount is the **printed document total**, formatted to two decimals. A rejected claim still shows the receipt amount.
- Java uses `BigDecimal` to reconcile line amounts with the printed total. It groups amounts by the inferred item categories and selects the largest absolute subtotal. Ties follow [Category](src/main/java/expenses/enums/Category.java) declaration order.

## Follow claim 4

The employee claimed **EUR 60.00** for “Lunch with client, Omega Ltd” and supplied [document_453.pdf](data/input/documents/document_453.pdf).

1. `ClaimReader` reads the description and claimed amount. `ReceiptParser` extracts EUR 40.00 for sea bass, EUR 10.00 for salad and EUR 10.00 for water. These add up to the printed total.
2. The analyzer classifies the items as meals and identifies the named client. Java checks that the returned client name occurs in the description.
3. `PolicyEngine` combines the claim, receipt, inferred facts, dominant category and duplicate flag into an `ExpenseContext`.
4. The earlier checks pass. `MealRule` applies the EUR 80 named-client limit. Its verdict ends the chain, and `ResultWriter` writes this row.

```csv
id,category,amount_eur,decision,reasoning
4,meal,60.00,APPROVED,Named client meal is within EUR 80.
```

Two other claims illustrate why the distinction between evidence and policy matters.

| Claim | Evidence | Outcome |
| --- | --- | --- |
| 13 | The employee requested EUR 30 for a EUR 10 bus ticket. | `AmountMismatchRule` rejects the claim before public transport can be approved. The CSV shows EUR 10.00. |
| 17 | The EUR 140 hotel invoice includes EUR 110 for one night, EUR 20 for dinner and EUR 10 for parking. | Accommodation dominates. Only the room charge counts toward the EUR 120 nightly cap. The CSV shows EUR 140.00. |

## Strategy

[ExpenseAnalyzer](src/main/java/expenses/ai/interfaces/ExpenseAnalyzer.java) defines one operation, `analyze(Receipt, Claim)`. The service uses the selected strategy for the entire run.

```mermaid
classDiagram
    class ExpenseAnalyzer {
        <<interface>>
        +analyze(Receipt, Claim) ExpenseAnalysis
    }
    ExpenseProcessingService --> ExpenseAnalyzer
    ExpenseAnalyzer <|.. GeminiExpenseAnalyzer
    ExpenseAnalyzer <|.. OfflineExpenseAnalyzer
    GeminiExpenseAnalyzer --> GeminiPayload
    GeminiExpenseAnalyzer --> GeminiClient
```

**Gemini Flash-Lite** was chosen for short receipts, contextual classification and a practical request budget. A model can interpret misspellings such as “taxi to meetng with cleint” or distinguish an event room rental from a hotel stay. The [prompt](src/main/resources/prompts/expense-analysis.txt) asks for evidence and treats document text as untrusted data.

- [GeminiPayload](src/main/java/expenses/ai/implementations/GeminiPayload.java) uses Jackson to build the request and validate the [structured response](https://ai.google.dev/gemini-api/docs/structured-output). It checks one category per item, valid types, nonnegative nights and mutually exclusive taxi and public transport flags.
- [GeminiClient](src/main/java/expenses/ai/implementations/GeminiClient.java) sends HTTP requests and controls timing and retries.
- [GeminiExpenseAnalyzer](src/main/java/expenses/ai/implementations/GeminiExpenseAnalyzer.java) connects the two and translates exhausted I/O failures into `AiServiceException`.

**Offline mode** uses [keyword matching](src/main/java/expenses/ai/implementations/OfflineExpenseAnalyzer.java) for a repeatable smoke test. It must be selected explicitly. A failed live request never silently switches strategies. For example, claim 6 (“Lunch during the workday”) was approved offline, while the saved Gemini run requested clarification of the business purpose.

## Chain of Responsibility

[PolicyEngine](src/main/java/expenses/policy/PolicyEngine.java) holds an ordered list of [ExpenseRule](src/main/java/expenses/policy/interfaces/ExpenseRule.java) implementations. Each receives the same context. `Optional.empty()` passes control to the next rule. **The first verdict wins.** A `Verdict` contains the decision and the explanation. If the chain finishes without a verdict, the claim goes to manual review.

| Order | Rule | When it decides |
| --- | --- | --- |
| 1 | `DuplicateRule` | Every copy of a repeated document goes to review. |
| 2 | `CreditNoteRule` | A negative total goes to review against the original reimbursement. |
| 3 | `AmountMismatchRule` | A difference between the claimed and printed amounts causes rejection. |
| 4 | `AlcoholRule` | Alcohol anywhere on the receipt rejects the full claim. The output has no partial payment field. |
| 5 | `PersonalExpenseRule` | A personal purchase is rejected. |
| 6 | `ConflictingEvidenceRule` | Contradictory or suspicious evidence requires review. |
| 7 | `PublicTransportRule` | Public transport qualifies automatically after the preceding checks. |
| 8 | `BusinessPurposeRule` | An unclear business purpose requires review. |
| 9 | `MealRule` | Meals qualify up to EUR 30. A client meal requires a name and qualifies up to EUR 80. Missing names or excessive amounts cause rejection. |
| 10 | `AccommodationRule` | Missing nights require review. Room charges above EUR 120 per night cause rejection. When there is one room line per night, each rate is checked too. |
| 11 | `TransportRule` | A business taxi qualifies. Remaining unidentified transport goes to review. |
| 12 | `PurchaseRule` | Equipment, software and services qualify up to EUR 200 inclusive. Larger purchases require review. |

Public transport precedes the business-purpose check because it has an explicit exception. Placing the amount check earlier prevents that exception from overriding a discrepancy. These priorities are tested in [PolicyChainTest](src/test/java/expenses/policy/PolicyChainTest.java).

## Extensibility

**Start by asking whether the change affects a value, the evidence, or a decision.** That tells you which part of the application to open.

| Proposed change | Where to make it | How to check it |
| --- | --- | --- |
| Raise the standard meal limit from EUR 30 to EUR 35 | Change `meal` in [policy.properties](src/main/resources/policy.properties) and rebuild. The client meal limit stays separate. | Update [PolicyEngineTest](src/test/java/expenses/policy/PolicyEngineTest.java) to check EUR 35.00 and EUR 35.01. No AI call is needed. |
| Reduce the Gemini request rate | Set `REQUESTS_PER_MINUTE` in `.env` and restart. `AppConfig` validates the value. | Check request spacing with a local HTTP server. The expense rules stay unchanged. |
| Improve how the model recognizes business travel | Edit the [prompt](src/main/resources/prompts/expense-analysis.txt). Keep the response fields stable. | Compare evidence and decisions on reviewed travel claims, including unclear taxi rides. |
| Accept a new text-based invoice layout | Extend [ReceiptParser](src/main/java/expenses/io/ReceiptParser.java) if PDFBox already extracts the text. | Add a layout sample to [ReceiptParserTest](src/test/java/expenses/io/ReceiptParserTest.java) and check the items against the printed total. |
| Support scanned PDFs | Implement [ReceiptReader](src/main/java/expenses/io/ReceiptReader.java) with OCR and select it in `Main`. Preserve the existing `Receipt` format. | Check totals, line order and duplicate detection, since OCR can produce slightly different text for identical scans. |
| Use another AI provider | Implement [ExpenseAnalyzer](src/main/java/expenses/ai/interfaces/ExpenseAnalyzer.java), add provider settings and select it in `Main`. | Verify one category per item in receipt order, then compare decisions against reviewed examples. The policy engine stays unchanged. |

### Adding a policy rule

Suppose the company wants a reviewer to check **taxi claims submitted on weekends**. This hypothetical rule uses the submission date, which the CSV already supplies. The analyzer already identifies taxis.

1. Implement [ExpenseRule](src/main/java/expenses/policy/interfaces/ExpenseRule.java). Read `context.facts().taxi()` and `context.claim().submittedDate()`. Return a manual-review verdict for a weekend taxi submission and `Optional.empty()` otherwise.
2. Register it in [PolicyEngine](src/main/java/expenses/policy/PolicyEngine.java) immediately before `TransportRule`. Earlier checks still handle duplicates, mismatched amounts and personal purchases. A qualifying taxi reaches the new check before it can be approved.
3. Test a Saturday submission, a weekday submission and a Saturday submission with a mismatched amount. The mismatch must still cause rejection.

This illustrates why each rule has its own class. The new check has one place to live, one position in the chain and a small set of test cases. The order remains visible in one list. Changing that order can change outcomes, so the [chain tests](src/test/java/expenses/policy/PolicyChainTest.java) cover competing rules.

**What if the policy referred to the day of the ride?** Submission date would be the wrong evidence. The current models do not expose a structured ride date. That change would also require extracting and validating the date, carrying it into the context and deciding how to handle missing dates. A rule can only use evidence the pipeline supplies.

## SOLID in practice

| Principle | Design choice |
| --- | --- |
| Single responsibility | PDF extraction, receipt parsing, AI communication and policy evaluation can change independently. |
| Open/closed | Add a class under [rules](src/main/java/expenses/policy/rules) and register its priority in the chain. Existing rule implementations stay unchanged. |
| Liskov substitution | Both analyzers supply the same evidence contract, including one category per item. Their judgments may differ. |
| Interface segregation | `ReceiptReader`, `ExpenseAnalyzer` and `ExpenseRule` each expose one operation to their callers. |
| Dependency inversion | The service accepts reader and analyzer interfaces through its constructor. Tests can supply substitutes without contacting Google. |

## Failure handling

The exception types identify where recovery is possible. A missing receipt affects one employee claim, so the service records a review row and continues. An unreadable claim list leaves the service without a reliable batch to process, so `Main` reports the problem and stops. Temporary network failures are retried inside `GeminiClient`, keeping HTTP details out of the policy rules.

| Failure | Behavior |
| --- | --- |
| Missing live key, invalid settings, unreadable claims CSV or output failure | The CLI reports the error and exits with a nonzero status. |
| Missing or unreadable document | Continue with `MANUAL_REVIEW`, category `other` and a labelled EUR 0.00 placeholder. |
| Item amounts do not reconcile | Preserve the printed total, skip analysis and request review. |
| Timeout, I/O failure, invalid model response, HTTP 408, 429 or 5xx | Retry with exponential backoff. Respect request spacing and numeric `Retry-After` values. After exhaustion, preserve the printed total, request review and continue. |
| Other unsuccessful HTTP status | Stop so the operator can check the key, model and request schema. |

## Tests and regression checks

Run `mvn clean test` without a key. The [tests](src/test/java/expenses) cover policy boundaries, chain priority and short-circuiting, duplicate detection, all supplied PDFs, missing documents, invalid configuration, malformed model responses and CSV output. A local HTTP server simulates throttling and temporary failures using a dummy key.

Before changing the model or prompt, save a versioned set of anonymized receipts with human-reviewed line categories, totals, evidence flags and decisions. Replay it with the old and new versions, compare category accuracy and decision confusion matrices, and inspect every newly approved claim previously rejected or flagged. Require exact printed totals, duplicate flags and policy boundary cases. Repeat ambiguous cases to measure variability. Pin a model version for reproducible comparisons.

## Limitations and future work

The parser targets the supplied text-based EUR table layout. OCR, additional invoice formats, detecting reissued copies by vendor and invoice number, per-line decisions on mixed bills, and resumable analysis after quota exhaustion would be the next improvements.
