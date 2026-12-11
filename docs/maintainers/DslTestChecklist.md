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

_Last audited: 2026-12-11. Statuses assume the parity-test pull requests #1547–#1553 are merged._

## Summary

<!-- Recount with: the script at the bottom of this file -->

| Group     | Cases   | jest ✅ | vitest ✅ | java ✅ |
| --------- | ------- | ------- | --------- | ------- |
| SURF      | 46      | 0       | 0         | 0       |
| FC        | 10      | 7       | 7         | 8       |
| FI        | 8       | 5       | 5         | 7       |
| HC        | 12      | 10      | 10        | 12      |
| HS        | 11      | 11      | 11        | 11      |
| CFG       | 15      | 14      | 14        | 15      |
| LOG       | 5       | 2       | 2         | 4       |
| ERR       | 14      | 8       | 8         | 13      |
| VER       | 16      | 14      | 14        | 14      |
| XL        | 4       | 0       | 0         | 2       |
| BRK       | 5       | 0       | 0         | 0       |
| **Total** | **146** | **71**  | **71**    | **86**  |

## Parity gaps in the wrappers

These are features that one wrapper exposes and another doesn't. Each one is
a bug in the wrapper that lacks the feature (or, for an extra, in the wrapper
that has it). Fix these first: tests can't reach parity until the APIs do.

| #   | Gap                                                                                                                                                                                                                                                                                  | Missing from                                                                                  | Blocks                                                 |
| --- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------------------------- | ------------------------------------------------------ |
| G1  | `referenceMatch`                                                                                                                                                                                                                                                                     | JS (jest, vitest)                                                                             | SURF-23, HC-02                                         |
| G2  | naming a function invocation. Java's `…WithNamedArguments` interactions take an `invocationName` (and a positional argument list). JS's function interactions accept neither an `invocationName` nor a success `responseName` (the `FunctionExecutionExample` type)                  | JS                                                                                            | SURF-38, 40, 42, 44, FC-09, FC-10, FI-03, FI-06, FI-07 |
| G3  | function matchers (`functionArguments`, `functionNamedArguments`, `functionReturnValue`, `functionThrownError`)                                                                                                                                                                      | JS                                                                                            | SURF-31…34                                             |
| G4  | a custom printer for the **definer**. JS's `ContractCaseDefiner` always uses `defaultPrinter`, though its verifier takes a printer                                                                                                                                                   | JS                                                                                            | LOG-01, LOG-03, LOG-05                                 |
| G5  | the result of `closePreparedVerification`. JS returns `void`; Java returns `VerificationResult`                                                                                                                                                                                      | JS                                                                                            | VER-03, VER-08                                         |
| G6  | `stringStateVariable` (a state variable that resolves to a string)                                                                                                                                                                                                                   | Java has no equivalent. Either add it to Java and `case-definition-dsl`, or remove it from JS | –                                                      |
| G7  | `mockConfig` values: JS accepts any value, Java only `Map<String, String>`. The proto has `map<string, string>`, so JS non-string values can't reach the core intact                                                                                                                 | Decide in the proto; align JS                                                                 | CFG-14                                                 |
| G8  | `ContractCaseCoreError` can't be triggered on purpose in any language                                                                                                                                                                                                                | all (needs a connector test hook)                                                             | the feature inventory row                              |
| G9  | `namedMatch` around an HTTP request. `willSendHttpRequest` and `willReceiveHttpRequest` pass the request through `httpRequestMatcher`, which overwrites the matcher type, and the core then rejects the contract                                                                     | JS                                                                                            | HC-01                                                  |
| G10 | a `null` return value. Java's function builders reject a plain `null` (lombok non-null), so tests pass Jackson's `NullNode`                                                                                                                                                          | Java                                                                                          | FC-01, FI-01, CFG-04, CFG-05                           |
| G11 | `inState` variables. JS matches each variable by type; Java's `InStateWithVariables` writes literals, so a provider returning a different value fails. Java tests wrap each one in `ShapedLike`                                                                                      | decide in `case-definition-dsl`; align both                                                   | HC-07…10, HS-07…10                                     |
| G12 | the user-facing stack trace. JS spells it `userFacingStacktrace`, and the expectations-not-met error from a failing trigger doesn't carry it (`mapSuccessTrigger` rethrows a plain `Error`)                                                                                          | JS                                                                                            | ERR-01, ERR-03, ERR-05                                 |
| G13 | trigger and `testResponse` failures. JS sends `BoundaryFailure(kind=e.name)`, which becomes a configuration error (`UNDOCUMENTED`); Java sends `CASE_VERIFY_RETURN_ERROR`, which becomes expectations not met. A JS trigger that throws synchronously also skips `testErrorResponse` | JS                                                                                            | ERR-02, ERR-04                                         |
| G14 | a trigger without a test response. Both wrappers throw `INVALID_CONFIG` before the core can report `MISSING_TEST_FUNCTION`                                                                                                                                                           | decide the code; align all                                                                    | ERR-13                                                 |
| G15 | `availableContractDescriptions()` always throws in Java: parsing the result isn't implemented (`ConnectorResultMapper.mapListAvailableContracts`)                                                                                                                                    | Java                                                                                          | VER-13                                                 |
| G16 | `changeLogLevel` produces no log calls at all. Probably `foldIntoContext` (`case-plugin-base/src/context/context.ts`) doesn't rebuild the logger                                                                                                                                     | core                                                                                          | LOG-05                                                 |

---

## SURF: DSL surface

No wrapper has descriptor tests yet. The shared fixtures don't exist. The
names column shows what each wrapper calls the construct, so you can see
whether it's exposed at all.

| ID      | Construct                                         | JS name                             | Java name                                         | jest | vitest | java |
| ------- | ------------------------------------------------- | ----------------------------------- | ------------------------------------------------- | ---- | ------ | ---- |
| SURF-01 | `anyBoolean`                                      | `anyBoolean`                        | `AnyBoolean`                                      | ❌   | ❌     | ❌   |
| SURF-02 | `anyInteger`                                      | `anyInteger`                        | `AnyInteger`                                      | ❌   | ❌     | ❌   |
| SURF-03 | `anyNull`                                         | `anyNull`                           | `AnyNull`                                         | ❌   | ❌     | ❌   |
| SURF-04 | `anyNumber`                                       | `anyNumber`                         | `AnyNumber`                                       | ❌   | ❌     | ❌   |
| SURF-05 | `anyString`                                       | `anyString`                         | `AnyString`                                       | ❌   | ❌     | ❌   |
| SURF-06 | `arrayContains`                                   | `arrayContains`                     | `ArrayContains`                                   | ❌   | ❌     | ❌   |
| SURF-07 | `arrayEachEntryMatches`                           | `arrayEachEntryMatches`             | `ArrayEachEntryMatches`                           | ❌   | ❌     | ❌   |
| SURF-08 | `arrayEachEntryMatchesWithExample`                | `arrayEachEntryMatches(m, example)` | `ArrayEachEntryMatchesWithExample`                | ❌   | ❌     | ❌   |
| SURF-09 | `arrayLength`                                     | `arrayLength`                       | `ArrayLength`                                     | ❌   | ❌     | ❌   |
| SURF-10 | `arrayStartsWith`                                 | `arrayStartsWith`                   | `ArrayStartsWith`                                 | ❌   | ❌     | ❌   |
| SURF-11 | `objectEachKeyMatches`                            | `objectEachKeyMatches`              | `ObjectEachKeyMatches`                            | ❌   | ❌     | ❌   |
| SURF-12 | `objectEachValueMatches`                          | `objectEachValueMatches`            | `ObjectEachValueMatches`                          | ❌   | ❌     | ❌   |
| SURF-13 | `stringContaining`                                | `stringContaining`                  | `StringContaining`                                | ❌   | ❌     | ❌   |
| SURF-14 | `stringPrefix`                                    | `stringPrefix`                      | `StringPrefix`                                    | ❌   | ❌     | ❌   |
| SURF-15 | `stringSuffix`                                    | `stringSuffix`                      | `StringSuffix`                                    | ❌   | ❌     | ❌   |
| SURF-16 | `stringifiedJson`                                 | `stringifiedJson`                   | `StringifiedJson`                                 | ❌   | ❌     | ❌   |
| SURF-17 | `base64Encoded`                                   | `encodedStringBase64`               | `Base64Encoded`                                   | ❌   | ❌     | ❌   |
| SURF-18 | `uriEncodedString`                                | `uriEncodedString`                  | `UriEncodedString`                                | ❌   | ❌     | ❌   |
| SURF-19 | `exactlyLike`                                     | `exactlyLike`                       | `ExactlyLike`                                     | ❌   | ❌     | ❌   |
| SURF-20 | `shapedLike`                                      | `shapedLike`                        | `ShapedLike`                                      | ❌   | ❌     | ❌   |
| SURF-21 | `and`                                             | `and`                               | `And`                                             | ❌   | ❌     | ❌   |
| SURF-22 | `namedMatch`                                      | `namedMatch`                        | `NamedMatch`                                      | ❌   | ❌     | ❌   |
| SURF-23 | `referenceMatch`                                  | **missing (G1)**                    | `ReferenceMatch`                                  | 🚫   | 🚫     | ❌   |
| SURF-24 | `withExample`, `changeLogLevel`                   | `withExample`, `logLevel`           | `WithExample`, `ChangeLogLevel`                   | ❌   | ❌     | ❌   |
| SURF-25 | `stateVariable`                                   | `stateVariable`                     | `StateVariable`                                   | ❌   | ❌     | ❌   |
| SURF-26 | `httpRequest`                                     | `httpRequestMatcher`                | `HttpRequest`                                     | ❌   | ❌     | ❌   |
| SURF-27 | `httpResponse`                                    | `httpResponseMatcher`               | `HttpResponse`                                    | ❌   | ❌     | ❌   |
| SURF-28 | `httpStatusCode`                                  | `httpStatus`                        | `HttpStatusCode`, `HttpStatusCodes`               | ❌   | ❌     | ❌   |
| SURF-29 | `basicAuthHeaderValue`                            | `basicAuth`                         | `BasicAuthHeader`, `BasicAuthUserNamePassword`    | ❌   | ❌     | ❌   |
| SURF-30 | `bearerTokenHeaderValue`                          | `bearerToken`                       | `BearerTokenHeader`                               | ❌   | ❌     | ❌   |
| SURF-31 | `functionArguments`                               | **missing (G3)**                    | `FunctionArguments`                               | 🚫   | 🚫     | ❌   |
| SURF-32 | `functionNamedArguments`                          | **missing (G3)**                    | `FunctionNamedArguments`                          | 🚫   | 🚫     | ❌   |
| SURF-33 | `functionReturnValue`                             | **missing (G3)**                    | `FunctionReturnValue`                             | 🚫   | 🚫     | ❌   |
| SURF-34 | `functionThrownError`                             | **missing (G3)**                    | `FunctionThrownError`                             | 🚫   | 🚫     | ❌   |
| SURF-35 | `willSendHttpRequest`                             | `willSendHttpRequest`               | `WillSendHttpRequest`                             | ❌   | ❌     | ❌   |
| SURF-36 | `willReceiveHttpRequest`                          | `willReceiveHttpRequest`            | `WillReceiveHttpRequest`                          | ❌   | ❌     | ❌   |
| SURF-37 | `willCallFunction`                                | `willCallFunction`                  | `WillCallFunction`                                | ❌   | ❌     | ❌   |
| SURF-38 | `willCallFunctionWithNamedArguments`              | **missing (G2)**                    | `WillCallFunctionWithNamedArguments`              | 🚫   | 🚫     | ❌   |
| SURF-39 | `willCallThrowingFunction`                        | `willCallThrowingFunction`          | `WillCallThrowingFunction`                        | ❌   | ❌     | ❌   |
| SURF-40 | `willCallThrowingFunctionWithNamedArguments`      | **missing (G2)**                    | `WillCallThrowingFunctionWithNamedArguments`      | 🚫   | 🚫     | ❌   |
| SURF-41 | `willReceiveFunctionCall`                         | `willReceiveFunctionCall`           | `WillReceiveFunctionCall`                         | ❌   | ❌     | ❌   |
| SURF-42 | `willReceiveNamedArgumentsToFunctionCall`         | **missing (G2)**                    | `WillReceiveNamedArgumentsToFunctionCall`         | 🚫   | 🚫     | ❌   |
| SURF-43 | `willReceiveFunctionCallAndThrow`                 | `willReceiveFunctionCallAndThrow`   | `WillReceiveFunctionCallAndThrow`                 | ❌   | ❌     | ❌   |
| SURF-44 | `willReceiveNamedArgumentsToFunctionCallAndThrow` | **missing (G2)**                    | `WillReceiveNamedArgumentsToFunctionCallAndThrow` | 🚫   | 🚫     | ❌   |
| SURF-45 | `inState`                                         | `inState(name)`                     | `InState`                                         | ❌   | ❌     | ❌   |
| SURF-46 | `inStateWithVariables`                            | `inState(name, variables)`          | `InStateWithVariables`                            | ❌   | ❌     | ❌   |

## FC: function caller definition

| ID    | jest | vitest | java | Where / notes                                                                                                                       |
| ----- | ---- | ------ | ---- | ----------------------------------------------------------------------------------------------------------------------------------- |
| FC-01 | ✅   | ✅     | ⚠️   | jest/vitest: `index.function.caller.define.spec.ts`. java: `test/function/FunctionCallerExampleTest`. java returns `NullNode` (G10) |
| FC-02 | ✅   | ✅     | ✅   | as FC-01                                                                                                                            |
| FC-03 | ✅   | ✅     | ✅   | as FC-01                                                                                                                            |
| FC-04 | ❌   | ❌     | ❌   | not yet written with the `responseName` the spec now gives it                                                                       |
| FC-05 | ✅   | ✅     | ✅   | as FC-01                                                                                                                            |
| FC-06 | ✅   | ✅     | ✅   | as FC-01                                                                                                                            |
| FC-07 | ✅   | ✅     | ✅   | as FC-01                                                                                                                            |
| FC-08 | ✅   | ✅     | ✅   | as FC-01                                                                                                                            |
| FC-09 | 🚫   | 🚫     | ✅   | G2. java: `FunctionCallerExampleTest`                                                                                               |
| FC-10 | 🚫   | 🚫     | ✅   | G2. java: `FunctionCallerExampleTest`                                                                                               |

## FI: function implementer definition

| ID    | jest | vitest | java | Where / notes                                                                                                                                 |
| ----- | ---- | ------ | ---- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| FI-01 | ✅   | ✅     | ⚠️   | jest/vitest: `index.function.implementer.define.spec.ts`. java: `test/function/FunctionImplementerExampleTest`. java returns `NullNode` (G10) |
| FI-02 | ✅   | ✅     | ✅   | as FI-01                                                                                                                                      |
| FI-03 | 🚫   | 🚫     | ✅   | G2. java uses `WillReceiveNamedArgumentsToFunctionCall` with `invocationName("page message")`                                                 |
| FI-04 | ✅   | ✅     | ✅   | as FI-01                                                                                                                                      |
| FI-05 | ✅   | ✅     | ✅   | as FI-01                                                                                                                                      |
| FI-06 | 🚫   | 🚫     | ✅   | G2                                                                                                                                            |
| FI-07 | 🚫   | 🚫     | ✅   | G2                                                                                                                                            |
| FI-08 | ✅   | ✅     | ✅   | jest/vitest: arities 0–3. java: arities 0–7                                                                                                   |

## HC: HTTP client definition

| ID    | jest | vitest | java | Where / notes                                                                                                                                |
| ----- | ---- | ------ | ---- | -------------------------------------------------------------------------------------------------------------------------------------------- |
| HC-01 | ⚠️   | ⚠️     | ✅   | G9: JS uses a literal request, not `namedMatch`. jest/vitest: `index.http.client.define.spec.ts`. java: `test/httpclient/HttpApiExampleTest` |
| HC-02 | 🚫   | 🚫     | ✅   | G1                                                                                                                                           |
| HC-03 | ✅   | ✅     | ✅   | as HC-01                                                                                                                                     |
| HC-04 | ✅   | ✅     | ✅   | as HC-01                                                                                                                                     |
| HC-05 | ✅   | ✅     | ✅   | as HC-01                                                                                                                                     |
| HC-06 | ✅   | ✅     | ✅   | as HC-01                                                                                                                                     |
| HC-07 | ✅   | ✅     | ✅   | as HC-01 (java: `ShapedLike` state variables, G11)                                                                                           |
| HC-08 | ✅   | ✅     | ✅   | as HC-01 (java: `ShapedLike` state variables, G11)                                                                                           |
| HC-09 | ✅   | ✅     | ✅   | as HC-01 (java: `ShapedLike` state variables, G11)                                                                                           |
| HC-10 | ✅   | ✅     | ✅   | as HC-01 (java: `ShapedLike` state variables, G11)                                                                                           |
| HC-11 | ✅   | ✅     | ✅   | as HC-01 (java: the `endRecord()` check in `@AfterAll`)                                                                                      |
| HC-12 | ✅   | ✅     | ✅   | as HC-01                                                                                                                                     |

## HS: HTTP server definition

| ID    | jest | vitest | java | Where / notes                                                                                                                      |
| ----- | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------------------------------------------- |
| HS-01 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HS-02 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HS-03 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HS-04 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HS-05 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HS-06 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |
| HS-07 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` (`ShapedLike` state variables, G11) |
| HS-08 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` (`ShapedLike` state variables, G11) |
| HS-09 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` (`ShapedLike` state variables, G11) |
| HS-10 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest` (`ShapedLike` state variables, G11) |
| HS-12 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/httpserver/HttpServerExampleTest`                                     |

## CFG: configuration and definition lifecycle

| ID     | jest | vitest | java | Where / notes                                                                                                                            |
| ------ | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| CFG-01 | ✅   | ✅     | ✅   | jest/vitest: `index.no.interactions.define.spec.ts`. java: `test/NoInteractionsDefineTest`                                               |
| CFG-02 | ✅   | ✅     | ✅   | jest/vitest: `index.plugin.define.spec.ts`. java: `test/plugin/PluginLoadTest`                                                           |
| CFG-03 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `PluginLoadTest`                                                                       |
| CFG-04 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/function/WriteMainOnlyTest` (`NullNode`, G10)                                    |
| CFG-05 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/function/WriteHashOnlyTest` (`NullNode`, G10)                                    |
| CFG-06 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/httpclient/RewriteFailureTest`                                                   |
| CFG-07 | ✅   | ✅     | ✅   | jest/vitest: `index.repeated.state.define.spec.ts`. java: `test/function/RepeatStateCallerTest`                                          |
| CFG-08 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/ContractLocationConfigTest`                                               |
| CFG-09 | ✅   | ✅     | ✅   | as CFG-08                                                                                                                                |
| CFG-10 | ✅   | ✅     | ✅   | as CFG-08                                                                                                                                |
| CFG-11 | ❌   | ❌     | ✅   | JS was written against the old spec (`NO_INTERACTIONS_DEFINED`), which the core ignores. java: `ContractLocationConfigTest`              |
| CFG-12 | ✅   | ✅     | ✅   | jest/vitest: `index.config.define.spec.ts`. java: `test/config/PublishConfigTest`, in a child JVM so CI's broker variables can't leak in |
| CFG-13 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/config/HttpConfigTest`                                                      |
| CFG-14 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.define.spec.ts`. java: `test/config/HttpConfigTest`                                                      |
| CFG-15 | ✅   | ✅     | ✅   | as CFG-12                                                                                                                                |

## LOG: logging and result printing

| ID     | jest | vitest | java | Where / notes                                                                  |
| ------ | ---- | ------ | ---- | ------------------------------------------------------------------------------ |
| LOG-01 | 🚫   | 🚫     | ✅   | G4. java: `test/logging/DefinerLoggingTest`                                    |
| LOG-02 | ✅   | ✅     | ✅   | jest/vitest: `index.logging.spec.ts`. java: `test/logging/VerifierLoggingTest` |
| LOG-03 | 🚫   | 🚫     | ✅   | G4. java: `DefinerLoggingTest`                                                 |
| LOG-04 | ✅   | ✅     | ✅   | as LOG-02                                                                      |
| LOG-05 | 🚫   | 🚫     | 🚫   | G4 (JS), G16 (all)                                                             |

## ERR: errors and how they're reported

| ID     | jest | vitest | java | Where / notes                                                                                                |
| ------ | ---- | ------ | ---- | ------------------------------------------------------------------------------------------------------------ |
| ERR-01 | ⚠️   | ⚠️     | ✅   | G12: no user-facing stack trace. jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest` |
| ERR-02 | ❌   | ❌     | ✅   | G13. java: `test/FailingExampleTest`                                                                         |
| ERR-03 | ⚠️   | ⚠️     | ✅   | G12: no user-facing stack trace. jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest` |
| ERR-04 | ❌   | ❌     | ✅   | G13. java: `test/FailingExampleTest`                                                                         |
| ERR-05 | ⚠️   | ⚠️     | ✅   | G12: no user-facing stack trace. jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest` |
| ERR-06 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/FailingExampleTest`                                  |
| ERR-07 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`       |
| ERR-08 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`       |
| ERR-09 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`       |
| ERR-10 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/function/BrokenFunctionImplementerExampleTest`       |
| ERR-11 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/errors/MissingConfigurationErrorsTest`               |
| ERR-12 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/errors/MissingConfigurationErrorsTest`               |
| ERR-13 | ❌   | ❌     | ❌   | G14                                                                                                          |
| ERR-14 | ✅   | ✅     | ✅   | jest/vitest: `index.errors.define.spec.ts`. java: `test/errors/MissingConfigurationErrorsTest`               |

## VER: verification

| ID     | jest | vitest | java | Where / notes                                                                                                                                 |
| ------ | ---- | ------ | ---- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| VER-01 | ✅   | ✅     | ✅   | jest/vitest: `index.function.caller.spec.verify.ts`. java: `test/function/verification/FunctionCallerRunVerificationTest`                     |
| VER-02 | ✅   | ✅     | ✅   | java: `FunctionCallerVerificationEmptyConfigTest`                                                                                             |
| VER-03 | 🚫   | 🚫     | ✅   | G5. java: `FunctionCallerVerificationTest`                                                                                                    |
| VER-04 | ✅   | ✅     | ✅   | jest/vitest: `index.function.implementer.spec.verify.ts`. java: `FunctionImplementerVerificationTest`                                         |
| VER-05 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.spec.verify.ts`. java: `test/httpserver/verification/HttpClientContractVerificationTest`                      |
| VER-06 | ✅   | ✅     | ✅   | jest/vitest: `index.http.client.base.spec.verify.ts` (uses `ContractVerifier` directly). java: `HttpClientContractBaseConfigVerificationTest` |
| VER-07 | ✅   | ✅     | ✅   | jest/vitest: `index.http.server.spec.verify.ts`. java: `HttpServerContractTriggerVerificationTest`                                            |
| VER-08 | 🚫   | 🚫     | ✅   | G5. java: `BrokenFunctionCallerVerificationTest`                                                                                              |
| VER-09 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `BrokenFunctionCallerVerificationTest`                                                    |
| VER-10 | ✅   | ✅     | ✅   | jest/vitest: `index.repeated.state.spec.verify.ts`. java: `RepeatStateCallerVerificationTest`                                                 |
| VER-11 | ✅   | ✅     | ✅   | as VER-10. java: `RepeatStateCallerPrepareVerificationTest`                                                                                   |
| VER-12 | ✅   | ✅     | ❌   | jest/vitest: `index.plugin.spec.verify.ts`                                                                                                    |
| VER-13 | ✅   | ✅     | 🚫   | G15. jest/vitest: `index.verifier.spec.verify.ts`                                                                                             |
| VER-14 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `test/verifierfixture/VerifierFeaturesTest`                                               |
| VER-15 | ✅   | ✅     | ✅   | jest/vitest: `index.verifier.spec.verify.ts`. java: `BrokenFunctionCallerVerificationTest`                                                    |
| VER-16 | ✅   | ✅     | ✅   | as VER-14                                                                                                                                     |

## XL: cross-language verification

The reference contracts are Jest's, so jest is N/A. Java's checks of jest's HTTP contracts (XL-03, XL-04) pass against the contracts re-recorded in #1552.

| ID    | jest | vitest | java | Where / notes                                                                                           |
| ----- | ---- | ------ | ---- | ------------------------------------------------------------------------------------------------------- |
| XL-01 | N/A  | ❌     | ❌   | needs the JS FC contract to use the spec's names, then a java verifier. Leave out throwing interactions |
| XL-02 | N/A  | ❌     | ❌   | as XL-01                                                                                                |
| XL-03 | N/A  | ❌     | ✅   | java: `test/httpserver/verification/JestHttpClientContractVerificationTest`                             |
| XL-04 | N/A  | ❌     | ✅   | java: `test/httpclient/JestHttpApiExampleVerifyTest`                                                    |

## BRK: broker integration

The fake broker doesn't exist yet.

| ID     | jest | vitest | java | Where / notes                                                                                                   |
| ------ | ---- | ------ | ---- | --------------------------------------------------------------------------------------------------------------- |
| BRK-01 | ⚠️   | ❌     | ❌   | jest publishes to the real broker in CI (`publish` defaults to `ONLY_IN_CI`), but nothing asserts what was sent |
| BRK-02 | ❌   | ❌     | ❌   |                                                                                                                 |
| BRK-03 | ❌   | ❌     | ❌   |                                                                                                                 |
| BRK-04 | ❌   | ❌     | ❌   | jest's `test:verify` downloads contracts with `script/download-contracts.sh`, not through ContractCase          |
| BRK-05 | ❌   | ❌     | ❌   |                                                                                                                 |

## Documentation snippets

None of the snippets come from a test that runs yet. TS sources are in Jest's
`src/__tests__/documentation/`. Java sources are in
`src/test/java/.../documentation/`, except `_trigger-type`.

| Tag                                           | Fed by   | TS source                                                             | TS from a running test | Java source                                    | Java from a running test |
| --------------------------------------------- | -------- | --------------------------------------------------------------------- | ---------------------- | ---------------------------------------------- | ------------------------ |
| `_creating-a-contract`                        | HC setup | `creating-a-contract.spec-norun.ts`                                   | ❌                     | `CreatingAContract.java`                       | ❌                       |
| `_defining-an-example`                        | HC-09    | `defining-an-example.spec-norun.ts`                                   | ❌                     | `CreatingAContract.java`                       | ❌                       |
| `_defining-an-example-config`                 | HC-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                       | ❌                       |
| `_defining-an-example-states`                 | HC-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                       | ❌                       |
| `_defining-states`                            | HC-07    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                       | ❌                       |
| `_defining-states-order`                      | HC-03    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                       | ❌                       |
| `_matchers-intro`                             | HC-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                       | ❌                       |
| `_matchers-state-no-vars`                     | HC-07    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `CreatingAContract.java`                       | ❌                       |
| `_matchers-state-with-vars`                   | HC-07    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `CreatingAContract.java`                       | ❌                       |
| `_matchers-state-vars-complete`               | HC-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `CreatingAContract.java`                       | ❌                       |
| `_state-variables`                            | HC-07    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                       | ❌                       |
| `_state-matchers`                             | HC-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `DefiningAnExample.java`                       | ❌                       |
| `_trigger-http-client`                        | HC-09    | `defining-an-example-states.spec-norun.ts`                            | ❌                     | `CreatingAContract.java`                       | ❌                       |
| `_trigger-type`                               | –        | `contract-case-dsl-js-internals/src/entities/types.triggers.ts`       | N/A (type)             | `src/main/.../configuration/Trigger.java`      | N/A (type)               |
| `_end-record`                                 | HC-11    | **missing**                                                           | ❌                     | `DefiningAnExample.java`                       | ❌                       |
| `_function-caller-define`                     | FC-02    | `defining-a-function-contract.spec-norun.ts`                          | ❌                     | `DefiningAFunctionContract.java` (shows FC-03) | ❌                       |
| `_function-caller-throwing`                   | FC-07    | `defining-a-function-contract-throwing.spec-norun.ts`                 | ❌                     | `DefiningAFunctionContract.java`               | ❌                       |
| `_function-caller-throwing-error-internals`   | FC-08    | `defining-a-function-contract-throwing-error-internals.spec-norun.ts` | ❌                     | `DefiningAFunctionContract.java`               | ❌                       |
| `_function-receiver-define`                   | FI-02    | `receiving-function-calls.spec-norun.ts`                              | ❌                     | `ReceivingFunctionCalls.java`                  | ❌                       |
| `_function-receiver-marshaller`               | FI-03    | **missing** (no marshalling in JS: document why)                      | ❌                     | `ReceivingFunctionCalls.java`                  | ❌                       |
| `_function-receiver-throwing`                 | FI-04    | `receiving-function-calls-throwing.spec-norun.ts`                     | ❌                     | `ReceivingFunctionCalls.java`                  | ❌                       |
| `_function-receiver-throwing-error-internals` | FI-05    | `receiving-function-calls-throwing-error-internals.spec-norun.ts`     | ❌                     | `ReceivingFunctionCalls.java`                  | ❌                       |
| `_http-server-state-handlers`                 | HS setup | `defining-a-server-contract.spec-norun.ts`                            | ❌                     | `DefiningAServerContract.java`                 | ❌                       |
| `_http-server-config`                         | HS setup | `defining-a-server-contract.spec-norun.ts`                            | ❌                     | `DefiningAServerContract.java`                 | ❌                       |
| `_http-server-interactions`                   | HS-01    | `defining-a-server-contract.spec-norun.ts`                            | ❌                     | `DefiningAServerContract.java`                 | ❌                       |
| `_verify-register-functions`                  | VER-01   | `registering-functions.spec-norun.ts`                                 | ❌                     | `RegisteringFunctions.java`                    | ❌                       |
| `_verify-register-marshaller`                 | VER-01   | **missing** (as above)                                                | ❌                     | `RegisteringFunctions.java`                    | ❌                       |
| `_verify-trigger-groups`                      | VER-07   | `verifying-with-triggers.spec-norun.ts`                               | ❌                     | `VerifyingWithTriggers.java`                   | ❌                       |
| `_verify-trigger-state-variables`             | VER-07   | `verifying-with-triggers.spec-norun.ts`                               | ❌                     | `VerifyingWithTriggers.java`                   | ❌                       |
| `_verifying-state-handlers`                   | VER-05   | `verifying-a-contract.spec-norun.ts`                                  | ❌                     | `Verification.java`                            | ❌                       |

## Wrapper-specific tests (outside the spec)

These test a wrapper's own internals, not a feature. They're allowed in one
wrapper only.

| Wrapper | Test                                                 | What it tests                                                                       |
| ------- | ---------------------------------------------------- | ----------------------------------------------------------------------------------- |
| vitest  | `__tests__/dist-smoke.spec.ts`                       | the built package's entry point                                                     |
| java    | `internal/edge/ConnectorInvokableFunctionMapperTest` | Java's exception-to-JSON mapping for `errorInternals`                               |
| jest    | `index.grpc.client.define.spec.ts`                   | nothing yet (`describe.skip` placeholder). When gRPC lands, it becomes a spec group |
| jest    | `internals.spec-dont-run.ts`                         | a debugging aid, never run                                                          |

## Checklists

### When you change a wrapper's tests or API

- [ ] The test name contains the spec case ID (for example `[HC-03]`).
- [ ] The interaction matches the spec exactly.
- [ ] You made the same change in every other wrapper, or marked them ❌ / ⚠️
      here.
- [ ] If you changed the public API, you made the same change in every
      wrapper, or added a row to [parity gaps](#parity-gaps-in-the-wrappers).
- [ ] If the case feeds a documentation snippet, the markers are in the
      running test (TypeScript: jest only), and you checked the output of
      `npm run update-docs`.
- [ ] Contracts are re-recorded, and the matching verify test still passes.
- [ ] You updated this checklist, and recounted the summary.

### When a source of truth gains a feature

(A proto field, a request kind, a DSL declaration or an error code. See the
spec's [sources of truth](./DslTestSpec.md#where-the-feature-set-comes-from).)

- [ ] You added a case to the spec, and a row to its feature inventory.
- [ ] You added a row here for every wrapper, as ❌ or 🚫.
- [ ] If any wrapper can't express the feature yet, you added a parity gap.

### Recounting the summary

```bash
python3 - <<'EOF'
import re
counts = {}
for line in open('docs/maintainers/DslTestChecklist.md'):
    cells = [c.strip() for c in line.split('|')[1:-1]]
    if not cells or not re.fullmatch(r'[A-Z]+-\d+', cells[0]):
        continue
    group = cells[0].split('-')[0]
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
