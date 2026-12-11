# User-facing DSL test specification

This spec has two jobs:

1. **Prove feature parity.** Every user-facing language wrapper must have
   exactly the same feature set. A feature counts as "in" a language only
   when a case in this spec exercises it there. A feature that one language
   has and another doesn't is a bug in the wrapper that lacks it. It is never
   "N/A".
2. **Drive new language wrappers.** Someone writing a wrapper for a new
   language should be able to implement it by working through this spec, in
   the [order given below](#implementing-a-new-language-wrapper), until every
   case passes.

The [checklist](./DslTestChecklist.md) records which cases each wrapper
passes today. These are the current wrappers:

| Wrapper                               | Language / framework | Test location                              |
| ------------------------------------- | -------------------- | ------------------------------------------ |
| `@contract-case/contract-case-jest`   | TypeScript / Jest    | `packages/contract-case-dsl-js-jest/src`   |
| `@contract-case/contract-case-vitest` | TypeScript / Vitest  | `packages/contract-case-dsl-js-vitest/src` |
| `io.contract-testing.contractcase`    | Java / JUnit 5       | `packages/dsl-java/src/test/java`          |

## Where the feature set comes from

The wrappers are thin. All behaviour lives in the core, and a wrapper only
maps it into its language (see [AddingDsl.md](./AddingDsl.md)). So the full
feature set of a wrapper is fixed by four things outside it. These are the
sources of truth for this spec:

| Source                                                                                                    | Defines                                                                                                                                              | Spec groups              |
| --------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------ |
| `case-connector-proto/proto/contract_case_stream.proto`, `ContractCaseConfig`                             | every configuration option                                                                                                                           | CFG, BRK, LOG            |
| `contract_case_stream.proto`, `DefinitionRequest` / `VerificationRequest` / `ContractResponse`            | every definer and verifier operation, and every callback into the wrapper (state handlers, triggers, registered functions, logging, result printing) | FC, FI, HC, HS, VER, LOG |
| `case-definition-dsl` and the `dsl` declarations in `case-core-plugin-http` / `case-core-plugin-function` | every matcher, interaction and state type                                                                                                            | SURF                     |
| `case-plugin-base/src/errors/ErrorCodes.ts`, plus the exception types in [AddingDsl.md](./AddingDsl.md)   | every user-facing error, and how it is reported                                                                                                      | ERR                      |

**Keeping the spec complete.** When any of these sources gains a feature (a
proto field, a request kind, a DSL declaration or an error code), the same
pull request must add a case here and a row to the checklist. The
[feature inventory](#feature-inventory) maps every feature to its cases. A
feature with no case is a hole in the spec.

## Rules

- **Every case applies to every wrapper.** The checklist's N/A mark is only
  for a case whose _mechanism_ doesn't exist in a language because of an
  idiom. For example, the JS `defineContract` harness calls `endRecord()`
  for the user. Even then, the behaviour has to be tested through the
  idiomatic route, and the note must say how. A missing feature is ❌ (or 🚫
  if something outside the test suite must change first).
- **No language-only features.** If a wrapper exposes something the others
  don't, either add it to the others (and to this spec), or remove it. The
  checklist's [parity gaps](./DslTestChecklist.md#parity-gaps-in-the-wrappers)
  lists the current ones.
- **Case IDs are stable.** Never renumber or reuse an ID. A retired case
  keeps its row, marked _Retired_.
- **Put the case ID in the test name**, so you can find a case by searching,
  and so the checklist can be checked by a script later. For example,
  `[FC-02] returns the concatenation of its arguments`. In JUnit, use
  `@DisplayName`. For a multi-step test, put every ID it covers in a comment
  above each step.
- **Interactions are identical across languages.** Function names,
  arguments, states, state variables, paths and bodies are fixed here. That's
  what lets each wrapper verify the contracts other wrappers write (see
  [XL](#xl-cross-language-verification)).
- **Only idiom may differ.** Builders versus object literals, overloads
  versus optional parameters, exceptions versus rejected promises, and
  exception class names are fine. Behaviour may not differ.
- **Change the spec and the checklist together.** A changed case is ❌ or ⚠️
  for every wrapper that hasn't caught up yet.

## Notation and terminology

Cases use a neutral notation: the canonical construct names from
`case-definition-dsl` in lowerCamelCase (`willCallFunction`, `anyInteger(2)`,
`inState('A user exists', { userId: '123' })`), and JSON-style values. Each
wrapper writes these in its own idiom.

This table maps the neutral terms to each wrapper. A new wrapper adds a
column.

| Neutral term               | Jest / Vitest                                                                                             | Java                                                               |
| -------------------------- | --------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------ |
| definer                    | `ContractCaseDefiner`, or the `defineContract(config, (contract) => …)` harness                           | `ContractDefiner`                                                  |
| verifier                   | `ContractVerifier`, or the `verifyContract(config, (verifier) => …)` harness                              | `ContractVerifier`                                                 |
| `endRecord()`              | called by the harness in `afterAll`                                                                       | `endRecord()`, usually in `@AfterAll`                              |
| `runInteraction`           | `runInteraction`                                                                                          | `runInteraction`                                                   |
| `runRejectingInteraction`  | `runRejectingInteraction`                                                                                 | `runThrowingInteraction`                                           |
| trigger, test response     | `trigger`, `testResponse`, `testErrorResponse`                                                            | `withTrigger`, `withTestResponse`, `withTestErrorResponse`         |
| trigger groups             | `TriggerGroupMap`                                                                                         | `TriggerGroups` / `TriggerGroup`                                   |
| `stripMatchers`            | `stripMatchers(value)`                                                                                    | `stripMatchers(value)`, plus a typed `stripMatchers(value, Class)` |
| custom printer             | second constructor argument (verifier only, see the checklist)                                            | `LogPrinter` constructor argument                                  |
| function error             | `FunctionCompletedExceptionally`                                                                          | `FunctionCompletedExceptionally`                                   |
| configuration error + code | error `name` `ContractCaseConfigurationError`, `contractCaseErrorCode`                                    | `ContractCaseConfigurationError`, `getErrorCode()`                 |
| expectations not met       | error `name` `ContractCaseExpectationsNotMet`                                                             | `ContractCaseExpectationsNotMet`                                   |
| core crash                 | error `name` `ContractCaseCoreError`                                                                      | `ContractCaseCoreError`                                            |
| user-facing stack trace    | `userFacingStackTrace` (JS currently spells it `userFacingStacktrace`, and doesn't set it on every error) | `HasUserFacingStackTrace.userFacingStackTrace()`                   |

**Expected failures under a harness.** If your framework's harness calls
`endRecord()` or runs verification for you, test the cases where that is
_expected_ to fail with the definer or verifier class directly, and assert on
the failure. `index.no.interactions.define.spec.ts` in the Jest package shows
how.

**Function boundary encoding.** Some languages (Java) pass function arguments
and return values across the connector as JSON strings, and need marshalling
in triggers and registered functions. That's idiom, not divergence. If your
language needs it, the snippets `_function-receiver-marshaller` and
`_verify-register-marshaller` should show it.

## Fixtures

Every wrapper builds the same small set of fixtures in its own language.

### Error classes

| Role                 | TypeScript           | Java                          | Properties                                |
| -------------------- | -------------------- | ----------------------------- | ----------------------------------------- |
| plain custom error   | `CustomError`        | `CustomException`             | message only                              |
| error with internals | `ErrorWithInternals` | `ErrorWithInternalsException` | message, `code: number`, `detail: string` |

A new language names these idiomatically (for example, with an `Exception`
suffix), and adds a column here.

### Example HTTP API client

This is the code under test for HC cases, and the trigger target for
HS-contract verification.

| Method                    | Request                                     | On success                            | On failure                                                                                                                   |
| ------------------------- | ------------------------------------------- | ------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------- |
| `health()`                | `GET /health`, `accept: application/json`   | the body's `status` string            | non-2xx: the **API error** (TS `ApiError`; Java: exception with message `The server is not ready`)                           |
| `healthIfNoneMatch(etag)` | as `health()`, plus `if-none-match: <etag>` | `304` gives the string `not-modified` | as `health()`                                                                                                                |
| `getUserByQuery(id)`      | `GET /users?id=<id>`                        | the user object                       | `404`: the **user-not-found error** (TS `UserNotFoundConsumerError`; Java `UserNotFoundException`, message `User not found`) |
| `getUserByPath(id)`       | `GET /users/<id>`                           | the user object                       | as `getUserByQuery`                                                                                                          |

### Example HTTP server

This is the code under test for HS cases and HC-contract verification. It
must have injectable dependencies, so that state handlers can control it:

- `healthService.ready(): boolean`. When false, `GET /health` gives `503`
  with body `{ "status": "down" }`.
- `healthService.etag(): string | undefined`. When it equals the request's
  `if-none-match` header, `GET /health` gives `304`.
- `userRepository.get(id): User | undefined`. Backs `GET /users?id=` and
  `GET /users/:id`. An unknown ID gives `404`.

### States and state handlers

| State                           | Setup                                                               | Teardown                 | Returns variables                  |
| ------------------------------- | ------------------------------------------------------------------- | ------------------------ | ---------------------------------- |
| `Server is up`                  | `ready()` gives true                                                | –                        | –                                  |
| `Server is down`                | `ready()` gives false                                               | –                        | –                                  |
| `With an active etag of abc123` | `etag()` gives `"abc123"` (with the quotes)                         | `etag()` gives undefined | –                                  |
| `A user exists`                 | `get('42')` gives `{ userId: '42', name: 'John', tags: ['admin'] }` | `get` gives undefined    | `{ userId: '42' }`                 |
| `No users exist`                | `get` always gives undefined                                        | –                        | `{ userId: <any ID no user has> }` |
| `The map is not null`           | the key-value store is an empty map                                 | –                        | –                                  |
| `The key 'foo' is set to 'bar'` | the store has `foo → bar`                                           | –                        | –                                  |
| `The value is <n>` (n = 0…22)   | `getValue()` gives `n`                                              | –                        | –                                  |

Contracts declare `{ userId: '123' }` as the default for `A user exists` and
`No users exist`. The definer uses the default. The server-side handler
returns a different value, which is what proves that state variables flow
through. For that to work, `inState` variables must be matched by type, not
exactly: in Java this currently means wrapping each one in `ShapedLike`.

The user's `tags` must not be empty: the core rejects an empty array for
`arrayEachEntryMatches` (HC-06/HS-06).

### Shared fixtures (to create)

These are shared across languages, so they live outside any one wrapper:

- **DSL descriptor fixtures** for [SURF](#surf-dsl-surface): the expected
  JSON for each construct, generated from `case-definition-dsl` so that it
  is canonical by construction. Suggested location:
  `packages/case-definition-dsl/parity-fixtures/`.
- **A fake broker** for [BRK](#brk-broker-integration): a small HTTP server
  that records requests, and serves contracts. A Node script that every
  wrapper's tests can start is simplest.
- **Reference contracts** for [XL](#xl-cross-language-verification): the
  contracts written by the Jest wrapper, in
  `packages/contract-case-dsl-js-jest/case-contracts/`.

## Contracts

Consumer and provider names are per-language, so wrappers don't overwrite
each other's contracts on the broker. JS uses the names below. Java prefixes
them with `Java` (for example `Java Function Caller Example`). A new language
uses its own prefix.

| Suite | Consumer (JS)             | Provider (JS)                | Written by | Verified by           |
| ----- | ------------------------- | ---------------------------- | ---------- | --------------------- |
| FC    | `function caller`         | `function execution`         | FC-\*      | VER-01…03, XL-01      |
| FI    | `function execution`      | `function definer`           | FI-\*      | VER-04, XL-02         |
| HC    | `http response consumer`  | `http response provider`     | HC-\*      | VER-05, VER-06, XL-03 |
| HS    | `http request consumer`   | `http request provider`      | HS-\*      | VER-07, XL-04         |
| RS    | `repeated state caller`   | `repeated state implementer` | CFG-07     | VER-10, VER-11        |
| PL    | `plugin fixture consumer` | `plugin fixture provider`    | CFG-02     | VER-12                |

---

## SURF: DSL surface

There is one case per DSL construct. A case passes when building the construct
in the wrapper, with **every** parameter (optional ones included, once with
and once without), gives exactly the JSON descriptor in the shared fixtures.
This is the cheapest and most direct parity check there is. It's also the
first thing a new wrapper should get green, since every other case depends
on these constructs.

Variants that are idiom are fine (for example, JS folds
`arrayEachEntryMatchesWithExample` into an optional `example` argument of
`arrayEachEntryMatches`), as long as the JSON matches.

| ID      | Construct                                                     | ID      | Construct                                                |
| ------- | ------------------------------------------------------------- | ------- | -------------------------------------------------------- |
| SURF-01 | `anyBoolean`                                                  | SURF-25 | `stateVariable`                                          |
| SURF-02 | `anyInteger`                                                  | SURF-26 | `httpRequest`                                            |
| SURF-03 | `anyNull`                                                     | SURF-27 | `httpResponse`                                           |
| SURF-04 | `anyNumber`                                                   | SURF-28 | `httpStatusCode` (single code and list of codes)         |
| SURF-05 | `anyString`                                                   | SURF-29 | `basicAuthHeaderValue`                                   |
| SURF-06 | `arrayContains`                                               | SURF-30 | `bearerTokenHeaderValue`                                 |
| SURF-07 | `arrayEachEntryMatches`                                       | SURF-31 | `functionArguments`                                      |
| SURF-08 | `arrayEachEntryMatchesWithExample`                            | SURF-32 | `functionNamedArguments`                                 |
| SURF-09 | `arrayLength`                                                 | SURF-33 | `functionReturnValue`                                    |
| SURF-10 | `arrayStartsWith`                                             | SURF-34 | `functionThrownError` (with `message`, `errorInternals`) |
| SURF-11 | `objectEachKeyMatches`                                        | SURF-35 | `willSendHttpRequest`                                    |
| SURF-12 | `objectEachValueMatches`                                      | SURF-36 | `willReceiveHttpRequest`                                 |
| SURF-13 | `stringContaining`                                            | SURF-37 | `willCallFunction`                                       |
| SURF-14 | `stringPrefix`                                                | SURF-38 | `willCallFunctionWithNamedArguments`                     |
| SURF-15 | `stringSuffix`                                                | SURF-39 | `willCallThrowingFunction`                               |
| SURF-16 | `stringifiedJson`                                             | SURF-40 | `willCallThrowingFunctionWithNamedArguments`             |
| SURF-17 | `base64Encoded`                                               | SURF-41 | `willReceiveFunctionCall`                                |
| SURF-18 | `uriEncodedString`                                            | SURF-42 | `willReceiveNamedArgumentsToFunctionCall`                |
| SURF-19 | `exactlyLike`                                                 | SURF-43 | `willReceiveFunctionCallAndThrow`                        |
| SURF-20 | `shapedLike`                                                  | SURF-44 | `willReceiveNamedArgumentsToFunctionCallAndThrow`        |
| SURF-21 | `and`                                                         | SURF-45 | `inState`                                                |
| SURF-22 | `namedMatch`                                                  | SURF-46 | `inStateWithVariables`                                   |
| SURF-23 | `referenceMatch`                                              |         |                                                          |
| SURF-24 | `withExample`, and `changeLogLevel` (the "log level" matcher) |         |                                                          |

Function interaction cases (SURF-37…44) include the optional
`invocationName`, `responseName`, `message` and `errorInternals` fields, where
the construct has them.

## FC: defining a contract as a function caller

The test code calls a mock function that ContractCase provides. The trigger
gets the mock from the interaction setup (the `functionHandle` mock setup
value), and calls it. FC interactions have no states, except FC-06.

| ID    | Name                                  | Definition                                                                                                                                                                                                                                                    | Trigger calls                                                   | Asserts                                                                                                                                               |
| ----- | ------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- |
| FC-01 | function with no arguments            | `willCallFunction` `zeroArgs`, args `[]`, returns `null`                                                                                                                                                                                                      | `zeroArgs()`                                                    | gives `null`                                                                                                                                          |
| FC-02 | function with literal arguments       | `willCallFunction` `concatenate`, args `['example', 2]`, returns `'example2'`                                                                                                                                                                                 | `concatenate('example', 2)`                                     | gives `'example2'`                                                                                                                                    |
| FC-03 | matcher in an argument                | `willCallFunction` `pageNumbers`, args `[anyInteger(2)]`, returns `'2 pages'`                                                                                                                                                                                 | `pageNumbers(2)`                                                | gives `'2 pages'`                                                                                                                                     |
| FC-04 | matcher nested inside an argument     | `willCallFunction` `containsBanana`, args `[{ one: arrayContains({ banana: 'yellow' }) }]`, returns `namedMatch('void', anyNull())`, `responseName: 'returns void'`. Without the response name, it clashes with FC-01's generated name `returns null`         | `containsBanana({ one: ['one', 'two', { banana: 'yellow' }] })` | gives `null`                                                                                                                                          |
| FC-05 | complex return value, `stripMatchers` | `willCallFunction` `complexReturn`, args `[anyInteger(2)]`, returns `{ a: { b: anyInteger(2) }, c: 'd' }`                                                                                                                                                     | `complexReturn(2)`                                              | gives `{ a: { b: 2 }, c: 'd' }`, which equals `stripMatchers` of the return value (and, where the language has typed stripping, of the typed variant) |
| FC-06 | states on a function interaction      | states `The map is not null`, `The key 'foo' is set to 'bar'`. `willCallFunction` `keyValueStore`, args `['foo']`, returns `'bar'`                                                                                                                            | `keyValueStore('foo')`                                          | gives `'bar'`                                                                                                                                         |
| FC-07 | function that throws                  | `willCallThrowingFunction` `throwsError`, args `[]`, `errorClassName` = plain custom error                                                                                                                                                                    | `throwsError()`                                                 | rejecting. A function error whose `errorClassName` matches                                                                                            |
| FC-08 | function that throws error internals  | `willCallThrowingFunction` `throwsErrorWithInternals`, args `['example']`, `errorClassName` = error with internals, `errorInternals: shapedLike({ code: 123, detail: 'some detail' })`, `responseName: 'throwing an ErrorWithInternals with error internals'` | `throwsErrorWithInternals('example')`                           | a function error whose `errorClassName` matches, and whose `errorInternals` equals `{ code: 123, detail: 'some detail' }`                             |
| FC-09 | named invocation                      | `willCallFunctionWithNamedArguments` `namedArgs`, `invocationName: 'named args with name and count'`, args `[{ name: 'example', count: anyInteger(2) }]`, returns `'example2'`                                                                                | `namedArgs({ name: 'example', count: 2 })`                      | gives `'example2'`                                                                                                                                    |
| FC-10 | named invocation, throwing            | `willCallThrowingFunctionWithNamedArguments` `namedArgsThrows`, `invocationName: 'named args with name'`, args `[{ name: 'example' }]`, `errorClassName` = plain custom error, `message: stringContaining('went wrong')`                                      | `namedArgsThrows({ name: 'example' })`                          | a function error whose `errorClassName` matches                                                                                                       |

## FI: defining a contract as a function implementer

The test registers a real function with `registerFunction(handle, fn)`.
ContractCase calls it and checks the result. There is no trigger.

| ID    | Name                                 | Registered function                                                                                           | Definition                                                                                                                                                                                                  |
| ----- | ------------------------------------ | ------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| FI-01 | function with no arguments           | `NO ARG FUNCTION`: returns nothing                                                                            | `willReceiveFunctionCall`, args `[]`, returns `null`                                                                                                                                                        |
| FI-02 | function with literal arguments      | `HAS ARGS FUNCTION`: `(s, n) => s + n`                                                                        | `willReceiveFunctionCall`, args `['example', 2]`, returns `'example2'`                                                                                                                                      |
| FI-03 | matcher argument, invocation name    | `PAGE NUMBERS`: `(n) => n + ' pages'`                                                                         | `willReceiveNamedArgumentsToFunctionCall` (or `willReceiveFunctionCall` with `invocationName`), args `[anyInteger(2)]`, returns `'2 pages'`, `invocationName: 'page message'`                               |
| FI-04 | function that throws                 | `THROWING FUNCTION`: throws the plain custom error                                                            | `willReceiveFunctionCallAndThrow`, args `[]`, `errorClassName` = plain custom error                                                                                                                         |
| FI-05 | function that throws error internals | `THROWING FUNCTION WITH ERROR INTERNALS`: throws the error with internals, `code 123`, `detail 'some detail'` | `willReceiveFunctionCallAndThrow`, args `[]`, `errorInternals: shapedLike({ code: 123, detail: 'some detail' })`, `responseName: 'throwing an ErrorWithInternals with error internals'`                     |
| FI-06 | named invocation                     | `NAMED ARGS FUNCTION`: `({ name, count }) => name + count`                                                    | `willReceiveNamedArgumentsToFunctionCall`, `invocationName: 'named args with name and count'`, args `[{ name: 'example', count: anyInteger(2) }]`, returns `'example2'`                                     |
| FI-07 | named invocation, throwing           | `NAMED ARGS THROWING FUNCTION`: throws the plain custom error, message `something went wrong`                 | `willReceiveNamedArgumentsToFunctionCallAndThrow`, `invocationName: 'named args with name'`, args `[{ name: 'example' }]`, `errorClassName` = plain custom error, `message: stringContaining('went wrong')` |
| FI-08 | registered function arities          | one function for each arity the wrapper supports (Java: 0 to 7 arguments)                                     | one `willReceiveFunctionCall` for each, echoing its arguments joined with commas                                                                                                                            |

## HC: defining a contract as an HTTP client

ContractCase starts a mock server. The trigger points the
[example API client](#example-http-api-client) at the mock's `baseUrl`.

| ID    | Name                                    | States                                               | Request                                                                                                              | Response                                                                    | Trigger / asserts                                                                                                                                      |
| ----- | --------------------------------------- | ---------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------ |
| HC-01 | health check (named request)            | `Server is up`                                       | `namedMatch('Get health', { method: 'GET', path: '/health', headers: { accept: 'application/json' } })`              | `200`, `{ status: 'up' }`                                                   | `health()` gives `'up'`                                                                                                                                |
| HC-02 | any status (reference to named request) | `Server is up`                                       | `referenceMatch('Get health')`. Runs after HC-01 in the same contract                                                | `200`, `shapedLike({ status: 'whatever' })`                                 | `health()` gives `'whatever'`                                                                                                                          |
| HC-03 | not modified (two ordered states)       | `Server is up`, `With an active etag of abc123`      | `GET /health`, `accept: application/json`, `if-none-match: "abc123"`                                                 | `304`, no body                                                              | `healthIfNoneMatch('"abc123"')` gives `'not-modified'`                                                                                                 |
| HC-04 | down, any error status                  | `Server is down`                                     | `GET /health`                                                                                                        | `httpStatusCode(['4XX', '5XX'])`, no body                                   | rejecting. The API error                                                                                                                               |
| HC-05 | down, specific response                 | `Server is down`                                     | `GET /health`                                                                                                        | `503`, `{ status: 'down' }`                                                 | rejecting. The API error                                                                                                                               |
| HC-06 | array in a response                     | `Server is up`, `A user exists` `{ userId: '123' }`  | `GET /users/<userId>/tags` (path built as `stringPrefix('/users/', stringSuffix(stateVariable('userId'), '/tags'))`) | `200`, `{ tags: arrayEachEntryMatches(anyString('someTag')) }`              | `getUserTags(userId)` gives `['someTag']`. _New: needs a `tags` endpoint in both fixtures_                                                             |
| HC-07 | user by query: exists                   | `Server is up`, `A user exists` `{ userId: '123' }`  | `GET /users`, query `{ id: stateVariable('userId') }`                                                                | `200`, `{ userId: stateVariable('userId') }`                                | `getUserByQuery(<userId>)`. `stripMatchers(body)` equals `{ userId: '123' }`, and the user equals it                                                   |
| HC-08 | user by query: not found                | `Server is up`, `No users exist` `{ userId: '123' }` | as HC-07                                                                                                             | `404`, no body                                                              | rejecting. The user-not-found error                                                                                                                    |
| HC-09 | user by path: exists                    | `Server is up`, `A user exists` `{ userId: '123' }`  | `GET`, path `stringPrefix('/users/', stateVariable('userId'))`                                                       | `200`, `{ userId: stateVariable('userId'), name: anyString('john smith') }` | `getUserByPath(<userId>)`. `stripMatchers(body)` equals `{ userId: '123', name: 'john smith' }`, and the user equals it                                |
| HC-10 | user by path: not found                 | `Server is up`, `No users exist` `{ userId: '123' }` | as HC-09                                                                                                             | `404`, no body                                                              | rejecting. The user-not-found error                                                                                                                    |
| HC-11 | contract-written result                 | –                                                    | –                                                                                                                    | –                                                                           | the `endRecord()` result has the consumer and provider slugs of the suite's names, and two contract paths (main and hash), each ending in `.case.json` |
| HC-12 | auth header matchers                    | `Server is up`                                       | `GET /health`, headers `{ authorization: bearerTokenHeaderValue(anyString('token')) }`                               | `200`, `{ status: 'up' }`                                                   | `health()` with a bearer token gives `'up'`. _New: client needs an optional token_                                                                     |

## HS: defining a contract as an HTTP server

ContractCase sends real requests to the [example server](#example-http-server),
which runs inside the test. The suite config gives the
[state handlers](#states-and-state-handlers) and the server's
`baseUrlUnderTest` (in `mockConfig.http`). There are no triggers.

`HS-n` defines the same interaction as `HC-n`, using `willReceiveHttpRequest`,
with these exceptions:

- `HS-01` and `HS-02` use literal requests, without the named/reference
  match. Adding them changes the trigger group names that VER-07 and XL-04
  rely on, so do that in its own change, everywhere at once.
- `HS-09`'s body is `{ userId: stateVariable('userId') }` only.
- `HS-10` uses the literal path `stringPrefix('/users/', '123')`. This
  proves that a provider-driven interaction without a state variable keeps
  the literal value. VER-07 has a `"/users/123"` trigger group because of
  it.

| ID    | Mirrors | Kind      |     | ID    | Mirrors | Kind      |
| ----- | ------- | --------- | --- | ----- | ------- | --------- |
| HS-01 | HC-01   | success   |     | HS-07 | HC-07   | success   |
| HS-02 | HC-02   | success   |     | HS-08 | HC-08   | rejecting |
| HS-03 | HC-03   | success   |     | HS-09 | HC-09   | success   |
| HS-04 | HC-04   | rejecting |     | HS-10 | HC-10   | rejecting |
| HS-05 | HC-05   | rejecting |     | HS-12 | HC-12   | success   |
| HS-06 | HC-06   | success   |     |       |         |           |

## CFG: configuration and definition lifecycle

| ID     | Feature                                  | Setup                                                                                                                                                                                                                            | Asserts                                                                                              |
| ------ | ---------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------- |
| CFG-01 | contract with no interactions            | definer for `empty contract consumer` / `empty contract provider`, no interactions                                                                                                                                               | `endRecord()` fails: configuration error, code `NO_INTERACTIONS_DEFINED`                             |
| CFG-02 | `loadPlugins` + plugin matcher (definer) | `loadPlugins('@contract-case/test-plugin-fixture')`. `willCallFunction` `returnsPluginMatchedValue`, args `[]`, returns `{ '_case:matcher:type': 'test-fixture:default-export:Matcher' }`                                        | the trigger gives `'stripped-by-default-export'`                                                     |
| CFG-03 | plugin that isn't installed              | `loadPlugins('definitely-not-an-installed-plugin')`                                                                                                                                                                              | configuration error whose message contains the package name                                          |
| CFG-04 | `contractsToWrite: ['main']`             | one FC-01-style interaction, contract `Write Main Only` / `No Provider`                                                                                                                                                          | `endRecord()` reports exactly one contract path                                                      |
| CFG-05 | `contractsToWrite: ['hash']`             | as CFG-04, contract `Write Hash Only`                                                                                                                                                                                            | `endRecord()` reports exactly one contract path                                                      |
| CFG-06 | `changedContracts` default (`FAIL`)      | an interaction that differs from the contract on disk                                                                                                                                                                            | `endRecord()` fails: configuration error, code `OVERWRITE_CONTRACTS_NEEDED`                          |
| CFG-07 | many states don't interfere              | 23 interactions, each with state `The value is <n>`: `willCallFunction` `getValue`, args `[]`, returns `n`                                                                                                                       | each trigger gives `n`                                                                               |
| CFG-08 | `changedContracts: 'OVERWRITE'`          | as CFG-06, with `OVERWRITE`                                                                                                                                                                                                      | `endRecord()` succeeds, and the file on disk has the new interaction                                 |
| CFG-09 | `contractDir` (definer)                  | `contractDir` set to a temporary directory                                                                                                                                                                                       | every reported contract path is inside it                                                            |
| CFG-10 | `contractFilename`                       | `contractFilename` set to a temporary path                                                                                                                                                                                       | the main contract is written to exactly that path                                                    |
| CFG-11 | `adviceOverrides`                        | CFG-06 (an existing contract in a temporary directory, rewritten with a new interaction), with `adviceOverrides: { OVERWRITE_CONTRACTS_NEEDED: 'custom advice' }`. The core doesn't apply overrides to `NO_INTERACTIONS_DEFINED` | the error message contains `custom advice`                                                           |
| CFG-12 | `publish` reaches the core               | one interaction, `publish: 'ALWAYS'`, no broker URL (environment cleared)                                                                                                                                                        | `endRecord()` fails: configuration error, code `INVALID_CONFIG`. With `publish: 'NEVER'` it succeeds |
| CFG-13 | top-level `baseUrlUnderTest`             | HS-01, with `baseUrlUnderTest` set at the top level instead of in `mockConfig`                                                                                                                                                   | passes                                                                                               |
| CFG-14 | per-interaction config override          | HS-01, with the suite's `mockConfig.http.baseUrlUnderTest` pointing at a port where nothing listens, and the interaction's own config pointing at the real server. Write to a temporary directory with `OVERWRITE`               | passes (it fails with a connection error if the override is ignored)                                 |
| CFG-15 | config supplied by environment           | CFG-12, with the broker URL given by `CASE_BROKER_BASEURL` instead of config                                                                                                                                                     | the error is no longer `INVALID_CONFIG` about the missing base URL                                   |

## LOG: logging and result printing

These need a custom printer that records calls. Every wrapper must let users
supply one to both the definer and the verifier.

| ID     | Feature                   | Setup                                                                                                                                                                  | Asserts                                                                                                        |
| ------ | ------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------- |
| LOG-01 | `logLevel` (definer)      | FC-02 with `logLevel: 'debug'`, then with `logLevel: 'none'`                                                                                                           | the printer gets log calls at `debug`, and none at `none`                                                      |
| LOG-02 | `logLevel` (verifier)     | VER-01 with the same two levels                                                                                                                                        | as LOG-01                                                                                                      |
| LOG-03 | `printResults` (definer)  | FC-02 and ERR-04 with `printResults: true`, then `false`                                                                                                               | `true`: a test title for the pass, and a message error (`printMessageError`) for the failure. `false`: neither |
| LOG-04 | `printResults` (verifier) | VER-01 and VER-08 with `printResults: true`, then `false`                                                                                                              | as LOG-03                                                                                                      |
| LOG-05 | `changeLogLevel` matcher  | FC-02 with an argument wrapped in `changeLogLevel('maintainerDebug', …)` and `logLevel: 'none'` (on the definer side the return value is only stripped, never matched) | the printer gets log calls only while that matcher runs                                                        |

## ERR: errors and how they're reported

Each case asserts the exception type and, for configuration errors, the
error code. Where the error has a user-facing stack trace, it must name the
user's test file. ERR-01…06 and ERR-11…14 use an HTTP client contract
(`GET /health`). ERR-07…10 use a function implementer contract.

| ID     | Situation                                                                                     | Asserts                                                                                                                                               |
| ------ | --------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- |
| ERR-01 | trigger throws, in a success interaction                                                      | configuration error. The stack trace names the test file                                                                                              |
| ERR-02 | trigger throws, in a rejecting interaction, and `testErrorResponse` doesn't expect that error | expectations not met. The stack trace names the test file                                                                                             |
| ERR-03 | trigger fails an assertion, in a rejecting interaction                                        | configuration error. The stack trace names the test file                                                                                              |
| ERR-04 | `testResponse` fails an assertion                                                             | expectations not met. The stack trace names the test file                                                                                             |
| ERR-05 | trigger throws the framework's assertion error, in a success interaction                      | configuration error. The stack trace names the test file                                                                                              |
| ERR-06 | `endRecord()` after ERR-01…05                                                                 | expectations not met                                                                                                                                  |
| ERR-07 | registered function throws, but the contract says it returns                                  | expectations not met                                                                                                                                  |
| ERR-08 | registered function returns, but the contract says it throws                                  | expectations not met                                                                                                                                  |
| ERR-09 | `endRecord()` after ERR-07 and ERR-08                                                         | expectations not met                                                                                                                                  |
| ERR-10 | an interaction after `endRecord()`                                                            | configuration error                                                                                                                                   |
| ERR-11 | a state with no state handler, in a provider-driven definition                                | configuration error, code `MISSING_STATE_HANDLER`                                                                                                     |
| ERR-12 | `willSendHttpRequest` with no trigger                                                         | configuration error, code `MISSING_TRIGGER_FUNCTION`                                                                                                  |
| ERR-13 | a trigger with no test response                                                               | configuration error, code `MISSING_TEST_FUNCTION`. Both wrappers currently throw `INVALID_CONFIG` before the core sees it; decide which code is right |
| ERR-14 | `willReceiveFunctionCall` for a handle that isn't registered                                  | configuration error, code `MISSING_REGISTERED_FUNCTION`                                                                                               |

## VER: verifying contracts

| ID     | Feature                                 | Verifies | Setup                                                                                                                                                                                                                                                                                                              | Asserts                                                                                                                                                   |
| ------ | --------------------------------------- | -------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------- |
| VER-01 | `registerFunction` on the verifier      | FC       | `throwOnFail: true`. Registers every FC function. `complexReturn` gives `b: 10`, which proves the matcher. `throwsErrorWithInternals` throws `code 456` and a different `detail`, which proves only the shape is checked. State handlers for FC-06                                                                 | passes                                                                                                                                                    |
| VER-02 | config in the verifier's constructor    | FC       | as VER-01, with state handlers and `throwOnFail` in the constructor config, and no per-run config                                                                                                                                                                                                                  | passes                                                                                                                                                    |
| VER-03 | prepared verification and its result    | FC       | as VER-01, via prepare → run each prepared test → close                                                                                                                                                                                                                                                            | at least one contract. The result has consumer and provider slugs and names, a contract path, `metadata['_case.version']`, and compatibility `COMPATIBLE` |
| VER-04 | trigger groups for function contracts   | FI       | `throwOnFail: true`. A trigger group per FI interaction, `An invocation of <HANDLE>(<args>)` (and `page message` for FI-03). Success responses under both `returns <x>` and `returning <x>`. Error responses check `errorClassName`, and for FI-05 that `errorInternals` has a number `code` and a string `detail` | passes                                                                                                                                                    |
| VER-05 | state handlers against a real server    | HC       | the example server, `baseUrlUnderTest`, the state handlers (with setup, teardown and returned variables)                                                                                                                                                                                                           | passes                                                                                                                                                    |
| VER-06 | state handlers in the base config       | HC       | as VER-05, with state handlers given to the constructor, not per run                                                                                                                                                                                                                                               | passes                                                                                                                                                    |
| VER-07 | trigger groups for HTTP contracts       | HS       | a trigger group for every request description in the wrapper's own HS contract. Success responses under both `returns …` and `…`                                                                                                                                                                                   | passes                                                                                                                                                    |
| VER-08 | `throwOnFail: false`                    | FC       | `contractDir: verifiable-contracts`, wrongly behaving functions, no-op state handlers, prepared verification                                                                                                                                                                                                       | doesn't throw. The result's compatibility is `INCOMPATIBLE`                                                                                               |
| VER-09 | missing state handlers                  | FC       | `contractDir: verifiable-contracts`, no state handlers, `throwOnFail: true`                                                                                                                                                                                                                                        | configuration error, code `MISSING_STATE_HANDLER`                                                                                                         |
| VER-10 | many states don't interfere             | RS       | `getValue` gives the current value. 23 handlers `The value is <n>` set it                                                                                                                                                                                                                                          | passes                                                                                                                                                    |
| VER-11 | as VER-10, via prepared verification    | RS       | as VER-10, via prepare and run                                                                                                                                                                                                                                                                                     | passes                                                                                                                                                    |
| VER-12 | `loadPlugins` (verifier)                | PL       | loads the fixture plugin. `returnsPluginMatchedValue` gives a value that differs from the example                                                                                                                                                                                                                  | passes                                                                                                                                                    |
| VER-13 | `availableContractDescriptions`         | –        | a `contractDir` holding the FC and FI contracts, and `providerName` set (the connector requires it)                                                                                                                                                                                                                | lists exactly the pair for that provider, and not the other                                                                                               |
| VER-14 | filtering by consumer and provider name | FC       | a `contractDir` holding several contracts, filtered to FC's consumer and provider                                                                                                                                                                                                                                  | only FC's interactions run (count the tests prepared)                                                                                                     |
| VER-15 | per-run config overrides                | FC       | constructor config with `throwOnFail: false`, overridden per run to `true`, against `verifiable-contracts`                                                                                                                                                                                                         | the run throws                                                                                                                                            |
| VER-16 | function not registered at verification | FC       | as VER-01, without registering `concatenate`                                                                                                                                                                                                                                                                       | configuration error, code `MISSING_REGISTERED_FUNCTION`                                                                                                   |

**Why both `returns X` and `X`?** Response descriptions changed between
ContractCase versions, so contracts on the broker can have either.
Registering both keeps older contracts verifiable.

## XL: cross-language verification

Each wrapper verifies the **reference contracts** written by another
language (today, Jest's `case-contracts/`). These cases use the same setup
as the matching VER case, with `contractDir` pointing at the reference
contracts. This is the strongest parity check there is: if Java can verify
what Jest wrote, the two agree on behaviour, not just on API.

The reference wrapper itself is N/A for XL. When Jest's contracts are
missing a feature, the reference moves to whichever wrapper is complete.

Function contracts that throw (FC-07, FC-08, FC-10, FI-04, FI-05, FI-07)
record the language's own error class name, so another language can't
verify them as they stand. XL-01 and XL-02 leave those interactions out
until error class names have a language-neutral form.

| ID    | Verifies the reference … | Same setup as |
| ----- | ------------------------ | ------------- |
| XL-01 | FC contract              | VER-01        |
| XL-02 | FI contract              | VER-04        |
| XL-03 | HC contract              | VER-05        |
| XL-04 | HS contract              | VER-07        |

## BRK: broker integration

These use the shared fake broker.

| ID     | Feature                                     | Setup                                                         | Asserts                                                                  |
| ------ | ------------------------------------------- | ------------------------------------------------------------- | ------------------------------------------------------------------------ |
| BRK-01 | publish with `brokerCiAccessToken`          | FC-02, `publish: 'ALWAYS'`, fake broker URL, token            | the broker gets the contract, with `Authorization: Bearer <token>`       |
| BRK-02 | publish with `brokerBasicAuth`              | as BRK-01, with basic auth                                    | the broker gets `Authorization: Basic …` with those credentials          |
| BRK-03 | `autoVersionFrom`                           | as BRK-01, with `GIT_SHA`, then `TAG`                         | the published consumer version comes from the git SHA, then from the tag |
| BRK-04 | verify contracts downloaded from the broker | VER-01, with no `contractDir`, and the fake broker serving FC | passes                                                                   |
| BRK-05 | publish verification results                | BRK-04, with `publish: 'ALWAYS'`                              | the broker gets a verification result                                    |

---

## Feature inventory

This maps every feature from the [sources of truth](#where-the-feature-set-comes-from)
to the cases that exercise it. Add a row whenever a source gains a feature.

| Feature                                                   | Source                | Cases                                                                                        |
| --------------------------------------------------------- | --------------------- | -------------------------------------------------------------------------------------------- |
| `providerName`, `consumerName`                            | config                | every suite. CFG-14, VER-14                                                                  |
| `logLevel`                                                | config                | LOG-01, LOG-02                                                                               |
| `contractDir`                                             | config                | CFG-09, VER-08, VER-13, XL-\*                                                                |
| `contractFilename`                                        | config                | CFG-10                                                                                       |
| `contractsToWrite`                                        | config                | CFG-04, CFG-05                                                                               |
| `changedContracts`                                        | config                | CFG-06, CFG-08                                                                               |
| `publish`                                                 | config                | CFG-12, BRK-01, BRK-05                                                                       |
| `brokerBaseUrl`, `brokerCiAccessToken`, `brokerBasicAuth` | config                | BRK-01, BRK-02, CFG-15                                                                       |
| `autoVersionFrom`                                         | config                | BRK-03                                                                                       |
| `printResults`                                            | config                | LOG-03, LOG-04                                                                               |
| `throwOnFail`                                             | config                | VER-01, VER-08, VER-15                                                                       |
| `stateHandlers` (setup, teardown, returned variables)     | config                | HS-\*, VER-01, VER-05, VER-06, VER-10                                                        |
| `triggers` (trigger groups)                               | config                | VER-04, VER-07                                                                               |
| `trigger` / `testResponse` / `testErrorResponse`          | config                | FC-\*, HC-\*                                                                                 |
| `baseUrlUnderTest` (top level)                            | config                | CFG-13                                                                                       |
| `mockConfig`                                              | config                | HS-\*, VER-05, CFG-14                                                                        |
| `adviceOverrides`                                         | config                | CFG-11                                                                                       |
| per-interaction config                                    | config                | CFG-14                                                                                       |
| `testRunId` (generated by the wrapper, never exposed)     | config                | every suite (see [AddingDsl.md](./AddingDsl.md))                                             |
| begin and end definition (`endRecord`)                    | `DefinitionRequest`   | HC-11, CFG-01, CFG-04, CFG-05                                                                |
| `runInteraction` / `runRejectingInteraction`              | `DefinitionRequest`   | FC, FI, HC, HS                                                                               |
| `stripMatchers`                                           | `DefinitionRequest`   | FC-05, HC-07, HC-09                                                                          |
| `loadPlugins` (definer, verifier)                         | both requests         | CFG-02, CFG-03, VER-12                                                                       |
| `registerFunction` (definer, verifier)                    | both requests         | FI-\*, VER-01, VER-16, ERR-14                                                                |
| `availableContractDescriptions`                           | `VerificationRequest` | VER-13                                                                                       |
| prepare, run and close verification, with result          | `VerificationRequest` | VER-03, VER-08, VER-11                                                                       |
| state handler callback                                    | `ContractResponse`    | HS-\*, VER-05, ERR-11                                                                        |
| trigger callback                                          | `ContractResponse`    | FC, HC, VER-04, VER-07                                                                       |
| registered function callback                              | `ContractResponse`    | FI, VER-01                                                                                   |
| log callback                                              | `ContractResponse`    | LOG-01, LOG-02, LOG-05                                                                       |
| print match error, message error and test title callbacks | `ContractResponse`    | LOG-03, LOG-04                                                                               |
| every matcher, interaction and state                      | DSL declarations      | SURF-\*                                                                                      |
| `ContractCaseConfigurationError` and error codes          | errors                | CFG-01, CFG-06, CFG-12, ERR-\*, VER-09, VER-16                                               |
| `ContractCaseExpectationsNotMet`                          | errors                | ERR-02, ERR-04, ERR-06…09                                                                    |
| `FunctionCompletedExceptionally` (+ `errorInternals`)     | errors                | FC-07, FC-08, VER-04                                                                         |
| user-facing stack trace                                   | errors                | ERR-01…05                                                                                    |
| `ContractCaseCoreError`                                   | errors                | **none.** A core crash can't be triggered on purpose yet. Needs a test hook in the connector |

---

## Implementing a new language wrapper

Read [AddingDsl.md](./AddingDsl.md) first, for the hard rules and the
connector mapping. Then work through the spec in this order. Each milestone
builds on the one before.

1. **Plumbing.** Start the connector, then map config and errors. _Done when:_
   CFG-01 passes, which proves the round trip and the error-code mapping.
2. **DSL surface.** Generate or write every construct. _Done when:_ SURF-\*
   passes.
3. **Function caller.** Definer, triggers, test responses, `stripMatchers`.
   _Done when:_ FC-\* passes.
4. **Function implementer.** `registerFunction` on the definer, and the
   function callback. _Done when:_ FI-\* passes.
5. **Verification.** Verifier, state handlers, trigger groups, prepared
   verification. _Done when:_ VER-01…04, VER-08…11 and VER-13…16 pass.
6. **HTTP.** Build the example client and server fixtures. _Done when:_
   HC-\*, HS-\*, VER-05…07 and XL-\* pass.
7. **Configuration and printing.** _Done when:_ CFG-\* and LOG-\* pass.
8. **Errors.** _Done when:_ ERR-\* passes.
9. **Plugins and broker.** _Done when:_ CFG-02, CFG-03, VER-12 and BRK-\*
   pass.
10. **Documentation.** Add the `example-extract` markers (see
    [Documentation examples](#documentation-examples)), and add the
    language's tab to the docs site.

A wrapper is ready to release when every case in its checklist column is ✅
(or N/A with an accepted reason). Add the column to the checklist at the
start of milestone 1, with every case ❌, and update it as you go.

---

## Documentation examples

The documentation site imports snippets from
`packages/documentation/docs/examples/generated/`. These are made by
[`example-extractor`](https://www.npmjs.com/package/example-extractor) (`npm run update-docs`
at the repo root), which copies code between these comment markers:

```
// example-extract <tag>     start a snippet, written to <tag>.<ext>.mdx
// ignore-extract            stop copying (boilerplate)
// end-ignore                start copying again
// end-example               end the snippet
```

**Today, none of the snippets run.** The TypeScript snippets are in Jest's
`src/__tests__/documentation/*.spec-norun.ts`, which Jest doesn't match. The
Java snippets are in `src/test/java/.../documentation/`, in classes with no
`@Test` methods. They compile, but nothing checks that they behave.

**The goal** is for every snippet to sit inside a test that runs, so a broken
example fails the build:

1. Move a snippet's markers into the test for the case it shows, and delete
   the `norun` copy. Use `ignore-extract` / `end-ignore` to hide fixtures and
   framework boilerplate.
2. If a snippet only teaches something (for example, it uses the state
   `A user with id "foo" exists`), change it to use the canonical fixtures,
   or add a spec case for it.
3. Extract each snippet from exactly **one** wrapper per docs tab. For
   TypeScript, that's Jest. Vitest still implements the case, just without
   markers.
4. Every language extracts **every** tag. A tag missing in one language means
   a docs tab that is missing. Today `_function-receiver-marshaller`,
   `_verify-register-marshaller` and `_end-record` are Java-only. Either make
   them language-neutral topics with a version in each language, or document
   why they don't apply.
5. Snippets with no test behind them are only allowed for type declarations
   (like `_trigger-type`).

| Tag                                           | Shows                                          | Fed by               |
| --------------------------------------------- | ---------------------------------------------- | -------------------- |
| `_creating-a-contract`                        | definer setup                                  | HC suite setup       |
| `_defining-an-example`                        | a plain `willSendHttpRequest`                  | HC-09                |
| `_defining-an-example-config`                 | trigger and test response                      | HC-09                |
| `_defining-an-example-states`                 | an interaction with states                     | HC-09                |
| `_defining-states`                            | a list of states                               | HC-07                |
| `_defining-states-order`                      | the order states run in                        | HC-03                |
| `_matchers-intro`                             | `anyString` in a body                          | HC-09                |
| `_matchers-state-no-vars`                     | state without variables                        | HC-07                |
| `_matchers-state-with-vars`                   | state with variables                           | HC-07                |
| `_matchers-state-vars-complete`               | a full interaction with state variables        | HC-09                |
| `_state-variables`                            | `inStateWithVariables`                         | HC-07                |
| `_state-matchers`                             | `stringPrefix` + `stateVariable` in a path     | HC-09                |
| `_trigger-http-client`                        | a trigger reading a state variable             | HC-09                |
| `_trigger-type`                               | the trigger type                               | – (type declaration) |
| `_end-record`                                 | `endRecord()`                                  | HC-11                |
| `_function-caller-define`                     | `willCallFunction`                             | FC-02                |
| `_function-caller-throwing`                   | `willCallThrowingFunction`                     | FC-07                |
| `_function-caller-throwing-error-internals`   | `errorInternals`                               | FC-08                |
| `_function-receiver-define`                   | `willReceiveFunctionCall` + `registerFunction` | FI-02                |
| `_function-receiver-marshaller`               | marshalling arguments                          | FI-03                |
| `_function-receiver-throwing`                 | `willReceiveFunctionCallAndThrow`              | FI-04                |
| `_function-receiver-throwing-error-internals` | throwing with `errorInternals`                 | FI-05                |
| `_http-server-state-handlers`                 | server state handlers                          | HS suite setup       |
| `_http-server-config`                         | `baseUrlUnderTest` + state handlers            | HS suite setup       |
| `_http-server-interactions`                   | `willReceiveHttpRequest`                       | HS-01                |
| `_verify-register-functions`                  | `registerFunction` on a verifier               | VER-01               |
| `_verify-register-marshaller`                 | marshalling in a registered function           | VER-01               |
| `_verify-trigger-groups`                      | trigger groups                                 | VER-07               |
| `_verify-trigger-state-variables`             | a trigger group reading a state variable       | VER-07               |
| `_verifying-state-handlers`                   | state handlers at verification                 | VER-05               |
