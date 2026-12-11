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

_Last audited: 2026-12-11._

## Summary

<!-- Recount with: the script at the bottom of this file -->

| Group     | Cases   | jest ✅ | vitest ✅ | java ✅ |
| --------- | ------- | ------- | --------- | ------- |
| SURF      | 46      | 0       | 0         | 0       |
| FC        | 10      | 4       | 2         | 1       |
| FI        | 8       | 4       | 2         | 0       |
| HC        | 12      | 8       | 7         | 2       |
| HS        | 11      | 9       | 8         | 0       |
| CFG       | 15      | 2       | 0         | 4       |
| LOG       | 5       | 0       | 0         | 0       |
| ERR       | 14      | 0       | 0         | 10      |
| VER       | 16      | 4       | 0         | 7       |
| XL        | 4       | 0       | 0         | 1       |
| BRK       | 5       | 0       | 0         | 0       |
| **Total** | **146** | **31**  | **19**    | **25**  |

## Parity gaps in the wrappers

These are features that one wrapper exposes and another doesn't. Each one is
a bug in the wrapper that lacks the feature (or, for an extra, in the wrapper
that has it). Fix these first: tests can't reach parity until the APIs do.

| #   | Gap                                                                                                                                                                                                                     | Missing from                                                                                  | Blocks                                          |
| --- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------- | ----------------------------------------------- |
| G1  | `referenceMatch`                                                                                                                                                                                                        | JS (jest, vitest)                                                                             | SURF-23, HC-02                                  |
| G2  | named-argument function interactions (`willCallFunctionWithNamedArguments`, `willCallThrowingFunctionWithNamedArguments`, `willReceiveNamedArgumentsToFunctionCall`, `willReceiveNamedArgumentsToFunctionCallAndThrow`) | JS                                                                                            | SURF-38, 40, 42, 44, FC-09, FC-10, FI-06, FI-07 |
| G3  | function matchers (`functionArguments`, `functionNamedArguments`, `functionReturnValue`, `functionThrownError`)                                                                                                         | JS                                                                                            | SURF-31…34                                      |
| G4  | a custom printer for the **definer**. JS's `ContractCaseDefiner` always uses `defaultPrinter`, though its verifier takes a printer                                                                                      | JS                                                                                            | LOG-01, LOG-03, LOG-05                          |
| G5  | the result of `closePreparedVerification`. JS returns `void`; Java returns `VerificationResult`                                                                                                                         | JS                                                                                            | VER-03, VER-08                                  |
| G6  | `stringStateVariable` (a state variable that resolves to a string)                                                                                                                                                      | Java has no equivalent. Either add it to Java and `case-definition-dsl`, or remove it from JS | –                                               |
| G7  | `mockConfig` values: JS accepts any value, Java only `Map<String, String>`. The proto has `map<string, string>`, so JS non-string values can't reach the core intact                                                    | Decide in the proto; align JS                                                                 | CFG-14                                          |
| G8  | `ContractCaseCoreError` can't be triggered on purpose in any language                                                                                                                                                   | all (needs a connector test hook)                                                             | the feature inventory row                       |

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

| ID    | jest | vitest | java | Where / notes                                                                                                                                                                                                                                             |
| ----- | ---- | ------ | ---- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| FC-01 | ✅   | ✅     | ⚠️   | jest/vitest: `index.function.caller.define.spec.ts` "function with no args". java: `test/function/FunctionCallerExampleTest#testNoArgFunction`. It is named `NoArgFunction`, has the state `The map is null`, and returns `namedMatch('void', anyNull())` |
| FC-02 | ✅   | ✅     | ❌   | jest/vitest: "function with two args"                                                                                                                                                                                                                     |
| FC-03 | ❌   | ❌     | ⚠️   | java: `FunctionCallerExampleTest#testOneArgFunction`. It is named `PageNumbers` and has the state `The map is null`                                                                                                                                       |
| FC-04 | ❌   | ❌     | ⚠️   | java: `FunctionCallerExampleTest#testSomeArgFunction`. It is named `OneArgFunction` and has the state `The map is null`                                                                                                                                   |
| FC-05 | ❌   | ❌     | ⚠️   | java: `FunctionCallerExampleTest#testComplexReturn`. It has the state `The map is null`                                                                                                                                                                   |
| FC-06 | ❌   | ❌     | ✅   | java: `FunctionCallerExampleTest#testStatefulFunction`                                                                                                                                                                                                    |
| FC-07 | ✅   | ❌     | ⚠️   | jest: "function that throws". java: `FunctionCallerExampleTest#testThrowingInteraction`. It is named `throwingFunction`, has args `[anyInteger(2)]`, an extra `errorInternals: { httpCode: '4XX' }`, and a state                                          |
| FC-08 | ✅   | ❌     | ⚠️   | jest: "function that throws with error internals". java: `FunctionCallerExampleTest#testThrowingInteractionWithErrorInternals`. It is named `throwingFunctionWithErrorInternals` and has args `[anyInteger(2)]`                                           |
| FC-09 | 🚫   | 🚫     | ❌   | G2                                                                                                                                                                                                                                                        |
| FC-10 | 🚫   | 🚫     | ❌   | G2                                                                                                                                                                                                                                                        |

## FI: function implementer definition

| ID    | jest | vitest | java | Where / notes                                                                                                                                                                                                       |
| ----- | ---- | ------ | ---- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| FI-01 | ✅   | ✅     | ⚠️   | jest/vitest: `index.function.implementer.define.spec.ts` "function with no args". java: `test/function/FunctionImplementerExampleTest#testNoArgFunction`. The handle is `NoArgFunction`, and it returns `anyNull()` |
| FI-02 | ✅   | ✅     | ❌   | jest/vitest: "function with args"                                                                                                                                                                                   |
| FI-03 | ❌   | ❌     | ⚠️   | java: `FunctionImplementerExampleTest#testOneArgFunction`. The handle is `PageNumbers`, and it uses the named-arguments interaction with a positional list                                                          |
| FI-04 | ✅   | ❌     | ⚠️   | jest: "function that throws". java: `FunctionImplementerExampleTest#testThrowingFunction`. The handle is `throwingFunction`                                                                                         |
| FI-05 | ✅   | ❌     | ⚠️   | jest: "function that throws with error internals". java: `FunctionImplementerExampleTest#testThrowingFunctionWithErrorInternals`. The handle differs                                                                |
| FI-06 | 🚫   | 🚫     | ❌   | G2                                                                                                                                                                                                                  |
| FI-07 | 🚫   | 🚫     | ❌   | G2                                                                                                                                                                                                                  |
| FI-08 | ❌   | ❌     | ❌   | java has 0–7 arity overloads of `registerFunction`, but only 0 and 1 are tested                                                                                                                                     |

## HC: HTTP client definition

| ID    | jest | vitest | java | Where / notes                                                                                                                                                                                                         |
| ----- | ---- | ------ | ---- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| HC-01 | ⚠️   | ⚠️     | ⚠️   | jest/vitest: `index.http.client.define.spec.ts` "health endpoint". It isn't a `namedMatch`. java: `test/httpclient/HttpApiExampleTest#testHealthUp`. It's named, but has no `accept` header                           |
| HC-02 | 🚫   | 🚫     | ⚠️   | G1. jest/vitest: "arbitrary status response string" uses a literal request. java: `HttpApiExampleTest#testHealthDown` uses `ReferenceMatch`, but has the state `Server is down` and the exact body `{status: 'down'}` |
| HC-03 | ✅   | ❌     | ❌   | jest: "when the health has not changed". java's `YourApiClient` already has `getHealthIfNoneMatch`                                                                                                                    |
| HC-04 | ✅   | ✅     | ❌   | jest/vitest: "No body server response"                                                                                                                                                                                |
| HC-05 | ✅   | ✅     | ⚠️   | jest/vitest: "specific server response". java: `HttpApiExampleTest#testHealthUnavailable`. It has the state `Server is broken`, and no body                                                                           |
| HC-06 | ❌   | ❌     | ❌   | new. java's `testGetUserWithPathVariable` has a `tags` array, which should move here                                                                                                                                  |
| HC-07 | ✅   | ✅     | ⚠️   | jest/vitest: "With query variables / when the user exists". java: `HttpApiExampleTest#testGetUserWithQueryVariable`. The body adds `name`, and it doesn't assert `stripMatchers`                                      |
| HC-08 | ✅   | ✅     | ✅   | java: `HttpApiExampleTest#testGetUserWithQueryVariableWhenUserNotExist`                                                                                                                                               |
| HC-09 | ✅   | ✅     | ⚠️   | jest/vitest: "With path variables / when the user exists". java: `HttpApiExampleTest#testGetUserWithPathVariable`. It has the extra `tags` (see HC-06), and doesn't assert `stripMatchers`                            |
| HC-10 | ✅   | ✅     | ❌   | jest/vitest: "With path variables / when the user doesn't exist"                                                                                                                                                      |
| HC-11 | ✅   | ✅     | ✅   | jest/vitest: the `defineContract` completion callback. java: `HttpApiExampleTest#after`                                                                                                                               |
| HC-12 | ❌   | ❌     | ❌   | new                                                                                                                                                                                                                   |

## HS: HTTP server definition

java has no example HTTP server, so every HS case is ❌ for java. A small
embedded server (for example `com.sun.net.httpserver`) is enough.

| ID    | jest | vitest | java | Where / notes                                                     |
| ----- | ---- | ------ | ---- | ----------------------------------------------------------------- |
| HS-01 | ✅   | ✅     | ❌   | jest/vitest: `index.http.server.define.spec.ts` "health endpoint" |
| HS-02 | ✅   | ✅     | ❌   | "arbitrary status response string"                                |
| HS-03 | ✅   | ❌     | ❌   | vitest's server fixture has no `etag()`                           |
| HS-04 | ✅   | ✅     | ❌   | "No body server response"                                         |
| HS-05 | ✅   | ✅     | ❌   | "specific server response"                                        |
| HS-06 | ❌   | ❌     | ❌   | new                                                               |
| HS-07 | ✅   | ✅     | ❌   | "With query variables / when the user exists"                     |
| HS-08 | ✅   | ✅     | ❌   | "With query variables / when the user doesn't exist"              |
| HS-09 | ✅   | ✅     | ❌   | "with path variables / when the user exists"                      |
| HS-10 | ✅   | ✅     | ❌   | "with path variables / when the user doesn't exist"               |
| HS-12 | ❌   | ❌     | ❌   | new                                                               |

## CFG: configuration and definition lifecycle

| ID     | jest | vitest | java | Where / notes                                                                                                                                                              |
| ------ | ---- | ------ | ---- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CFG-01 | ✅   | ❌     | ✅   | jest: `index.no.interactions.define.spec.ts`. java: `test/NoInteractionsDefineTest`                                                                                        |
| CFG-02 | ✅   | ❌     | ⚠️   | jest: `index.plugin.define.spec.ts`. java: `test/plugin/PluginLoadTest#testInteractionWithPluginProvidedMatcher`. It is named `ReturnsPluginMatchedValue`, and has a state |
| CFG-03 | ❌   | ❌     | ✅   | java: `PluginLoadTest#testLoadingAPluginThatIsNotInstalledFails`                                                                                                           |
| CFG-04 | ❌   | ❌     | ⚠️   | java: `test/function/WriteMainOnlyTest`. It doesn't assert the number of contract paths                                                                                    |
| CFG-05 | ❌   | ❌     | ⚠️   | java: `test/function/WriteHashOnlyTest`. It doesn't assert the number of contract paths                                                                                    |
| CFG-06 | ❌   | ❌     | ✅   | java: `test/httpclient/RewriteFailureTest`                                                                                                                                 |
| CFG-07 | ❌   | ❌     | ✅   | java: `test/function/RepeatStateCallerTest#writeTenStates` (it writes 23)                                                                                                  |
| CFG-08 | ⚠️   | ⚠️     | ⚠️   | Several suites set `OVERWRITE` (jest/vitest function caller, java `FunctionImplementerExampleTest`, `HttpApiExampleTest`), but none checks that the file changed           |
| CFG-09 | ❌   | ❌     | ❌   | only verifiers set `contractDir` today                                                                                                                                     |
| CFG-10 | ❌   | ❌     | ❌   | jest's skipped gRPC stub sets a filename, but doesn't run                                                                                                                  |
| CFG-11 | ❌   | ❌     | ❌   | java sets `adviceOverrides` in several suites, but nothing asserts it                                                                                                      |
| CFG-12 | ❌   | ❌     | ❌   |                                                                                                                                                                            |
| CFG-13 | ❌   | ❌     | ❌   |                                                                                                                                                                            |
| CFG-14 | ❌   | ❌     | ⚠️   | java's `HttpApiExampleTest` sets `withProviderName` on each interaction, but to the same value as the suite, so it proves nothing                                          |
| CFG-15 | ❌   | ❌     | ❌   |                                                                                                                                                                            |

## LOG: logging and result printing

| ID     | jest | vitest | java | Where / notes |
| ------ | ---- | ------ | ---- | ------------- |
| LOG-01 | 🚫   | 🚫     | ❌   | G4            |
| LOG-02 | ❌   | ❌     | ❌   |               |
| LOG-03 | 🚫   | 🚫     | ❌   | G4            |
| LOG-04 | ❌   | ❌     | ❌   |               |
| LOG-05 | 🚫   | 🚫     | ❌   | G4            |

## ERR: errors and how they're reported

| ID     | jest | vitest | java | Where / notes                                                                        |
| ------ | ---- | ------ | ---- | ------------------------------------------------------------------------------------ |
| ERR-01 | ❌   | ❌     | ✅   | java: `test/FailingExampleTest#failingTrigger`, step 1                               |
| ERR-02 | ❌   | ❌     | ✅   | step 2                                                                               |
| ERR-03 | ❌   | ❌     | ✅   | step 3                                                                               |
| ERR-04 | ❌   | ❌     | ✅   | step 4                                                                               |
| ERR-05 | ❌   | ❌     | ✅   | step 5                                                                               |
| ERR-06 | ❌   | ❌     | ✅   | step 6                                                                               |
| ERR-07 | ❌   | ❌     | ✅   | java: `test/function/BrokenFunctionImplementerExampleTest#testNoArgFunction`, step 1 |
| ERR-08 | ❌   | ❌     | ✅   | step 2                                                                               |
| ERR-09 | ❌   | ❌     | ✅   | step 3                                                                               |
| ERR-10 | ❌   | ❌     | ✅   | step 4                                                                               |
| ERR-11 | ❌   | ❌     | ❌   |                                                                                      |
| ERR-12 | ❌   | ❌     | ❌   |                                                                                      |
| ERR-13 | ❌   | ❌     | ❌   |                                                                                      |
| ERR-14 | ❌   | ❌     | ❌   |                                                                                      |

## VER: verification

| ID     | jest | vitest | java | Where / notes                                                                                                                                                                                                                                                                         |
| ------ | ---- | ------ | ---- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| VER-01 | ⚠️   | ⚠️     | ⚠️   | jest: `index.function.caller.spec.verify.ts` registers the 4 functions its contract has today. It's complete once FC-03…06 exist. vitest: only 2 functions. java: no test registers functions on the verifier and calls `runVerification(config)`. VER-02 and VER-03 cover most of it |
| VER-02 | ⚠️   | ⚠️     | ✅   | java: `test/function/verification/FunctionCallerVerificationEmptyConfigTest`. JS's `verifyContract` takes a single config, so this is ✅ once VER-01 has FC-06's state handlers                                                                                                       |
| VER-03 | 🚫   | 🚫     | ✅   | G5. java: `test/function/verification/FunctionCallerVerificationTest`                                                                                                                                                                                                                 |
| VER-04 | ✅   | ⚠️     | ✅   | jest: `index.function.implementer.spec.verify.ts`. vitest: no throwing groups. java: `test/function/verification/FunctionImplementerVerificationTest`. It registers the `NoArgFunction()` group twice                                                                                 |
| VER-05 | ✅   | ⚠️     | ❌   | jest: `index.http.client.spec.verify.ts`. vitest: no etag state handler. java: nothing verifies its HC contract, because it has no example server                                                                                                                                     |
| VER-06 | ⚠️   | ⚠️     | ❌   | jest/vitest: `index.http.client.base.spec.verify.ts` says state handlers go to the constructor, but its code is identical to VER-05                                                                                                                                                   |
| VER-07 | ✅   | ⚠️     | ❌   | jest: `index.http.server.spec.verify.ts`. vitest: no 304 group. java: has no HS contract of its own (see XL-04 for what it does verify)                                                                                                                                               |
| VER-08 | 🚫   | 🚫     | ✅   | G5. java: `BrokenFunctionCallerVerificationTest#testVerifyDoesntThrowAnErrorWithThrowOnFailFalse`                                                                                                                                                                                     |
| VER-09 | ❌   | ❌     | ⚠️   | java: `BrokenFunctionCallerVerificationTest#testVerifyThrowsAnErrorWithMissingStateHandlers`. It doesn't assert the error code                                                                                                                                                        |
| VER-10 | ❌   | ❌     | ✅   | java: `test/function/verification/RepeatStateCallerVerificationTest`                                                                                                                                                                                                                  |
| VER-11 | ❌   | ❌     | ✅   | java: `test/function/verification/RepeatStateCallerPrepareVerificationTest`                                                                                                                                                                                                           |
| VER-12 | ✅   | ❌     | ❌   | jest: `index.plugin.spec.verify.ts`                                                                                                                                                                                                                                                   |
| VER-13 | ❌   | ❌     | ❌   | both wrappers expose `availableContractDescriptions`, but nothing tests it                                                                                                                                                                                                            |
| VER-14 | ⚠️   | ⚠️     | ⚠️   | every verify suite relies on name filtering against a directory with several contracts, but none asserts that the others were skipped                                                                                                                                                 |
| VER-15 | ❌   | ❌     | ✅   | java: `FunctionImplementerVerificationTest` passes its triggers and `throwOnFail` per run                                                                                                                                                                                             |
| VER-16 | ❌   | ❌     | ❌   |                                                                                                                                                                                                                                                                                       |

## XL: cross-language verification

The reference contracts are Jest's, so jest is N/A.

| ID    | jest | vitest | java | Where / notes                                                                                 |
| ----- | ---- | ------ | ---- | --------------------------------------------------------------------------------------------- |
| XL-01 | N/A  | ❌     | ❌   | java's function names differ from Jest's (FC notes), so it can't verify the Jest contract yet |
| XL-02 | N/A  | ❌     | ❌   | as XL-01                                                                                      |
| XL-03 | N/A  | ❌     | ❌   | java needs the example server                                                                 |
| XL-04 | N/A  | ❌     | ✅   | java: `test/httpclient/JestHttpApiExampleVerifyTest`                                          |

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
