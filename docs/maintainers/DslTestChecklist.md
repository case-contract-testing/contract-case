# User-facing DSL test checklist

This tracks which [spec cases](./DslTestSpec.md) each wrapper passes. A
wrapper has full feature parity when every row in its column is ✅ (or N/A,
with an accepted reason).

Update this file in the same pull request as any change to a wrapper's tests,
to a wrapper's public API, or to the spec.

**Legend**

| Mark | Meaning                                                                                                      |
| ---- | ------------------------------------------------------------------------------------------------------------ |
| ✅   | passes as the spec describes                                                                                 |
| ⚠️   | a test exists, but it differs from the spec (see the note)                                                   |
| ❌   | no test                                                                                                      |
| 🚫   | can't be tested until the wrapper gains a feature (see [parity gaps](#parity-gaps-in-the-wrappers))          |
| N/A  | the mechanism doesn't exist in this language's idiom. The note must say how the behaviour is covered instead |

Paths are relative to each wrapper's test root:

- **jest**: `packages/contract-case-dsl-js-jest/src/`
- **vitest**: `packages/contract-case-dsl-js-vitest/src/`
- **java**: `packages/dsl-java/src/test/java/io/contract_testing/contractcase/`

**Adding a language:** add a column to every table, with every row ❌, at the
start of [milestone 1](./DslTestSpec.md#implementing-a-new-language-wrapper).

_Last audited: 2026-12-11. Statuses assume the parity-test pull requests #1547–#1553 are merged. On 2026-12-18 the cases were regrouped and renumbered. Each status was carried over from the case it came from, and the tests were not run again. Test names still carry the old IDs._

## Summary

<!-- Recount with: the script at the bottom of this file -->

| Group      | Cases   | jest ✅ | vitest ✅ | java ✅ |
| ---------- | ------- | ------- | --------- | ------- |
| CORE-CFG   | 9       | 6       | 6         | 9       |
| CORE-PLG   | 5       | 3       | 3         | 2       |
| CORE-FILE  | 9       | 7       | 7         | 6       |
| CORE-STATE | 18      | 5       | 5         | 5       |
| CORE-RPT   | 13      | 4       | 4         | 11      |
| BRK        | 7       | 2       | 2         | 2       |
| FN-CD      | 13      | 7       | 7         | 8       |
| FN-ID      | 12      | 9       | 9         | 10      |
| FN-IV      | 3       | 2       | 2         | 2       |
| FN-CV      | 1       | 1       | 1         | 1       |
| HTTP-CD    | 15      | 9       | 9         | 11      |
| HTTP-SD    | 17      | 12      | 12        | 12      |
| HTTP-SV    | 2       | 1       | 1         | 1       |
| HTTP-CV    | 1       | 1       | 1         | 1       |
| **Total**  | **125** | **69**  | **69**    | **81**  |

## Parity gaps in the wrappers

These are features that one wrapper exposes and another doesn't. Each one is
a bug in the wrapper that lacks the feature (or, for an extra, in the wrapper
that has it). Fix these first: tests can't reach parity until the APIs do.

| #   | Gap                                                                                                                                                                                                                                                                                  | Missing from                                                                                  | Blocks                                                      |
| --- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------------------------- | ----------------------------------------------------------- |
| G1  | `referenceMatch`                                                                                                                                                                                                                                                                     | JS (jest, vitest)                                                                             | HTTP-CD-02                                                  |
| G2  | naming a function invocation. Java's `…WithNamedArguments` interactions take an `invocationName` (and a positional argument list). JS's function interactions accept neither an `invocationName` nor a success `responseName` (the `FunctionExecutionExample` type)                  | JS                                                                                            | FN-CD-09, FN-CD-10, FN-ID-03, FN-ID-06, FN-ID-07            |
| G3  | function matchers (`functionArguments`, `functionNamedArguments`, `functionReturnValue`, `functionThrownError`)                                                                                                                                                                      | JS                                                                                            | – (only reachable through the function interactions)        |
| G4  | a custom printer for the **definer**. JS's `ContractCaseDefiner` always uses `defaultPrinter`, though its verifier takes a printer                                                                                                                                                   | JS                                                                                            | CORE-RPT-01, CORE-RPT-03, CORE-RPT-05                       |
| G5  | the result of `closePreparedVerification`. JS returns `void`; Java returns `VerificationResult`                                                                                                                                                                                      | JS                                                                                            | CORE-CFG-08, CORE-CFG-09                                    |
| G6  | `stringStateVariable` (a state variable that resolves to a string)                                                                                                                                                                                                                   | Java has no equivalent. Either add it to Java and `case-definition-dsl`, or remove it from JS | –                                                           |
| G7  | `mockConfig` values: JS accepts any value, Java only `Map<String, String>`. The proto has `map<string, string>`, so JS non-string values can't reach the core intact                                                                                                                 | Decide in the proto; align JS                                                                 | CORE-CFG-06                                                 |
| G8  | `ContractCaseCoreError` can't be triggered on purpose in any language                                                                                                                                                                                                                | all (needs a connector test hook)                                                             | the feature inventory row                                   |
| G9  | `namedMatch` around an HTTP request. `willSendHttpRequest` and `willReceiveHttpRequest` pass the request through `httpRequestMatcher`, which overwrites the matcher type, and the core then rejects the contract                                                                     | JS                                                                                            | HTTP-CD-01                                                  |
| G10 | a `null` return value. Java's function builders reject a plain `null` (lombok non-null), so tests pass Jackson's `NullNode`                                                                                                                                                          | Java                                                                                          | FN-CD-01, FN-ID-01, CORE-FILE-02, CORE-FILE-03              |
| G11 | `inState` variables. JS matches each variable by type; Java's `InStateWithVariables` writes literals, so a provider returning a different value fails. Java tests wrap each one in `ShapedLike`                                                                                      | decide in `case-definition-dsl`; align both                                                   | HTTP-CD-07…10, HTTP-SD-07…10                                |
| G12 | the user-facing stack trace. JS spells it `userFacingStacktrace`, and the expectations-not-met error from a failing trigger doesn't carry it (`mapSuccessTrigger` rethrows a plain `Error`)                                                                                          | JS                                                                                            | CORE-RPT-06, CORE-RPT-08, CORE-RPT-10                       |
| G13 | trigger and `testResponse` failures. JS sends `BoundaryFailure(kind=e.name)`, which becomes a configuration error (`UNDOCUMENTED`); Java sends `CASE_VERIFY_RETURN_ERROR`, which becomes expectations not met. A JS trigger that throws synchronously also skips `testErrorResponse` | JS                                                                                            | CORE-RPT-07, CORE-RPT-09                                    |
| G14 | a trigger without a test response. Both wrappers throw `INVALID_CONFIG` before the core can report `MISSING_TEST_FUNCTION`                                                                                                                                                           | decide the code; align all                                                                    | CORE-RPT-13                                                 |
| G15 | `availableContractDescriptions()` always throws in Java: parsing the result isn't implemented (`ConnectorResultMapper.mapListAvailableContracts`)                                                                                                                                    | Java                                                                                          | CORE-FILE-08                                                |
| G16 | `changeLogLevel` produces no log calls at all. Probably `foldIntoContext` (`case-plugin-base/src/context/context.ts`) doesn't rebuild the logger                                                                                                                                     | core                                                                                          | CORE-RPT-05                                                 |
| G17 | the test plugin has no interaction type, so core cases use function and HTTP interactions as stand-ins                                                                                                                                                                               | the fixture (`@contract-case/test-plugin-fixture`)                                            | the independence of the core suite. No case is blocked      |
| G18 | consumer and provider names differ between languages. Java prefixes its names with `Java`                                                                                                                                                                                            | Java                                                                                          | [the same contracts](#the-same-contracts-in-every-language) |

---

## Core suite

### CORE-CFG: configuration and lifecycle

| ID          | jest | vitest | java | Where / notes                                                                                                                                                                      |
| ----------- | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CORE-CFG-01 | ✅   | ✅     | ✅   | jest/vitest: `index.no.interactions.define.spec.ts`. java: `test/NoInteractionsDefineTest`                                                                                         |
| CORE-CFG-02 | ✅   | ✅     | ✅   | checked in the HTTP client suite today: jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` (java: the `endRecord()` check in `@AfterAll`) |
| CORE-CFG-03 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`                                                                             |
| CORE-CFG-04 | ✅   | ✅     | ✅   | java: `FunctionCallerVerificationEmptyConfigTest`                                                                                                                                  |
| CORE-CFG-05 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `BrokenFunctionCallerVerificationTest`                                                                                         |
| CORE-CFG-06 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/config/HttpConfigTest`                                                                                                |
| CORE-CFG-07 | ❌   | ❌     | ✅   | JS was written against the old spec (`NO_INTERACTIONS_DEFINED`), which the core ignores. java: `ContractLocationConfigTest`                                                        |
| CORE-CFG-08 | 🚫   | 🚫     | ✅   | G5. java: `BrokenFunctionCallerVerificationTest`                                                                                                                                   |
| CORE-CFG-09 | 🚫   | 🚫     | ✅   | G5. java: `FunctionCallerVerificationTest`                                                                                                                                         |

### CORE-PLG: loading plugins

The packaging-style cases are tested at the connector (`BoundaryPluginLoader.spec.ts`), but not through any wrapper.

| ID          | jest | vitest | java | Where / notes                                                                  |
| ----------- | ---- | ------ | ---- | ------------------------------------------------------------------------------ |
| CORE-PLG-01 | ✅   | ✅     | ✅   | jest/vitest: `index.plugin.define.spec.ts`. java: `test/plugin/PluginLoadTest` |
| CORE-PLG-02 | ✅   | ✅     | ❌   | jest/vitest: `index.plugin.spec.verify.ts`                                     |
| CORE-PLG-03 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `PluginLoadTest`             |
| CORE-PLG-04 | ❌   | ❌     | ❌   | new case                                                                       |
| CORE-PLG-05 | ❌   | ❌     | ❌   | new case                                                                       |

### CORE-FILE: contract files

| ID           | jest | vitest | java | Where / notes                                                                                                                                                                              |
| ------------ | ---- | ------ | ---- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| CORE-FILE-01 | ❌   | ❌     | ❌   | new case                                                                                                                                                                                   |
| CORE-FILE-02 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/function/WriteMainOnlyTest` (`NullNode`, G10)                                                                                      |
| CORE-FILE-03 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/function/WriteHashOnlyTest` (`NullNode`, G10)                                                                                      |
| CORE-FILE-04 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/httpclient/RewriteFailureTest`                                                                                                     |
| CORE-FILE-05 | ⚠️   | ⚠️     | ⚠️   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/ContractLocationConfigTest`. written to check the content of the file on disk; the spec now reads the contract back instead |
| CORE-FILE-06 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/ContractLocationConfigTest`                                                                                                 |
| CORE-FILE-07 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/ContractLocationConfigTest`                                                                                                 |
| CORE-FILE-08 | ✅   | ✅     | 🚫   | G15. jest/vitest: `index.verifier.spec.verify.ts`                                                                                                                                          |
| CORE-FILE-09 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `test/verifierfixture/VerifierFeaturesTest`                                                                                            |

### CORE-STATE: state handlers

Only the many-state cases and the missing-handler errors have real tests. The rest need the recording state handler, which no wrapper has yet.

| ID            | jest | vitest | java | Where / notes                                                                                                                                                                                        |
| ------------- | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CORE-STATE-01 | ❌   | ❌     | ❌   | new case                                                                                                                                                                                             |
| CORE-STATE-02 | ❌   | ❌     | ❌   | new case                                                                                                                                                                                             |
| CORE-STATE-03 | ❌   | ❌     | ❌   | new case                                                                                                                                                                                             |
| CORE-STATE-04 | ❌   | ❌     | ❌   | new case                                                                                                                                                                                             |
| CORE-STATE-05 | ❌   | ❌     | ❌   | new case                                                                                                                                                                                             |
| CORE-STATE-06 | ⚠️   | ⚠️     | ⚠️   | no recording handler. Passes only as a side effect of the HTTP-SD tests                                                                                                                              |
| CORE-STATE-07 | ❌   | ❌     | ❌   | new case                                                                                                                                                                                             |
| CORE-STATE-08 | ⚠️   | ⚠️     | ⚠️   | no recording handler. Passes only as a side effect of: jest/vitest: `index.http.client.base.spec.verify.ts` (uses `ContractVerifier` directly). java: `HttpClientContractBaseConfigVerificationTest` |
| CORE-STATE-09 | ⚠️   | ⚠️     | ⚠️   | no recording handler. Passes only as a side effect of the HTTP-SV-01 and FN-IV-01 tests                                                                                                              |
| CORE-STATE-10 | ❌   | ❌     | ❌   | new case                                                                                                                                                                                             |
| CORE-STATE-11 | ❌   | ❌     | ❌   | new case                                                                                                                                                                                             |
| CORE-STATE-12 | ✅   | ✅     | ✅   | jest/vitest: `index.repeated.state.define.spec.ts`. java: `test/function/RepeatStateCallerTest`                                                                                                      |
| CORE-STATE-13 | ✅   | ✅     | ✅   | jest/vitest: `index.repeated.state.spec.verify.ts`. java: `RepeatStateCallerVerificationTest`                                                                                                        |
| CORE-STATE-14 | ✅   | ✅     | ✅   | jest/vitest: `index.repeated.state.spec.verify.ts`. java: `RepeatStateCallerPrepareVerificationTest`                                                                                                 |
| CORE-STATE-15 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/errors/MissingConfigurationErrorsTest`                                                                                                       |
| CORE-STATE-16 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `BrokenFunctionCallerVerificationTest`                                                                                                           |
| CORE-STATE-17 | ❌   | ❌     | ❌   | new case                                                                                                                                                                                             |
| CORE-STATE-18 | N/A  | N/A    | ❌   | new case. JS: an object literal can't hold the same state twice. java: the builders throw `INVALID_CONFIG`, but nothing tests it                                                                     |

### CORE-RPT: reporting

| ID          | jest | vitest | java | Where / notes                                                                                                |
| ----------- | ---- | ------ | ---- | ------------------------------------------------------------------------------------------------------------ |
| CORE-RPT-01 | 🚫   | 🚫     | ✅   | G4. java: `test/logging/DefinerLoggingTest`                                                                  |
| CORE-RPT-02 | ✅   | ✅     | ✅   | jest/vitest: `index.logging.spec.ts`. java: `test/logging/VerifierLoggingTest`                               |
| CORE-RPT-03 | 🚫   | 🚫     | ✅   | G4. java: `DefinerLoggingTest`                                                                               |
| CORE-RPT-04 | ✅   | ✅     | ✅   | jest/vitest: `index.logging.spec.ts`. java: `test/logging/VerifierLoggingTest`                               |
| CORE-RPT-05 | 🚫   | 🚫     | 🚫   | G4 (JS), G16 (all)                                                                                           |
| CORE-RPT-06 | ⚠️   | ⚠️     | ✅   | G12: no user-facing stack trace. jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest` |
| CORE-RPT-07 | ❌   | ❌     | ✅   | G13. java: `test/FailingExampleTest`                                                                         |
| CORE-RPT-08 | ⚠️   | ⚠️     | ✅   | G12: no user-facing stack trace. jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest` |
| CORE-RPT-09 | ❌   | ❌     | ✅   | G13. java: `test/FailingExampleTest`                                                                         |
| CORE-RPT-10 | ⚠️   | ⚠️     | ✅   | G12: no user-facing stack trace. jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest` |
| CORE-RPT-11 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest`                                  |
| CORE-RPT-12 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/errors/MissingConfigurationErrorsTest`               |
| CORE-RPT-13 | ❌   | ❌     | ❌   | G14                                                                                                          |

## Broker suite

### BRK: broker

The fake broker doesn't exist yet.

| ID     | jest | vitest | java | Where / notes                                                                                                                            |
| ------ | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| BRK-01 | ⚠️   | ❌     | ❌   | jest publishes to the real broker in CI (`publish` defaults to `ONLY_IN_CI`), but nothing asserts what was sent                          |
| BRK-02 | ❌   | ❌     | ❌   |                                                                                                                                          |
| BRK-03 | ❌   | ❌     | ❌   |                                                                                                                                          |
| BRK-04 | ❌   | ❌     | ❌   | jest's `test:verify` downloads contracts with `script/download-contracts.sh`, not through ContractCase                                   |
| BRK-05 | ❌   | ❌     | ❌   |                                                                                                                                          |
| BRK-06 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/PublishConfigTest`, in a child JVM so CI's broker variables can't leak in |
| BRK-07 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/PublishConfigTest`, in a child JVM so CI's broker variables can't leak in |

## Function plugin suite

### FN-CD: function caller definition

| ID       | jest | vitest | java | Where / notes                                                                                                                       |
| -------- | ---- | ------ | ---- | ----------------------------------------------------------------------------------------------------------------------------------- |
| FN-CD-01 | ✅   | ✅     | ⚠️   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest`. java returns `NullNode` (G10) |
| FN-CD-02 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest`                                |
| FN-CD-03 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest`                                |
| FN-CD-04 | ❌   | ❌     | ❌   | not yet written with the `responseName` the spec now gives it                                                                       |
| FN-CD-05 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest`                                |
| FN-CD-06 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest`                                |
| FN-CD-07 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest`                                |
| FN-CD-08 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest`                                |
| FN-CD-09 | 🚫   | 🚫     | ✅   | G2. java: `FunctionCallerExampleTest`                                                                                               |
| FN-CD-10 | 🚫   | 🚫     | ✅   | G2. java: `FunctionCallerExampleTest`                                                                                               |
| FN-CD-11 | ❌   | ❌     | ❌   | new case                                                                                                                            |
| FN-CD-12 | ❌   | ❌     | ❌   | new case                                                                                                                            |
| FN-CD-13 | ❌   | ❌     | ❌   | new case                                                                                                                            |

### FN-ID: function implementer definition

| ID       | jest | vitest | java | Where / notes                                                                                                                                 |
| -------- | ---- | ------ | ---- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| FN-ID-01 | ✅   | ✅     | ⚠️   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`. java returns `NullNode` (G10) |
| FN-ID-02 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`                                |
| FN-ID-03 | 🚫   | 🚫     | ✅   | G2. java uses `WillReceiveNamedArgumentsToFunctionCall` with `invocationName("page message")`                                                 |
| FN-ID-04 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`                                |
| FN-ID-05 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`                                |
| FN-ID-06 | 🚫   | 🚫     | ✅   | G2                                                                                                                                            |
| FN-ID-07 | 🚫   | 🚫     | ✅   | G2                                                                                                                                            |
| FN-ID-08 | ✅   | ✅     | ⚠️   | jest/vitest: arities 0–3. java: arities 0–7; the spec now stops at 3, and the rest become a wrapper-specific test                             |
| FN-ID-09 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`                                        |
| FN-ID-10 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`                                        |
| FN-ID-11 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`                                        |
| FN-ID-12 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/errors/MissingConfigurationErrorsTest`                                                |

### FN-IV: verifying as the function implementer

| ID       | jest | vitest | java | Where / notes                                                                                                             |
| -------- | ---- | ------ | ---- | ------------------------------------------------------------------------------------------------------------------------- |
| FN-IV-01 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.spec.verify.ts`. java: `test/function/verification/FunctionCallerRunVerificationTest` |
| FN-IV-02 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `test/verifierfixture/VerifierFeaturesTest`                           |
| FN-IV-03 | ❌   | ❌     | ❌   | new case                                                                                                                  |

### FN-CV: verifying as the function caller

| ID       | jest | vitest | java | Where / notes                                                                                         |
| -------- | ---- | ------ | ---- | ----------------------------------------------------------------------------------------------------- |
| FN-CV-01 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.spec.verify.ts`. java: `FunctionImplementerVerificationTest` |

## HTTP plugin suite

### HTTP-CD: HTTP client definition

| ID         | jest | vitest | java | Where / notes                                                                                                                                |
| ---------- | ---- | ------ | ---- | -------------------------------------------------------------------------------------------------------------------------------------------- |
| HTTP-CD-01 | ⚠️   | ⚠️     | ✅   | G9: JS uses a literal request, not `namedMatch`. jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-02 | 🚫   | 🚫     | ✅   | G1                                                                                                                                           |
| HTTP-CD-03 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest`                                                  |
| HTTP-CD-04 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest`                                                  |
| HTTP-CD-05 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest`                                                  |
| HTTP-CD-06 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest`                                                  |
| HTTP-CD-07 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` (java: `ShapedLike` state variables, G11)        |
| HTTP-CD-08 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` (java: `ShapedLike` state variables, G11)        |
| HTTP-CD-09 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` (java: `ShapedLike` state variables, G11)        |
| HTTP-CD-10 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` (java: `ShapedLike` state variables, G11)        |
| HTTP-CD-11 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest`                                                  |
| HTTP-CD-12 | ❌   | ❌     | ❌   | new case                                                                                                                                     |
| HTTP-CD-13 | ❌   | ❌     | ❌   | new case                                                                                                                                     |
| HTTP-CD-14 | ❌   | ❌     | ❌   | new case                                                                                                                                     |
| HTTP-CD-15 | ❌   | ❌     | ❌   | new case                                                                                                                                     |

### HTTP-SD: HTTP server definition

| ID         | jest | vitest | java | Where / notes                                                                                                                      |
| ---------- | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------------------------------------------- |
| HTTP-SD-01 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HTTP-SD-02 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HTTP-SD-03 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HTTP-SD-04 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HTTP-SD-05 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HTTP-SD-06 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HTTP-SD-07 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` (`ShapedLike` state variables, G11) |
| HTTP-SD-08 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` (`ShapedLike` state variables, G11) |
| HTTP-SD-09 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` (`ShapedLike` state variables, G11) |
| HTTP-SD-10 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` (`ShapedLike` state variables, G11) |
| HTTP-SD-11 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HTTP-SD-12 | ❌   | ❌     | ❌   | new case                                                                                                                           |
| HTTP-SD-13 | ❌   | ❌     | ❌   | new case                                                                                                                           |
| HTTP-SD-14 | ❌   | ❌     | ❌   | new case                                                                                                                           |
| HTTP-SD-15 | ❌   | ❌     | ❌   | new case                                                                                                                           |
| HTTP-SD-16 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/config/HttpConfigTest`                                                |
| HTTP-SD-17 | ❌   | ❌     | ❌   | new case                                                                                                                           |

### HTTP-SV: verifying as the HTTP server

| ID         | jest | vitest | java | Where / notes                                                                                                            |
| ---------- | ---- | ------ | ---- | ------------------------------------------------------------------------------------------------------------------------ |
| HTTP-SV-01 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.spec.verify.ts`. java: `test/httpserver/verification/HttpClientContractVerificationTest` |
| HTTP-SV-02 | ❌   | ❌     | ❌   | new case                                                                                                                 |

### HTTP-CV: verifying as the HTTP client

| ID         | jest | vitest | java | Where / notes                                                                                      |
| ---------- | ---- | ------ | ---- | -------------------------------------------------------------------------------------------------- |
| HTTP-CV-01 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.spec.verify.ts`. java: `HttpServerContractTriggerVerificationTest` |

## The same contracts in every language

Each wrapper compares the contracts it writes with the
[reference contracts](./DslTestSpec.md#the-same-contracts-in-every-language),
which are Jest's. So jest is N/A. No wrapper runs the comparison yet.

| Contract             | jest | vitest | java | Where / notes                                                                          |
| -------------------- | ---- | ------ | ---- | -------------------------------------------------------------------------------------- |
| function caller      | N/A  | ❌     | ❌   | java: blocked by G18, and by the JS gaps that keep cases out of the reference (G2)     |
| function implementer | N/A  | ❌     | ❌   | as above                                                                               |
| HTTP client          | N/A  | ❌     | ❌   | java: G18, G11. The reference lacks HTTP-CD-01's named request and HTTP-CD-02 (G9, G1) |
| HTTP server          | N/A  | ❌     | ❌   | java: G18, G11                                                                         |
| repeated state       | N/A  | ❌     | ❌   | java: G18                                                                              |
| plugin fixture       | N/A  | ❌     | ❌   | java: G18                                                                              |

Java has two tests that verify Jest's HTTP contracts
(`test/httpserver/verification/JestHttpClientContractVerificationTest` and
`test/httpclient/JestHttpApiExampleVerifyTest`). They come from an earlier
draft of the spec, which had a cross-language group. Keep them until the
comparison above runs, then delete them.

## Documentation snippets

None of the snippets come from a test that runs yet. TS sources are in Jest's
`src/__tests__/documentation/`. Java sources are in
`src/test/java/.../documentation/`, except `_trigger-type`.

| Tag                                           | Fed by        | TS source                                                             | TS from a running test | Java source                                       | Java from a running test |
| --------------------------------------------- | ------------- | --------------------------------------------------------------------- | ---------------------- | ------------------------------------------------- | ------------------------ |
| `_creating-a-contract`                        | HTTP-CD setup | `creating-a-contract.spec-norun.ts`                                   | ❌                     | `CreatingAContract.java`                          | ❌                       |
| `_defining-an-example`                        | HTTP-CD-09    | `defining-an-example.spec-norun.ts`                                   | ❌                     | `CreatingAContract.java`                          | ❌                       |
| `_defining-an-example-config`                 | HTTP-CD-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                          | ❌                       |
| `_defining-an-example-states`                 | HTTP-CD-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                          | ❌                       |
| `_defining-states`                            | HTTP-CD-07    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                          | ❌                       |
| `_defining-states-order`                      | HTTP-CD-03    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                          | ❌                       |
| `_matchers-intro`                             | HTTP-CD-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                          | ❌                       |
| `_matchers-state-no-vars`                     | HTTP-CD-07    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `CreatingAContract.java`                          | ❌                       |
| `_matchers-state-with-vars`                   | HTTP-CD-07    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `CreatingAContract.java`                          | ❌                       |
| `_matchers-state-vars-complete`               | HTTP-CD-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `CreatingAContract.java`                          | ❌                       |
| `_state-variables`                            | HTTP-CD-07    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                          | ❌                       |
| `_state-matchers`                             | HTTP-CD-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                          | ❌                       |
| `_trigger-http-client`                        | HTTP-CD-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `CreatingAContract.java`                          | ❌                       |
| `_trigger-type`                               | –             | `contract-case-dsl-js-internals/src/entities/types.triggers.ts`       | N/A (type)             | `src/main/.../configuration/Trigger.java`         | N/A (type)               |
| `_end-record`                                 | CORE-CFG-02   | **missing**                                                           | ❌                     | `DefiningAnExample.java`                          | ❌                       |
| `_function-caller-define`                     | FN-CD-02      | `defining-a-function-contract.spec-norun.ts`                          | ❌                     | `DefiningAFunctionContract.java` (shows FN-CD-03) | ❌                       |
| `_function-caller-throwing`                   | FN-CD-07      | `defining-a-function-contract-throwing.spec-norun.ts`                 | ❌                     | `DefiningAFunctionContract.java`                  | ❌                       |
| `_function-caller-throwing-error-internals`   | FN-CD-08      | `defining-a-function-contract-throwing-error-internals.spec-norun.ts` | ❌                     | `DefiningAFunctionContract.java`                  | ❌                       |
| `_function-receiver-define`                   | FN-ID-02      | `receiving-function-calls.spec-norun.ts`                              | ❌                     | `ReceivingFunctionCalls.java`                     | ❌                       |
| `_function-receiver-marshaller`               | FN-ID-03      | **missing** (no marshalling in JS: document why)                      | ❌                     | `ReceivingFunctionCalls.java`                     | ❌                       |
| `_function-receiver-throwing`                 | FN-ID-04      | `receiving-function-calls-throwing.spec-norun.ts`                     | ❌                     | `ReceivingFunctionCalls.java`                     | ❌                       |
| `_function-receiver-throwing-error-internals` | FN-ID-05      | `receiving-function-calls-throwing-error-internals.spec-norun.ts`     | ❌                     | `ReceivingFunctionCalls.java`                     | ❌                       |
| `_http-server-state-handlers`                 | HTTP-SD setup | `defining-a-server-contract.spec-norun.ts`                            | ❌                     | `DefiningAServerContract.java`                    | ❌                       |
| `_http-server-config`                         | HTTP-SD setup | `defining-a-server-contract.spec-norun.ts`                            | ❌                     | `DefiningAServerContract.java`                    | ❌                       |
| `_http-server-interactions`                   | HTTP-SD-01    | `defining-a-server-contract.spec-norun.ts`                            | ❌                     | `DefiningAServerContract.java`                    | ❌                       |
| `_verify-register-functions`                  | FN-IV-01      | `registering-functions.spec-norun.ts`                                 | ❌                     | `RegisteringFunctions.java`                       | ❌                       |
| `_verify-register-marshaller`                 | FN-IV-01      | **missing** (as above)                                                | ❌                     | `RegisteringFunctions.java`                       | ❌                       |
| `_verify-trigger-groups`                      | HTTP-CV-01    | `verifying-with-triggers.spec-norun.ts`                               | ❌                     | `VerifyingWithTriggers.java`                      | ❌                       |
| `_verify-trigger-state-variables`             | HTTP-CV-01    | `verifying-with-triggers.spec-norun.ts`                               | ❌                     | `VerifyingWithTriggers.java`                      | ❌                       |
| `_verifying-state-handlers`                   | HTTP-SV-01    | `verifying-a-contract.spec-norun.ts`                                  | ❌                     | `Verification.java`                               | ❌                       |

## Wrapper-specific tests (outside the spec)

These test a wrapper's own internals, not a feature. They're allowed in one
wrapper only.

| Wrapper | Test                                                 | What it tests                                                                       |
| ------- | ---------------------------------------------------- | ----------------------------------------------------------------------------------- |
| vitest  | `__tests__/dist-smoke.spec.ts`                       | the built package's entry point                                                     |
| java    | (to write) registered function arities 4–7           | what FN-ID-08 no longer covers                                                      |
| java    | `internal/edge/ConnectorInvokableFunctionMapperTest` | Java's exception-to-JSON mapping for `errorInternals`                               |
| jest    | `index.grpc.client.define.spec.ts`                   | nothing yet (`describe.skip` placeholder). When gRPC lands, it becomes a spec group |
| jest    | `internals.spec-dont-run.ts`                         | a debugging aid, never run                                                          |

## Checklists

### When you change a wrapper's tests or API

- [ ] The test name contains the spec case ID (for example `[HTTP-CD-03]`).
- [ ] The interaction matches the spec exactly.
- [ ] You made the same change in every other wrapper, or marked them ❌ / ⚠️
      here.
- [ ] If you changed the public API, you made the same change in every
      wrapper, or added a row to [parity gaps](#parity-gaps-in-the-wrappers).
- [ ] If the case feeds a documentation snippet, the markers are in the
      running test (TypeScript: jest only), and you checked the output of
      `npm run update-docs`.
- [ ] Contracts are re-recorded, the matching verify test still passes, and
      the contracts still equal the reference contracts.
- [ ] You updated this checklist, and recounted the summary.

### When a source of truth gains a feature

(A proto field, a request kind, a DSL declaration or an error code. See the
spec's [sources of truth](./DslTestSpec.md#where-the-feature-set-comes-from).)

- [ ] You added a case to the spec, in the group that owns the behaviour,
      and a row to its feature inventory.
- [ ] You added a row here for every wrapper, as ❌ or 🚫.
- [ ] If any wrapper can't express the feature yet, you added a parity gap.

### Recounting the summary

```bash
python3 - <<'EOF'
import re
counts = {}
for line in open('docs/maintainers/DslTestChecklist.md'):
    cells = [c.strip() for c in line.split('|')[1:-1]]
    if not cells or not re.fullmatch(r'[A-Z]+(-[A-Z]+)?-\d+', cells[0]):
        continue
    group = cells[0].rsplit('-', 1)[0]
    statuses = {'✅', '⚠️', '❌', '🚫', 'N/A'}
    marks = [c for c in cells[1:] if c in statuses][:3]  # jest, vitest, java
    c = counts.setdefault(group, [0, 0, 0, 0])
    c[0] += 1
    for i, mark in enumerate(marks):
        c[i + 1] += mark == '✅'
for g, c in counts.items():
    print(f'| {g} | {c[0]} | {c[1]} | {c[2]} | {c[3]} |')
t = [sum(c[i] for c in counts.values()) for i in range(4)]
print(f'| **Total** | **{t[0]}** | **{t[1]}** | **{t[2]}** | **{t[3]}** |')
EOF
```
