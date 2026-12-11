# User-facing DSL test checklist

This tracks which [spec cases](./DslTestSpec.md) each user-facing package
implements. Update it in the same pull request as any change to a DSL test
or to the spec.

**Legend**

- ✅ implemented as the spec describes
- ⚠️ a test exists, but it differs from the spec (see the note)
- ❌ missing
- 🚫 blocked: needs a change outside the test suite first (see the note)
- N/A doesn't apply to this package (the note says why)

Paths are relative to each package's test root:

- **jest**: `packages/contract-case-dsl-js-jest/src/`
- **vitest**: `packages/contract-case-dsl-js-vitest/src/`
- **java**: `packages/dsl-java/src/test/java/io/contract_testing/contractcase/`

_Last audited: 2026-12-11._

## Summary

| Group     | Cases  | jest ✅ | vitest ✅ | java ✅ |
| --------- | ------ | ------- | --------- | ------- |
| FC        | 8      | 4       | 2         | 1       |
| FI        | 5      | 4       | 2         | 0       |
| HC        | 10     | 8       | 7         | 2       |
| HS        | 9      | 9       | 8         | 0       |
| CFG       | 7      | 2       | 0         | 6       |
| ERR       | 10     | 0       | 0         | 10      |
| VER       | 12     | 4       | 0         | 8       |
| **Total** | **61** | **31**  | **19**    | **27**  |

## When you change a DSL test

- [ ] The test's name contains the spec case ID (for example `[HC-03]`).
- [ ] The interaction (function names, arguments, states, paths, bodies)
      matches the spec exactly.
- [ ] You changed the matching test in the other two packages, or marked
      them ❌ / ⚠️ below.
- [ ] If the case feeds a documentation snippet, the `example-extract`
      markers are in the running test (TypeScript: in the **jest** package
      only), and you ran `npm run update-docs` and checked the result.
- [ ] Contracts are re-recorded (`changedContracts: 'OVERWRITE'` for one run,
      then removed), and the matching verify test still passes.
- [ ] You updated this checklist, including the summary counts.

## When you add a spec case

- [ ] Use a new ID. Never reuse an old one.
- [ ] Add the case to [DslTestSpec.md](./DslTestSpec.md), with its full
      definition and assertions.
- [ ] Add a row below for every package, plus a verify-side case if the
      contract needs one.
- [ ] Add any new state or fixture to the spec's Fixtures section, and to
      every package's fixtures.

---

## FC: function caller definition

| ID    | jest | vitest | java | Where / notes                                                                                                                                                                                                                                             |
| ----- | ---- | ------ | ---- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| FC-01 | ✅   | ✅     | ⚠️   | jest/vitest: `index.function.caller.define.spec.ts` "function with no args". java: `test/function/FunctionCallerExampleTest#testNoArgFunction`. It is named `NoArgFunction`, has the state `The map is null`, and returns `namedMatch('void', anyNull())` |
| FC-02 | ✅   | ✅     | ❌   | jest/vitest: "function with two args" (`concatenate`)                                                                                                                                                                                                     |
| FC-03 | ❌   | ❌     | ⚠️   | java: `FunctionCallerExampleTest#testOneArgFunction`. It is named `PageNumbers` and has the state `The map is null`                                                                                                                                       |
| FC-04 | ❌   | ❌     | ⚠️   | java: `FunctionCallerExampleTest#testSomeArgFunction`. It is named `OneArgFunction` and has the state `The map is null`                                                                                                                                   |
| FC-05 | ❌   | ❌     | ⚠️   | java: `FunctionCallerExampleTest#testComplexReturn`. It has the state `The map is null`                                                                                                                                                                   |
| FC-06 | ❌   | ❌     | ✅   | java: `FunctionCallerExampleTest#testStatefulFunction`                                                                                                                                                                                                    |
| FC-07 | ✅   | ❌     | ⚠️   | jest: "function that throws". java: `FunctionCallerExampleTest#testThrowingInteraction`. It is named `throwingFunction`, has args `[anyInteger(2)]` instead of `[]`, and has an extra `errorInternals: { httpCode: httpStatus('4XX') }` and a state       |
| FC-08 | ✅   | ❌     | ⚠️   | jest: "function that throws with error internals". java: `FunctionCallerExampleTest#testThrowingInteractionWithErrorInternals`. It is named `throwingFunctionWithErrorInternals`, has args `[anyInteger(2)]`, and uses `ComplexException`                 |

## FI: function implementer definition

| ID    | jest | vitest | java | Where / notes                                                                                                                                                                                                        |
| ----- | ---- | ------ | ---- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| FI-01 | ✅   | ✅     | ⚠️   | jest/vitest: `index.function.implementer.define.spec.ts` "function with no args". java: `test/function/FunctionImplementerExampleTest#testNoArgFunction`. The handle is `NoArgFunction` and it returns `anyNull()`   |
| FI-02 | ✅   | ✅     | ❌   | jest/vitest: "function with args"                                                                                                                                                                                    |
| FI-03 | ❌   | ❌     | ⚠️   | java: `FunctionImplementerExampleTest#testOneArgFunction`. The handle is `PageNumbers`, and it uses `WillReceiveNamedArgumentsToFunctionCall`                                                                        |
| FI-04 | ✅   | ❌     | ⚠️   | jest: "function that throws". java: `FunctionImplementerExampleTest#testThrowingFunction`. The handle is `throwingFunction`                                                                                          |
| FI-05 | ✅   | ❌     | ⚠️   | jest: "function that throws with error internals". java: `FunctionImplementerExampleTest#testThrowingFunctionWithErrorInternals`. The handle is `throwingFunctionWithErrorInternals`, and it uses `ComplexException` |

## HC: HTTP client definition

| ID    | jest | vitest | java | Where / notes                                                                                                                                                                                                                                                                               |
| ----- | ---- | ------ | ---- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| HC-01 | ⚠️   | ⚠️     | ⚠️   | jest/vitest: `index.http.client.define.spec.ts` "health endpoint". The request isn't a `namedMatch`. java: `test/httpclient/HttpApiExampleTest#testHealthUp`. It is named `Get health`, but has no `accept` header                                                                          |
| HC-02 | 🚫   | 🚫     | ⚠️   | jest/vitest: "arbitrary status response string" uses a literal request. To use `referenceMatch`, the JS DSL first has to export it. java: `HttpApiExampleTest#testHealthDown` uses `ReferenceMatch("Get health")`, but has the state `Server is down` and the exact body `{status: 'down'}` |
| HC-03 | ✅   | ❌     | ❌   | jest: "when the health has not changed". vitest and java also lack `healthIfNoneMatch` in their example client and the etag state handler. (java's `YourApiClient` already has `getHealthIfNoneMatch`)                                                                                      |
| HC-04 | ✅   | ✅     | ❌   | jest/vitest: "No body server response"                                                                                                                                                                                                                                                      |
| HC-05 | ✅   | ✅     | ⚠️   | jest/vitest: "specific server response". java: `HttpApiExampleTest#testHealthUnavailable`. It has the state `Server is broken`, no body, and a reference request                                                                                                                            |
| HC-07 | ✅   | ✅     | ⚠️   | jest/vitest: "With query variables / when the user exists". java: `HttpApiExampleTest#testGetUserWithQueryVariable`. The body adds `name`, and it doesn't assert `stripMatchers`                                                                                                            |
| HC-08 | ✅   | ✅     | ✅   | jest/vitest: "With query variables / when the user doesn't exist". java: `HttpApiExampleTest#testGetUserWithQueryVariableWhenUserNotExist`                                                                                                                                                  |
| HC-09 | ✅   | ✅     | ⚠️   | jest/vitest: "With path variables / when the user exists". java: `HttpApiExampleTest#testGetUserWithPathVariable`. The body adds `tags: arrayEachEntryMatches(anyString('someTag'))` (see HC-06 in the spec), and it doesn't assert `stripMatchers`                                         |
| HC-10 | ✅   | ✅     | ❌   | jest/vitest: "With path variables / when the user doesn't exist"                                                                                                                                                                                                                            |
| HC-11 | ✅   | ✅     | ✅   | jest/vitest: the `defineContract` completion callback. java: `HttpApiExampleTest#after`                                                                                                                                                                                                     |

## HS: HTTP server definition

java has no example HTTP server, so every HS case is ❌ for java. Writing
one (or reusing a small embedded server such as `com.sun.net.httpserver`) is
the first step.

| ID    | jest | vitest | java | Where / notes                                                                   |
| ----- | ---- | ------ | ---- | ------------------------------------------------------------------------------- |
| HS-01 | ✅   | ✅     | ❌   | jest/vitest: `index.http.server.define.spec.ts` "health endpoint"               |
| HS-02 | ✅   | ✅     | ❌   | "arbitrary status response string"                                              |
| HS-03 | ✅   | ❌     | ❌   | jest: "when the health has not changed". vitest's server fixture lacks `etag()` |
| HS-04 | ✅   | ✅     | ❌   | "No body server response"                                                       |
| HS-05 | ✅   | ✅     | ❌   | "specific server response"                                                      |
| HS-07 | ✅   | ✅     | ❌   | "With query variables / when the user exists"                                   |
| HS-08 | ✅   | ✅     | ❌   | "With query variables / when the user doesn't exist"                            |
| HS-09 | ✅   | ✅     | ❌   | "with path variables / when the user exists"                                    |
| HS-10 | ✅   | ✅     | ❌   | "with path variables / when the user doesn't exist"                             |

## CFG: definition configuration and lifecycle

| ID     | jest | vitest | java | Where / notes                                                                                                                                                                                              |
| ------ | ---- | ------ | ---- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CFG-01 | ✅   | ❌     | ✅   | jest: `index.no.interactions.define.spec.ts` (checks the error code and the error name in two tests). java: `test/NoInteractionsDefineTest`                                                                |
| CFG-02 | ✅   | ❌     | ⚠️   | jest: `index.plugin.define.spec.ts`. java: `test/plugin/PluginLoadTest#testInteractionWithPluginProvidedMatcher`. It is named `ReturnsPluginMatchedValue` and has the state `The plugin fixture is loaded` |
| CFG-03 | ❌   | ❌     | ✅   | java: `PluginLoadTest#testLoadingAPluginThatIsNotInstalledFails`                                                                                                                                           |
| CFG-04 | ❌   | ❌     | ✅   | java: `test/function/WriteMainOnlyTest`. It doesn't check the number of contract paths                                                                                                                     |
| CFG-05 | ❌   | ❌     | ✅   | java: `test/function/WriteHashOnlyTest`. It doesn't check the number of contract paths                                                                                                                     |
| CFG-06 | ❌   | ❌     | ✅   | java: `test/httpclient/RewriteFailureTest`                                                                                                                                                                 |
| CFG-07 | ❌   | ❌     | ✅   | java: `test/function/RepeatStateCallerTest#writeTenStates`. The name says ten, but it writes 23                                                                                                            |

## ERR: failures during definition

JS packages should test these with `ContractCaseDefiner` directly (see the
spec's note on asserting on failures in JS).

| ID     | jest | vitest | java | Where / notes                                                                         |
| ------ | ---- | ------ | ---- | ------------------------------------------------------------------------------------- |
| ERR-01 | ❌   | ❌     | ✅   | java: `test/FailingExampleTest#failingTrigger` (step 1)                               |
| ERR-02 | ❌   | ❌     | ✅   | java: `FailingExampleTest#failingTrigger` (step 2)                                    |
| ERR-03 | ❌   | ❌     | ✅   | java: `FailingExampleTest#failingTrigger` (step 3)                                    |
| ERR-04 | ❌   | ❌     | ✅   | java: `FailingExampleTest#failingTrigger` (step 4)                                    |
| ERR-05 | ❌   | ❌     | ✅   | java: `FailingExampleTest#failingTrigger` (step 5)                                    |
| ERR-06 | ❌   | ❌     | ✅   | java: `FailingExampleTest#failingTrigger` (step 6)                                    |
| ERR-07 | ❌   | ❌     | ✅   | java: `test/function/BrokenFunctionImplementerExampleTest#testNoArgFunction` (step 1) |
| ERR-08 | ❌   | ❌     | ✅   | java: `BrokenFunctionImplementerExampleTest#testNoArgFunction` (step 2)               |
| ERR-09 | ❌   | ❌     | ✅   | java: `BrokenFunctionImplementerExampleTest#testNoArgFunction` (step 3)               |
| ERR-10 | ❌   | ❌     | ✅   | java: `BrokenFunctionImplementerExampleTest#testNoArgFunction` (step 4)               |

## VER: verification

| ID     | jest | vitest | java | Where / notes                                                                                                                                                                                                                                                                                                         |
| ------ | ---- | ------ | ---- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| VER-01 | ⚠️   | ⚠️     | ⚠️   | jest: `index.function.caller.spec.verify.ts` registers the 4 functions its contract has today. It's complete once FC-03…FC-06 exist. vitest: same file, with only 2 functions. java: no test calls `runVerification(config)` with functions registered on the verifier. The substance is covered by VER-02 and VER-03 |
| VER-02 | ⚠️   | ⚠️     | ✅   | java: `test/function/verification/FunctionCallerVerificationEmptyConfigTest`. JS: `verifyContract` takes a single config, so VER-01 with state handlers in that config also covers this. It becomes ✅ once FC-06's state handlers are added                                                                          |
| VER-03 | 🚫   | 🚫     | ✅   | java: `test/function/verification/FunctionCallerVerificationTest`. JS: `ContractVerifier.closePreparedVerification` returns `void`, so the result can't be asserted on. The DSL has to expose the result first                                                                                                        |
| VER-04 | ✅   | ⚠️     | ✅   | jest: `index.function.implementer.spec.verify.ts`. vitest: no trigger groups for the throwing functions (its contract has none either). java: `test/function/verification/FunctionImplementerVerificationTest`. It registers the `NoArgFunction()` group twice, so delete the duplicate                               |
| VER-05 | ✅   | ⚠️     | ❌   | jest: `index.http.client.spec.verify.ts`. vitest: same file, but it has no `With an active etag of abc123` handler. It will fail once HC-03 is added. java: nothing verifies the `Java Example HTTP Server` contract. Needs the example server (see HS)                                                               |
| VER-06 | ⚠️   | ⚠️     | ❌   | jest/vitest: `index.http.client.base.spec.verify.ts` claims to pass state handlers to the constructor, but its code is identical to VER-05, so the base-config path isn't actually tested                                                                                                                             |
| VER-07 | ✅   | ⚠️     | ✅   | jest: `index.http.server.spec.verify.ts`. vitest: the same, but with no 304 trigger group. java: `test/httpclient/JestHttpApiExampleVerifyTest` verifies the **jest** HS contract                                                                                                                                     |
| VER-08 | 🚫   | 🚫     | ✅   | java: `BrokenFunctionCallerVerificationTest#testVerifyDoesntThrowAnErrorWithThrowOnFailFalse`. JS needs the verification result (see VER-03)                                                                                                                                                                          |
| VER-09 | ❌   | ❌     | ✅   | java: `BrokenFunctionCallerVerificationTest#testVerifyThrowsAnErrorWithMissingStateHandlers`                                                                                                                                                                                                                          |
| VER-10 | ❌   | ❌     | ✅   | java: `test/function/verification/RepeatStateCallerVerificationTest`                                                                                                                                                                                                                                                  |
| VER-11 | ❌   | ❌     | ✅   | java: `test/function/verification/RepeatStateCallerPrepareVerificationTest`                                                                                                                                                                                                                                           |
| VER-12 | ✅   | ❌     | ❌   | jest: `index.plugin.spec.verify.ts`                                                                                                                                                                                                                                                                                   |

## Documentation snippets

None of the snippets come from a test that runs yet. "Source" is where the
markers are today. "Target" is the spec case whose test should hold them.

TS sources are in `packages/contract-case-dsl-js-jest/src/__tests__/documentation/`.
Java sources are in `packages/dsl-java/src/test/java/io/contract_testing/contractcase/documentation/`.

| Tag                                           | Target        | TS source                                                             | TS fed by test  | Java source                               | Java fed by test |
| --------------------------------------------- | ------------- | --------------------------------------------------------------------- | --------------- | ----------------------------------------- | ---------------- |
| `_creating-a-contract`                        | HC setup      | `creating-a-contract.spec-norun.ts`                                   | ❌              | `CreatingAContract.java`                  | ❌               |
| `_defining-an-example`                        | HC-09         | `defining-an-example.spec-norun.ts`                                   | ❌              | `CreatingAContract.java`                  | ❌               |
| `_defining-an-example-config`                 | HC-09         | `defining-an-example-states.spec-norun.ts`                            | ❌              | `DefiningAnExample.java`                  | ❌               |
| `_defining-an-example-states`                 | HC-09         | `defining-an-example-states.spec-norun.ts`                            | ❌              | `DefiningAnExample.java`                  | ❌               |
| `_defining-states`                            | HC-07         | `defining-an-example-states.spec-norun.ts`                            | ❌              | `DefiningAnExample.java`                  | ❌               |
| `_defining-states-order`                      | HC-03         | `defining-an-example-states.spec-norun.ts`                            | ❌              | `DefiningAnExample.java`                  | ❌               |
| `_matchers-intro`                             | HC-09         | `defining-an-example-states.spec-norun.ts`                            | ❌              | `DefiningAnExample.java`                  | ❌               |
| `_matchers-state-no-vars`                     | HC-07         | `defining-an-example-states.spec-norun.ts`                            | ❌              | `CreatingAContract.java`                  | ❌               |
| `_matchers-state-with-vars`                   | HC-07         | `defining-an-example-states.spec-norun.ts`                            | ❌              | `CreatingAContract.java`                  | ❌               |
| `_matchers-state-vars-complete`               | HC-09         | `defining-an-example-states.spec-norun.ts`                            | ❌              | `CreatingAContract.java`                  | ❌               |
| `_state-variables`                            | HC-07         | `defining-an-example-states.spec-norun.ts`                            | ❌              | `DefiningAnExample.java`                  | ❌               |
| `_state-matchers`                             | HC-09         | `defining-an-example-states.spec-norun.ts`                            | ❌              | `DefiningAnExample.java`                  | ❌               |
| `_trigger-http-client`                        | HC-09         | `defining-an-example-states.spec-norun.ts`                            | ❌              | `CreatingAContract.java`                  | ❌               |
| `_trigger-type`                               | –             | `contract-case-dsl-js-internals/src/entities/types.triggers.ts`       | N/A (type)      | `src/main/.../configuration/Trigger.java` | N/A (type)       |
| `_end-record`                                 | HC-11         | –                                                                     | N/A (harness)   | `DefiningAnExample.java`                  | ❌               |
| `_function-caller-define`                     | FC-02 / FC-03 | `defining-a-function-contract.spec-norun.ts`                          | ❌              | `DefiningAFunctionContract.java`          | ❌               |
| `_function-caller-throwing`                   | FC-07         | `defining-a-function-contract-throwing.spec-norun.ts`                 | ❌              | `DefiningAFunctionContract.java`          | ❌               |
| `_function-caller-throwing-error-internals`   | FC-08         | `defining-a-function-contract-throwing-error-internals.spec-norun.ts` | ❌              | `DefiningAFunctionContract.java`          | ❌               |
| `_function-receiver-define`                   | FI-02         | `receiving-function-calls.spec-norun.ts`                              | ❌              | `ReceivingFunctionCalls.java`             | ❌               |
| `_function-receiver-marshaller`               | FI-03         | –                                                                     | N/A (Java only) | `ReceivingFunctionCalls.java`             | ❌               |
| `_function-receiver-throwing`                 | FI-04         | `receiving-function-calls-throwing.spec-norun.ts`                     | ❌              | `ReceivingFunctionCalls.java`             | ❌               |
| `_function-receiver-throwing-error-internals` | FI-05         | `receiving-function-calls-throwing-error-internals.spec-norun.ts`     | ❌              | `ReceivingFunctionCalls.java`             | ❌               |
| `_http-server-state-handlers`                 | HS setup      | `defining-a-server-contract.spec-norun.ts`                            | ❌              | `DefiningAServerContract.java`            | ❌               |
| `_http-server-config`                         | HS setup      | `defining-a-server-contract.spec-norun.ts`                            | ❌              | `DefiningAServerContract.java`            | ❌               |
| `_http-server-interactions`                   | HS-01         | `defining-a-server-contract.spec-norun.ts`                            | ❌              | `DefiningAServerContract.java`            | ❌               |
| `_verify-register-functions`                  | VER-01        | `registering-functions.spec-norun.ts`                                 | ❌              | `RegisteringFunctions.java`               | ❌               |
| `_verify-register-marshaller`                 | VER-01        | –                                                                     | N/A (Java only) | `RegisteringFunctions.java`               | ❌               |
| `_verify-trigger-groups`                      | VER-07        | `verifying-with-triggers.spec-norun.ts`                               | ❌              | `VerifyingWithTriggers.java`              | ❌               |
| `_verify-trigger-state-variables`             | VER-07        | `verifying-with-triggers.spec-norun.ts`                               | ❌              | `VerifyingWithTriggers.java`              | ❌               |
| `_verifying-state-handlers`                   | VER-05        | `verifying-a-contract.spec-norun.ts`                                  | ❌              | `Verification.java`                       | ❌               |

## Package-specific tests (not part of the spec)

These are allowed to exist in only one package.

| Package | Test                                                 | Why it's package-specific                                                                                         |
| ------- | ---------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------- |
| vitest  | `__tests__/dist-smoke.spec.ts`                       | Checks the built package's entry point exports the Vitest DSL                                                     |
| java    | `internal/edge/ConnectorInvokableFunctionMapperTest` | Unit tests for Java's exception-to-JSON mapping (`errorInternals` serialisation)                                  |
| jest    | `index.grpc.client.define.spec.ts`                   | `describe.skip` placeholder for a future gRPC plugin. No assertions run. When gRPC lands, it becomes a spec group |
| jest    | `internals.spec-dont-run.ts`                         | Debugging aid, never run                                                                                          |

## Known divergences to fix

These are the larger items behind the ⚠️ and 🚫 marks above, roughly in order
of value:

1. **Java has no HTTP server suite** (HS-\*, VER-05, VER-06). This is the
   biggest gap. Provider-driven HTTP contracts are untested from Java.
2. **Vitest is missing everything added to jest after it was forked**:
   throwing functions (FC-07, FC-08, FI-04, FI-05), the 304/etag cases
   (HC-03, HS-03), plugins (CFG-02, VER-12) and no-interactions (CFG-01).
3. **Function contract names differ between JS and Java** (`zeroArgs` vs
   `NoArgFunction`, `throwsError` vs `throwingFunction`, and so on). Rename
   them to the spec names so the contracts can be cross-verified.
4. **Java function caller interactions all carry `The map is null`**, which
   the spec drops. Remove it, and its state handler, from the verifiers.
5. **Java's `ComplexException`** should be renamed to say what it's for (see
   the spec's Fixtures section).
6. **Missing JS DSL surface**: `referenceMatch` (blocks HC-02), and a
   verification result from `closePreparedVerification` (blocks VER-03 and
   VER-08).
7. **VER-06 in JS doesn't test what it says it tests.** Either make it pass
   state handlers through the base config, or delete it.
8. **Documentation snippets don't run.** Move them into the spec tests, as
   the spec's Documentation examples section describes.
