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

_Last audited: 2026-12-23, by running every suite on macOS._

## Summary

<!-- Recount with: the script at the bottom of this file -->

| Group      | Cases   | jest ✅ | vitest ✅ | java ✅ |
| ---------- | ------- | ------- | --------- | ------- |
| CORE-CFG   | 9       | 9       | 9         | 9       |
| CORE-PLG   | 5       | 5       | 5         | 5       |
| CORE-FILE  | 9       | 9       | 9         | 9       |
| CORE-STATE | 18      | 17      | 17        | 18      |
| CORE-RPT   | 13      | 13      | 13        | 13      |
| BRK        | 7       | 7       | 7         | 7       |
| FN-CD      | 13      | 13      | 13        | 13      |
| FN-ID      | 12      | 12      | 12        | 12      |
| FN-IV      | 3       | 3       | 3         | 3       |
| FN-CV      | 1       | 1       | 1         | 1       |
| HTTP-CD    | 15      | 15      | 15        | 15      |
| HTTP-SD    | 17      | 17      | 17        | 17      |
| HTTP-SV    | 2       | 2       | 2         | 2       |
| HTTP-CV    | 1       | 1       | 1         | 1       |
| FIX        | 5       | 5       | 5         | 3       |
| **Total**  | **130** | **129** | **129**   | **128** |

## Parity gaps in the wrappers

These are the open differences between the wrappers, and the features that no
wrapper can test yet. A feature that one wrapper exposes and another doesn't
is a bug in the wrapper that lacks it (or, for an extra, in the wrapper that
has it). Remove a row when its gap is fixed, and don't reuse its number.

| #   | Gap                                                                                                                                                                                                                                        | Missing from                                       | Blocks                                                 |
| --- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | -------------------------------------------------- | ------------------------------------------------------ |
| G7  | `mockConfig` values: JS accepts any value, Java only `Map<String, String>`. The proto has `map<string, string>`, so JS non-string values can't reach the core intact                                                                       | Decide in the proto; align JS                      | –                                                      |
| G8  | `ContractCaseCoreError` can't be triggered on purpose in any language                                                                                                                                                                      | all (needs a connector test hook)                  | the feature inventory row                              |
| G17 | the test plugin has no interaction type, so core cases use function and HTTP interactions as stand-ins                                                                                                                                     | the fixture (`@contract-case/test-plugin-fixture`) | the independence of the core suite. No case is blocked |
| G19 | `anyInteger`. JS writes it as `and([integer, anyNumber])`, Java as one integer matcher. Both match the same values, but the generated names differ (`2 / <any number>` and `<any integer>`). Changing JS renames its users' trigger groups | decide which is right; align the other             | the comparison allows it (`--allow=any-integer`)       |
| G20 | `httpStatusCode`. JS writes the example it chose and `resolvesTo: 'HttpStatusCode'`, Java writes neither                                                                                                                                   | Java                                               | the comparison allows it (`--allow=http-status-code`)  |

---

## Core suite

### CORE-CFG: configuration and lifecycle

| ID          | jest | vitest | java | Where / notes                                                                                                                                                                      |
| ----------- | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CORE-CFG-01 | ✅   | ✅     | ✅   | jest/vitest: `index.no.interactions.define.spec.ts`. java: `test/NoInteractionsDefineTest`                                                                                         |
| CORE-CFG-02 | ✅   | ✅     | ✅   | checked in the HTTP client suite today: jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` (java: the `endRecord()` check in `@AfterAll`) |
| CORE-CFG-03 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`                                                                             |
| CORE-CFG-04 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.spec.verify.ts`. java: `test/function/verification/FunctionCallerVerificationEmptyConfigTest`                                                  |
| CORE-CFG-05 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `BrokenFunctionCallerVerificationTest`                                                                                         |
| CORE-CFG-06 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/config/HttpConfigTest`                                                                                                |
| CORE-CFG-07 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/ContractLocationConfigTest`                                                                                         |
| CORE-CFG-08 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `test/function/verification/BrokenFunctionCallerVerificationTest`                                                              |
| CORE-CFG-09 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `test/function/verification/FunctionCallerVerificationTest`                                                                    |

### CORE-PLG: loading plugins

| ID          | jest | vitest | java | Where / notes                                                                       |
| ----------- | ---- | ------ | ---- | ----------------------------------------------------------------------------------- |
| CORE-PLG-01 | ✅   | ✅     | ✅   | jest/vitest: `index.plugin.define.spec.ts`. java: `test/plugin/PluginLoadTest`      |
| CORE-PLG-02 | ✅   | ✅     | ✅   | jest/vitest: `index.plugin.spec.verify.ts`. java: `test/plugin/PluginVerifyTest`    |
| CORE-PLG-03 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `PluginLoadTest`                  |
| CORE-PLG-04 | ✅   | ✅     | ✅   | jest/vitest: `index.plugin.define.spec.ts`. java: `test/plugin/PluginPackagingTest` |
| CORE-PLG-05 | ✅   | ✅     | ✅   | jest/vitest: `index.plugin.define.spec.ts`. java: `test/plugin/PluginPackagingTest` |

### CORE-FILE: contract files

| ID           | jest | vitest | java | Where / notes                                                                                   |
| ------------ | ---- | ------ | ---- | ----------------------------------------------------------------------------------------------- |
| CORE-FILE-01 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/files/ContractReadBackTest`             |
| CORE-FILE-02 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/ContractsToWriteTest`            |
| CORE-FILE-03 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/ContractsToWriteTest`            |
| CORE-FILE-04 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/ChangedContractsFailTest`        |
| CORE-FILE-05 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/files/ContractReadBackTest`             |
| CORE-FILE-06 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/ContractLocationConfigTest`      |
| CORE-FILE-07 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/ContractLocationConfigTest`      |
| CORE-FILE-08 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `test/verifierfixture/VerifierFeaturesTest` |
| CORE-FILE-09 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `test/verifierfixture/VerifierFeaturesTest` |

### CORE-STATE: state handlers

| ID            | jest | vitest | java | Where / notes                                                                                                                                                                                 |
| ------------- | ---- | ------ | ---- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CORE-STATE-01 | ✅   | ✅     | ✅   | jest/vitest: `index.state.define.spec.ts`. java: `test/state/StateHandlerTest`                                                                                                                |
| CORE-STATE-02 | ✅   | ✅     | ✅   | jest/vitest: `index.state.define.spec.ts`. java: `test/state/StateHandlerTest`                                                                                                                |
| CORE-STATE-03 | ✅   | ✅     | ✅   | jest/vitest: `index.state.define.spec.ts`. java: `test/state/StateHandlerTest`                                                                                                                |
| CORE-STATE-04 | ✅   | ✅     | ✅   | jest/vitest: `index.state.define.spec.ts`. java: `test/state/StateHandlerTest`                                                                                                                |
| CORE-STATE-05 | ✅   | ✅     | ✅   | jest/vitest: `index.state.define.spec.ts`. java: `test/state/StateHandlerTest`                                                                                                                |
| CORE-STATE-06 | ✅   | ✅     | ✅   | jest/vitest: `index.state.define.spec.ts`. java: `test/state/StateHandlerTest`                                                                                                                |
| CORE-STATE-07 | ✅   | ✅     | ✅   | jest/vitest: `index.state.define.spec.ts`. java: `test/state/StateHandlerTest`                                                                                                                |
| CORE-STATE-08 | ✅   | ✅     | ✅   | jest/vitest: `index.state.spec.verify.ts`. java: `test/state/StateHandlerTest`. `index.http.client.base.spec.verify.ts` and `HttpClientContractBaseConfigVerificationTest` also carry this ID |
| CORE-STATE-09 | ✅   | ✅     | ✅   | jest/vitest: `index.state.spec.verify.ts`. java: `test/state/StateHandlerTest`                                                                                                                |
| CORE-STATE-10 | ✅   | ✅     | ✅   | jest/vitest: `index.state.define.spec.ts` and `index.state.spec.verify.ts`. java: `test/state/StateHandlerTest`                                                                               |
| CORE-STATE-11 | ✅   | ✅     | ✅   | jest/vitest: `index.state.define.spec.ts`. java: `test/state/StateHandlerTest`                                                                                                                |
| CORE-STATE-12 | ✅   | ✅     | ✅   | jest/vitest: `index.repeated.state.define.spec.ts`. java: `test/function/RepeatStateCallerTest`                                                                                               |
| CORE-STATE-13 | ✅   | ✅     | ✅   | jest/vitest: `index.repeated.state.spec.verify.ts`. java: `RepeatStateCallerVerificationTest`                                                                                                 |
| CORE-STATE-14 | ✅   | ✅     | ✅   | jest/vitest: `index.repeated.state.spec.verify.ts`. java: `RepeatStateCallerPrepareVerificationTest`                                                                                          |
| CORE-STATE-15 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/errors/MissingConfigurationErrorsTest`                                                                                                |
| CORE-STATE-16 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `BrokenFunctionCallerVerificationTest`                                                                                                    |
| CORE-STATE-17 | ✅   | ✅     | ✅   | jest/vitest: `index.state.define.spec.ts`. java: `test/state/StateHandlerTest`                                                                                                                |
| CORE-STATE-18 | N/A  | N/A    | ✅   | JS: an object literal can't hold the same state twice. java: `test/errors/MissingConfigurationErrorsTest`                                                                                     |

### CORE-RPT: reporting

| ID          | jest | vitest | java | Where / notes                                                                                  |
| ----------- | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------- |
| CORE-RPT-01 | ✅   | ✅     | ✅   | jest/vitest: `index.logging.spec.ts`. java: `test/logging/DefinerLoggingTest`                  |
| CORE-RPT-02 | ✅   | ✅     | ✅   | jest/vitest: `index.logging.spec.ts`. java: `test/logging/VerifierLoggingTest`                 |
| CORE-RPT-03 | ✅   | ✅     | ✅   | jest/vitest: `index.logging.spec.ts`. java: `test/logging/DefinerLoggingTest`                  |
| CORE-RPT-04 | ✅   | ✅     | ✅   | jest/vitest: `index.logging.spec.ts`. java: `test/logging/VerifierLoggingTest`                 |
| CORE-RPT-05 | ✅   | ✅     | ✅   | jest/vitest: `index.changeLogLevel.spec.ts`. java: `test/logging/ChangeLogLevelTest`           |
| CORE-RPT-06 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest`                    |
| CORE-RPT-07 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest`                    |
| CORE-RPT-08 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest`                    |
| CORE-RPT-09 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest`                    |
| CORE-RPT-10 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest`                    |
| CORE-RPT-11 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest`                    |
| CORE-RPT-12 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/errors/MissingConfigurationErrorsTest` |
| CORE-RPT-13 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/errors/MissingConfigurationErrorsTest` |

## Broker suite

### BRK: broker

These use the fake broker in `packages/case-connector/test-fixtures/fake-broker`.

| ID     | jest | vitest | java | Where / notes                                                                                                                            |
| ------ | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| BRK-01 | ✅   | ✅     | ✅   | jest/vitest: `index.broker.spec.ts`. java: `test/config/BrokerTest`. java: in a child JVM, like all of BRK                               |
| BRK-02 | ✅   | ✅     | ✅   | jest/vitest: `index.broker.spec.ts`. java: `test/config/BrokerTest`                                                                      |
| BRK-03 | ✅   | ✅     | ✅   | jest/vitest: `index.broker.spec.ts`. java: `test/config/BrokerTest`                                                                      |
| BRK-04 | ✅   | ✅     | ✅   | jest/vitest: `index.broker.spec.ts`. java: `test/config/BrokerTest`                                                                      |
| BRK-05 | ✅   | ✅     | ✅   | jest/vitest: `index.broker.spec.ts`. java: `test/config/BrokerTest`                                                                      |
| BRK-06 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/PublishConfigTest`, in a child JVM so CI's broker variables can't leak in |
| BRK-07 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/PublishConfigTest`, in a child JVM so CI's broker variables can't leak in |

## Function plugin suite

### FN-CD: function caller definition

| ID       | jest | vitest | java | Where / notes                                                                                        |
| -------- | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------------- |
| FN-CD-01 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-02 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-03 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-04 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-05 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-06 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-07 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-08 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-09 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-10 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-11 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-12 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |
| FN-CD-13 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest` |

### FN-ID: function implementer definition

| ID       | jest | vitest | java | Where / notes                                                                                                                                                                                      |
| -------- | ---- | ------ | ---- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| FN-ID-01 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`                                                                                     |
| FN-ID-02 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`                                                                                     |
| FN-ID-03 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`                                                                                     |
| FN-ID-04 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`                                                                                     |
| FN-ID-05 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`                                                                                     |
| FN-ID-06 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`                                                                                     |
| FN-ID-07 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`                                                                                     |
| FN-ID-08 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`. java also tests arities 4–7, see [below](#wrapper-specific-tests-outside-the-spec) |
| FN-ID-09 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`                                                                                             |
| FN-ID-10 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`                                                                                             |
| FN-ID-11 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`                                                                                             |
| FN-ID-12 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/errors/MissingConfigurationErrorsTest`                                                                                                     |

### FN-IV: verifying as the function implementer

| ID       | jest | vitest | java | Where / notes                                                                                                             |
| -------- | ---- | ------ | ---- | ------------------------------------------------------------------------------------------------------------------------- |
| FN-IV-01 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.spec.verify.ts`. java: `test/function/verification/FunctionCallerRunVerificationTest` |
| FN-IV-02 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `test/verifierfixture/VerifierFeaturesTest`                           |
| FN-IV-03 | ✅   | ✅     | ✅   | jest/vitest: `index.state.spec.verify.ts`. java: `test/state/FunctionStateHandlerOrderTest`                               |

### FN-CV: verifying as the function caller

| ID       | jest | vitest | java | Where / notes                                                                                         |
| -------- | ---- | ------ | ---- | ----------------------------------------------------------------------------------------------------- |
| FN-CV-01 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.spec.verify.ts`. java: `FunctionImplementerVerificationTest` |

## HTTP plugin suite

### HTTP-CD: HTTP client definition

| ID         | jest | vitest | java | Where / notes                                                                               |
| ---------- | ---- | ------ | ---- | ------------------------------------------------------------------------------------------- |
| HTTP-CD-01 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-02 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-03 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-04 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-05 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-06 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-07 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-08 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-09 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-10 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-11 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-12 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-13 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-14 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HTTP-CD-15 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |

### HTTP-SD: HTTP server definition

| ID         | jest | vitest | java | Where / notes                                                                                  |
| ---------- | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------- |
| HTTP-SD-01 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-02 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-03 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-04 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-05 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-06 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-07 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-08 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-09 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-10 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-11 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-12 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-13 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-14 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-15 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` |
| HTTP-SD-16 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/config/HttpConfigTest`            |
| HTTP-SD-17 | ✅   | ✅     | ✅   | jest/vitest: `index.http.state.define.spec.ts`. java: `test/state/HttpStateHandlerOrderTest`   |

### HTTP-SV: verifying as the HTTP server

| ID         | jest | vitest | java | Where / notes                                                                                                            |
| ---------- | ---- | ------ | ---- | ------------------------------------------------------------------------------------------------------------------------ |
| HTTP-SV-01 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.spec.verify.ts`. java: `test/httpserver/verification/HttpClientContractVerificationTest` |
| HTTP-SV-02 | ✅   | ✅     | ✅   | jest/vitest: `index.http.state.spec.verify.ts`. java: `test/state/HttpStateHandlerOrderTest`                             |

### HTTP-CV: verifying as the HTTP client

| ID         | jest | vitest | java | Where / notes                                                                                      |
| ---------- | ---- | ------ | ---- | -------------------------------------------------------------------------------------------------- |
| HTTP-CV-01 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.spec.verify.ts`. java: `HttpServerContractTriggerVerificationTest` |

## Fixtures

### FIX: verifier fixture contracts

| ID     | jest | vitest | java | Where / notes                                                                                                                                            |
| ------ | ---- | ------ | ---- | -------------------------------------------------------------------------------------------------------------------------------------------------------- |
| FIX-01 | ✅   | ✅     | ⚠️   | jest/vitest: `index.verifier.fixture.define.spec.ts`. java: `test/verifierfixture/VerifierFixtureContractsDefineTest`, without the FN-CD-06 interaction  |
| FIX-02 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.fixture.define.spec.ts`. java: `test/verifierfixture/VerifierFixtureContractsDefineTest`                                    |
| FIX-03 | ✅   | ✅     | ⚠️   | jest/vitest: `index.verifier.fixture.define.spec.ts`. java: `test/verifierfixture/VerifierFixtureContractsDefineTest`, with the FN-ID-02 interaction too |
| FIX-04 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.fixture.define.spec.ts`. java: `test/verifierfixture/VerifierFixtureContractsDefineTest`                                    |
| FIX-05 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.fixture.define.spec.ts`. java: `test/verifierfixture/VerifierFixtureContractsDefineTest`                                    |

## The same contracts in every language

Each wrapper compares the contracts it writes with the
[reference contracts](./DslTestSpec.md#the-same-contracts-in-every-language),
which are Jest's. So jest is N/A. vitest runs the comparison in
`index.same.contracts.spec.ts`, and java in `test/SameContractsTest`.

| Contract             | jest | vitest | java | Where / notes    |
| -------------------- | ---- | ------ | ---- | ---------------- |
| function caller      | N/A  | ✅     | ⚠️   | java: allows G19 |
| function implementer | N/A  | ✅     | ⚠️   | java: allows G19 |
| HTTP client          | N/A  | ✅     | ⚠️   | java: allows G20 |
| HTTP server          | N/A  | ✅     | ⚠️   | java: allows G20 |
| repeated state       | N/A  | ✅     | ✅   |                  |
| plugin fixture       | N/A  | ✅     | ✅   |                  |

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
| java    | `test/function/FunctionArityTest`                    | registered function arities 4–7, which FN-ID-08 doesn't cover                       |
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
