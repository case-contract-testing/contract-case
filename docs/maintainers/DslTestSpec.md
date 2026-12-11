# User-facing DSL test specification

This is the canonical list of tests that **every user-facing DSL package** must
implement. Right now those packages are:

| Package                                   | Language / framework | Test location                              |
| ----------------------------------------- | -------------------- | ------------------------------------------ |
| `@contract-case/contract-case-jest`       | TypeScript / Jest    | `packages/contract-case-dsl-js-jest/src`   |
| `@contract-case/contract-case-vitest`     | TypeScript / Vitest  | `packages/contract-case-dsl-js-vitest/src` |
| `io.contract-testing.contractcase` (Java) | Java / JUnit 5       | `packages/dsl-java/src/test/java`          |

Use the [checklist](./DslTestChecklist.md) to see which cases each package
implements, and where.

## Why this exists

The DSL packages are thin. All of the behaviour lives in the core, and the
packages only map it into each language (see [AddingDsl.md](./AddingDsl.md)).
That means the DSL tests are really testing two things:

1. That every feature of the core can be reached from every language, with the
   same behaviour. A case that is missing from one package is a feature we
   can't prove works in that language.
2. That the examples we show users really work. The code snippets in the
   documentation site should come from these tests (see
   [Documentation examples](#documentation-examples)), so a broken example
   becomes a failing test.

## Rules

- **Every case listed here exists in every package**, unless it is marked
  _N/A_ for that package in the checklist, with a reason. "We haven't got
  round to it" is not a reason to mark something N/A. It's a gap, and it shows
  as ❌ in the checklist.
- **Case IDs are stable.** Never renumber or reuse an ID. If a case is
  retired, mark it as _Retired_ here and leave the ID in place.
- **Put the case ID in the test name**, so you can find a case by searching for
  its ID, and so the checklist can be checked by a script later. For example:
  - Jest / Vitest: `it('[FC-02] returns the concatenation of its arguments', ...)`
  - JUnit: `@DisplayName("[FC-02] returns the concatenation of its arguments")`,
    or the ID in the method name's Javadoc if the test is a loop or a
    multi-step test.
- **The interactions must match across languages.** Function names, arguments,
  state names, state variables, request paths and response bodies are fixed by
  this spec, so the contracts each language writes have the same interactions.
  This is what will let any language's verifier check any other language's
  contract (`VER-07` does this already: the Java verifier checks the Jest
  contract). Consumer and provider names _are_ language-specific (see
  [Contracts](#contracts)), so the packages don't overwrite each other's
  contracts on the broker.
- **Language-specific names are allowed only where the language demands it.**
  The only one today is exception class names (see [Fixtures](#fixtures)).
- **Package-specific tests are fine,** but they don't belong in this spec.
  Examples are the Vitest dist smoke test and the Java connector mapper unit
  tests. The checklist lists them separately.
- **To change a case**, update this file and the checklist in the same pull
  request. Mark the case ❌ (or ⚠️) for every package you haven't updated yet.

## Terminology

These terms follow the [ubiquitous language glossary](../../UBIQUITOUS_LANGUAGE.md).

| Term in this spec     | Jest / Vitest                                   | Java                                                         |
| --------------------- | ----------------------------------------------- | ------------------------------------------------------------ |
| define harness        | `defineContract(config, (contract) => …)`       | `new ContractDefiner(config)` + `endRecord()` in `@AfterAll` |
| verify harness        | `verifyContract(config, (verifier) => …)`       | `new ContractVerifier(config)` + `runVerification(…)`        |
| success interaction   | `contract.runInteraction(…)`                    | `contract.runInteraction(…)`                                 |
| rejecting interaction | `contract.runRejectingInteraction(…)`           | `contract.runThrowingInteraction(…)`                         |
| trigger               | `trigger`                                       | `withTrigger` / `Trigger<T>`                                 |
| test response         | `testResponse` / `testErrorResponse`            | `withTestResponse` / `withTestErrorResponse`                 |
| trigger groups        | `new TriggerGroupMap().addTriggerGroup(…)`      | `new TriggerGroups().addTriggerGroup(new TriggerGroup<>(…))` |
| function error        | `FunctionCompletedExceptionally`                | `FunctionCompletedExceptionally`                             |
| configuration error   | `ContractCaseConfigurationError` (error `name`) | `ContractCaseConfigurationError`                             |
| expectations not met  | `ContractCaseExpectationsNotMet` (error `name`) | `ContractCaseExpectationsNotMet`                             |

**Asserting on failures in JS.** The `defineContract` / `verifyContract`
harnesses call `endRecord()` in an `afterAll`. So for cases where `endRecord()`
or an interaction is _expected_ to fail (`CFG-01`, `CFG-03`, `CFG-06`, `ERR-*`,
`VER-08`, `VER-09`), use `ContractCaseDefiner` / `ContractCaseVerifier`
directly and assert on the rejected promise. `index.no.interactions.define.spec.ts`
shows how.

## Fixtures

Every package needs the same small set of fixtures, written in its own
language.

### Exception / error classes

| Role                 | TypeScript           | Java               | Properties                                     |
| -------------------- | -------------------- | ------------------ | ---------------------------------------------- |
| Plain custom error   | `CustomError`        | `CustomException`  | message only                                   |
| Error with internals | `ErrorWithInternals` | `ComplexException` | `code: number`, `detail: string`, plus message |

> Java's `ComplexException` should be renamed `ErrorWithInternalsException`, so
> the role is clear from the name. The rename is tracked in the checklist.

### Example HTTP API client

This is the "code under test" for the HTTP client cases. Each package has its
own version (`__tests__/client/http.ts` in JS, `test/httpclient/implementation/YourApiClient.java`
in Java). It must behave like this:

| Method                    | Request                                     | On success                            | On failure                                                                                                    |
| ------------------------- | ------------------------------------------- | ------------------------------------- | ------------------------------------------------------------------------------------------------------------- |
| `health()`                | `GET /health`, `accept: application/json`   | the `status` string from the body     | non-2xx: throws `ApiError` (JS) / an exception with message `The server is not ready` (Java)                  |
| `healthIfNoneMatch(etag)` | as `health()`, plus `if-none-match: <etag>` | `304` gives the string `not-modified` | as `health()`                                                                                                 |
| `getUserByQuery(id)`      | `GET /users?id=<id>`                        | the user object                       | `404`: throws `UserNotFoundConsumerError` (JS) / `UserNotFoundException` with message `User not found` (Java) |
| `getUserByPath(id)`       | `GET /users/<id>`                           | the user object                       | as `getUserByQuery`                                                                                           |

### Example HTTP server

This is the "code under test" for the HTTP server cases (`HS-*`, `VER-05`,
`VER-06`). It has injectable dependencies so that state handlers can control
it:

- `healthService.ready(): boolean`. If false, `GET /health` returns `503`
  with body `{ "status": "down" }`.
- `healthService.etag(): string | undefined`. If set, and the request's
  `if-none-match` header equals it, `GET /health` returns `304`.
- `userRepository.get(id): User | undefined`. Backs `GET /users?id=` and
  `GET /users/:id`. Unknown IDs return `404`.

Java has no example server yet. See the checklist.

### States and state handlers

These are the canonical state names. A state handler for a server-side suite
must do this:

| State                           | Setup                                                | Teardown                   | Returns variables                                                                                             |
| ------------------------------- | ---------------------------------------------------- | -------------------------- | ------------------------------------------------------------------------------------------------------------- |
| `Server is up`                  | `ready()` returns true                               | –                          | –                                                                                                             |
| `Server is down`                | `ready()` returns false                              | –                          | –                                                                                                             |
| `With an active etag of abc123` | `etag()` returns `"abc123"` (with quotes)            | `etag()` returns undefined | –                                                                                                             |
| `A user exists`                 | `get('42')` returns `{ userId: '42', name: 'John' }` | `get` returns undefined    | `{ userId: '42' }`                                                                                            |
| `No users exist`                | `get` always returns undefined                       | –                          | `{ userId: '345' }` for define, `{ userId: '12' }` for verify (either value works, as long as no user has it) |
| `The map is not null`           | key-value store is an empty map                      | –                          | –                                                                                                             |
| `The key 'foo' is set to 'bar'` | key-value store has `foo → bar`                      | –                          | –                                                                                                             |
| `The value is <n>` (n = 0…22)   | `getValue()` returns `n`                             | –                          | –                                                                                                             |

The `A user exists` and `No users exist` interactions declare a default
`{ userId: '123' }` in the contract. The contract definer uses the default.
The verifier's state handler overrides it, which is what proves that state
variables work.

## Contracts

Each group of cases writes (or verifies) one contract. JS packages use the
names below. Java prefixes them with `Java` (for example
`Java Function Caller Example`), because it writes its contracts separately.

| Suite | Consumer (JS)             | Provider (JS)                | Written by | Verified by        |
| ----- | ------------------------- | ---------------------------- | ---------- | ------------------ |
| FC    | `function caller`         | `function execution`         | `FC-*`     | `VER-01`…`VER-03`  |
| FI    | `function execution`      | `function definer`           | `FI-*`     | `VER-04`           |
| HC    | `http response consumer`  | `http response provider`     | `HC-*`     | `VER-05`, `VER-06` |
| HS    | `http request consumer`   | `http request provider`      | `HS-*`     | `VER-07`           |
| RS    | `repeated state caller`   | `repeated state implementer` | `CFG-07`   | `VER-10`, `VER-11` |
| PL    | `plugin fixture consumer` | `plugin fixture provider`    | `CFG-02`   | `VER-12`           |

Any other contract a case needs (for example, the empty contract in `CFG-01`)
is named in the case.

---

## FC: defining a contract for a function caller (`willCallFunction`)

The test code calls a mock function that ContractCase provides. The trigger
gets the mock with `setup.getFunction(setup.mock.functionHandle)` (JS) or
`setupInfo.getFunction(setupInfo.getMockSetup("functionHandle"))` (Java), and
calls it.

Java's function boundary passes arguments and return values as JSON strings,
so its triggers serialise the arguments and parse the return value. That's
expected, and doesn't count as a divergence.

FC interactions have no states, except `FC-06`.

| ID    | Name                                   | Definition                                                                                                                                                                                                                                                          | Trigger calls                                                   | Asserts                                                                                                                                                               |
| ----- | -------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| FC-01 | function with no arguments             | `willCallFunction` `zeroArgs`, args `[]`, returns `null`                                                                                                                                                                                                            | `zeroArgs()`                                                    | return value is `null`                                                                                                                                                |
| FC-02 | function with literal arguments        | `willCallFunction` `concatenate`, args `['example', 2]`, returns `'example2'`                                                                                                                                                                                       | `concatenate('example', 2)`                                     | return value is `'example2'`                                                                                                                                          |
| FC-03 | matcher in an argument                 | `willCallFunction` `pageNumbers`, args `[anyInteger(2)]`, returns `'2 pages'`                                                                                                                                                                                       | `pageNumbers(2)`                                                | return value is `'2 pages'`                                                                                                                                           |
| FC-04 | matcher nested inside an argument      | `willCallFunction` `containsBanana`, args `[{ one: arrayContains({ banana: 'yellow' }) }]`, returns `namedMatch('void', anyNull())`                                                                                                                                 | `containsBanana({ one: ['one', 'two', { banana: 'yellow' }] })` | return value is `null`                                                                                                                                                |
| FC-05 | complex return value and stripMatchers | `willCallFunction` `complexReturn`, args `[anyInteger(2)]`, returns `{ a: { b: anyInteger(2) }, c: 'd' }`                                                                                                                                                           | `complexReturn(2)`                                              | result equals `{ a: { b: 2 }, c: 'd' }`, and equals `stripMatchers(returnValue)`. Java also checks the typed `stripMatchers(value, Class)` overload                   |
| FC-06 | states on a function interaction       | states `The map is not null`, `The key 'foo' is set to 'bar'`. `willCallFunction` `keyValueStore`, args `['foo']`, returns `'bar'`                                                                                                                                  | `keyValueStore('foo')`                                          | return value is `'bar'`                                                                                                                                               |
| FC-07 | function that throws                   | `willCallThrowingFunction` `throwsError`, args `[]`, `errorClassName` = plain custom error class                                                                                                                                                                    | `throwsError()`                                                 | rejecting interaction. Error is `FunctionCompletedExceptionally` with `errorClassName` equal to the class name                                                        |
| FC-08 | function that throws error internals   | `willCallThrowingFunction` `throwsErrorWithInternals`, args `['example']`, `errorClassName` = error-with-internals class, `errorInternals: shapedLike({ code: 123, detail: 'some detail' })`, `responseName: 'throwing an ErrorWithInternals with error internals'` | `throwsErrorWithInternals('example')`                           | error is `FunctionCompletedExceptionally`, `errorClassName` matches, and `errorInternals` equals `{ code: 123, detail: 'some detail' }` (the mock throws the example) |

## FI: defining a contract for a function implementer (`willReceiveFunctionCall`)

The test registers a real function with `contract.registerFunction(handle, fn)`.
ContractCase calls it and checks the result. There is no trigger.

| ID    | Name                                 | Registered function                                                                                                     | Definition                                                                                                                                                                              |
| ----- | ------------------------------------ | ----------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| FI-01 | function with no arguments           | `NO ARG FUNCTION`: returns nothing / `null`                                                                             | `willReceiveFunctionCall`, args `[]`, returns `null`                                                                                                                                    |
| FI-02 | function with literal arguments      | `HAS ARGS FUNCTION`: `(s, n) => s + n`                                                                                  | `willReceiveFunctionCall`, args `['example', 2]`, returns `'example2'`                                                                                                                  |
| FI-03 | matcher argument and invocation name | `PAGE NUMBERS`: `(n) => n + ' pages'`                                                                                   | `willReceiveFunctionCall`, args `[anyInteger(2)]`, returns `'2 pages'`, `invocationName: 'page message'`                                                                                |
| FI-04 | function that throws                 | `THROWING FUNCTION`: throws the plain custom error                                                                      | `willReceiveFunctionCallAndThrow`, args `[]`, `errorClassName` = plain custom error class                                                                                               |
| FI-05 | function that throws error internals | `THROWING FUNCTION WITH ERROR INTERNALS`: throws the error-with-internals class with `code 123`, `detail 'some detail'` | `willReceiveFunctionCallAndThrow`, args `[]`, `errorInternals: shapedLike({ code: 123, detail: 'some detail' })`, `responseName: 'throwing an ErrorWithInternals with error internals'` |

## HC: defining a contract for an HTTP client (`willSendHttpRequest`)

ContractCase starts a mock HTTP server. The trigger points the
[example API client](#example-http-api-client) at `setup.mock.baseUrl` (JS) /
`setupInfo.getMockSetup("baseUrl")` (Java).

| ID    | Name                                           | States                                               | Request                                                                                                 | Response                                                                         | Trigger / asserts                                                                                                                                                                                                                                                                                                            |
| ----- | ---------------------------------------------- | ---------------------------------------------------- | ------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| HC-01 | health check (named request)                   | `Server is up`                                       | `namedMatch('Get health', { method: 'GET', path: '/health', headers: { accept: 'application/json' } })` | `200`, body `{ status: 'up' }`                                                   | `health()` returns `'up'`                                                                                                                                                                                                                                                                                                    |
| HC-02 | any health status (reference to named request) | `Server is up`                                       | `referenceMatch('Get health')`. Must run after HC-01 in the same contract                               | `200`, body `shapedLike({ status: 'whatever' })`                                 | `health()` returns `'whatever'`                                                                                                                                                                                                                                                                                              |
| HC-03 | health not modified (two states)               | `Server is up`, `With an active etag of abc123`      | `GET /health`, headers `accept: application/json`, `if-none-match: "abc123"`                            | `304`, no body                                                                   | `healthIfNoneMatch('"abc123"')` returns `'not-modified'`                                                                                                                                                                                                                                                                     |
| HC-04 | server down, any error status                  | `Server is down`                                     | `GET /health`                                                                                           | status `httpStatus(['4XX', '5XX'])`, no body                                     | rejecting. Error is the API error                                                                                                                                                                                                                                                                                            |
| HC-05 | server down, specific response                 | `Server is down`                                     | `GET /health`                                                                                           | `503`, body `{ status: 'down' }`                                                 | rejecting. Error is the API error                                                                                                                                                                                                                                                                                            |
| HC-06 | _Reserved_                                     |                                                      |                                                                                                         |                                                                                  |                                                                                                                                                                                                                                                                                                                              |
| HC-07 | user by query: exists (state variable)         | `Server is up`, `A user exists` `{ userId: '123' }`  | `GET /users`, query `{ id: stateVariable('userId') }`                                                   | `200`, body `{ userId: stateVariable('userId') }`                                | `getUserByQuery(getStateVariable('userId'))`. Asserts `stripMatchers(body)` equals `{ userId: '123' }`, and the user equals it                                                                                                                                                                                               |
| HC-08 | user by query: not found                       | `Server is up`, `No users exist` `{ userId: '123' }` | as HC-07                                                                                                | `404`, no body                                                                   | rejecting. Error is the user-not-found error                                                                                                                                                                                                                                                                                 |
| HC-09 | user by path: exists (matcher in path)         | `Server is up`, `A user exists` `{ userId: '123' }`  | `GET`, path `stringPrefix('/users/', stateVariable('userId'))`                                          | `200`, body `{ userId: stateVariable('userId'), name: anyString('john smith') }` | `getUserByPath(getStateVariable('userId'))`. Asserts `stripMatchers(body)` equals `{ userId: '123', name: 'john smith' }`, and the user equals it                                                                                                                                                                            |
| HC-10 | user by path: not found                        | `Server is up`, `No users exist` `{ userId: '123' }` | as HC-09                                                                                                | `404`, no body                                                                   | rejecting. Error is the user-not-found error                                                                                                                                                                                                                                                                                 |
| HC-11 | contract-written result                        | –                                                    | –                                                                                                       | –                                                                                | After the suite, the result of `endRecord()` (Java) or the `defineContract` completion callback (JS) has consumer slug `http-response-consumer`, provider slug `http-response-provider` (Java: `java-example-http-client` / `java-example-http-server`), and two contract paths (main and hash), each ending in `.case.json` |

> **HC-02 is blocked in JS:** `@contract-case/contract-case-dsl-js` doesn't
> export a `referenceMatch` matcher yet, though `case-definition-dsl` has
> `ReferenceMatch` and Java exposes it. Add it to
> `contract-case-dsl-js/src/boundaries/dsl/Matchers/meta.ts` first.
>
> HC-06 is reserved for an array matcher case (`arrayEachEntryMatches`).
> Java has one today (`tags` in its HC-09). If we keep it, it becomes a
> separate interaction here, and the example server and clients need a `tags`
> field.

## HS: defining a contract for an HTTP server (`willReceiveHttpRequest`)

ContractCase sends real requests to the [example server](#example-http-server),
which runs inside the test. The suite config gives the `stateHandlers` from
[States](#states-and-state-handlers) and
`mockConfig.http.baseUrlUnderTest` (JS) / the equivalent Java config. There
are no triggers.

`HS-n` defines the same interaction as `HC-n`, but with
`willReceiveHttpRequest`, and with these differences:

- `HS-02` uses the literal request `GET /health` instead of a reference
  match. (Changing it to a reference match would change the trigger group
  names in `VER-07`. Do that in a separate change.)
- `HS-10` uses the literal path `stringPrefix('/users/', '123')` instead of a
  state variable. This proves that a provider-driven contract without a state
  variable gets the literal ID. `VER-07` has a trigger group for
  `"/users/123"` because of it.
- `HS-01` doesn't need the named match yet, for the same reason as `HS-02`.

| ID    | Mirrors | Interaction kind                                            |
| ----- | ------- | ----------------------------------------------------------- |
| HS-01 | HC-01   | success                                                     |
| HS-02 | HC-02   | success                                                     |
| HS-03 | HC-03   | success                                                     |
| HS-04 | HC-04   | rejecting                                                   |
| HS-05 | HC-05   | rejecting                                                   |
| HS-07 | HC-07   | success                                                     |
| HS-08 | HC-08   | rejecting                                                   |
| HS-09 | HC-09   | success. Body is `{ userId: stateVariable('userId') }` only |
| HS-10 | HC-10   | rejecting                                                   |

## CFG: definition configuration and lifecycle

| ID     | Name                               | Setup                                                                                                                                                                                                             | Asserts                                                                                                   |
| ------ | ---------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------- |
| CFG-01 | contract with no interactions      | definer for `empty contract consumer` / `empty contract provider`, no interactions                                                                                                                                | `endRecord()` fails with a `ContractCaseConfigurationError` whose error code is `NO_INTERACTIONS_DEFINED` |
| CFG-02 | load a plugin and use its matcher  | `loadPlugins('@contract-case/test-plugin-fixture')` before the interactions. `willCallFunction` `returnsPluginMatchedValue`, args `[]`, returns `{ '_case:matcher:type': 'test-fixture:default-export:Matcher' }` | trigger result is `'stripped-by-default-export'`                                                          |
| CFG-03 | load a plugin that isn't installed | `loadPlugins('definitely-not-an-installed-plugin')`                                                                                                                                                               | fails with `ContractCaseConfigurationError`, and the message contains the package name                    |
| CFG-04 | write the main contract only       | `contractsToWrite: ['main']`, one FC-01-style interaction, contract `Write Main Only` / `No Provider`                                                                                                             | the suite passes (and `endRecord()` reports one contract path)                                            |
| CFG-05 | write the hash contract only       | `contractsToWrite: ['hash']`, one FC-01-style interaction, contract `Write Hash Only` / `No Provider`                                                                                                             | the suite passes (and `endRecord()` reports one contract path)                                            |
| CFG-06 | changed contract without overwrite | define an interaction that differs from the contract already on disk, without `changedContracts: 'OVERWRITE'`                                                                                                     | `endRecord()` fails with `ContractCaseConfigurationError` code `OVERWRITE_CONTRACTS_NEEDED`               |
| CFG-07 | many states don't interfere        | 23 interactions, each with state `The value is <n>`, `willCallFunction` `getValue`, args `[]`, returns `n`                                                                                                        | each trigger returns `n`                                                                                  |

## ERR: failures during definition

These prove that each kind of user error gets the right exception type. The
Java versions also check that the user-facing stack trace points at the
user's test file. JS should do the same where the error exposes
`userFacingStackTrace`.

All of these use an HTTP client contract (`GET /health`), except `ERR-07`…`ERR-10`, which use a
function implementer contract.

| ID     | Name                                                       | Setup                                                                                              | Asserts                                                           |
| ------ | ---------------------------------------------------------- | -------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------- |
| ERR-01 | trigger throws in a success interaction                    | success interaction, trigger throws an ordinary exception                                          | `ContractCaseConfigurationError`. Stack trace names the test file |
| ERR-02 | trigger throws in a rejecting interaction                  | rejecting interaction (`503`), trigger throws an exception that `testErrorResponse` doesn't expect | `ContractCaseExpectationsNotMet`. Stack trace names the test file |
| ERR-03 | trigger fails an assertion in a rejecting interaction      | rejecting interaction, trigger fails an assertion before calling the API                           | `ContractCaseConfigurationError`. Stack trace names the test file |
| ERR-04 | `testResponse` assertion fails                             | success interaction, real trigger, `testResponse` asserts something false                          | `ContractCaseExpectationsNotMet`. Stack trace names the test file |
| ERR-05 | trigger throws an assertion error in a success interaction | success interaction, trigger throws the framework's assertion error                                | `ContractCaseConfigurationError`. Stack trace names the test file |
| ERR-06 | `endRecord()` after failed interactions                    | after ERR-01…ERR-05 on the same definer                                                            | `endRecord()` fails with `ContractCaseExpectationsNotMet`         |
| ERR-07 | implementer throws when the contract says it returns       | registered function throws, `willReceiveFunctionCall` expects a return value                       | `ContractCaseExpectationsNotMet`                                  |
| ERR-08 | implementer returns when the contract says it throws       | registered function returns, `willReceiveFunctionCallAndThrow` expects an error                    | `ContractCaseExpectationsNotMet`                                  |
| ERR-09 | `endRecord()` after failed implementer interactions        | after ERR-07 and ERR-08 on the same definer                                                        | `endRecord()` fails with `ContractCaseExpectationsNotMet`         |
| ERR-10 | interaction after `endRecord()`                            | run any interaction after ERR-09                                                                   | `ContractCaseConfigurationError`                                  |

## VER: verifying contracts

| ID     | Name                                                | Verifies | Setup                                                                                                                                                                                                                                                                                                                                                                                                                                                       | Asserts                                                                                                                                                                       |
| ------ | --------------------------------------------------- | -------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| VER-01 | verify a function contract by registering functions | FC       | `throwOnFail: true`. Registers every FC function: `zeroArgs`, `concatenate`, `pageNumbers`, `containsBanana`, `complexReturn` (returns `b: 10`, which proves the matcher), `keyValueStore` (reads the store), `throwsError` (throws plain error, message ignored), `throwsErrorWithInternals` (throws `code 456`, `detail` different, which proves only the shape is checked). State handlers for `The map is not null` and `The key 'foo' is set to 'bar'` | verification passes                                                                                                                                                           |
| VER-02 | state handlers and functions in the verifier config | FC       | As VER-01, but the state handlers (and `throwOnFail`) go in the verifier's constructor config, and verification runs with no per-run config                                                                                                                                                                                                                                                                                                                 | verification passes                                                                                                                                                           |
| VER-03 | prepared verification and its result                | FC       | As VER-01, using `prepareVerifications` → `runPreparedTest` for each test → `closePreparedVerification`                                                                                                                                                                                                                                                                                                                                                     | at least one contract. Result has consumer and provider slugs and names, a contract path, `metadata['_case.version']`, and compatibility `COMPATIBLE`                         |
| VER-04 | verify a function contract with triggers            | FI       | `throwOnFail: true`. One trigger group per FI interaction, named `An invocation of <HANDLE>(<args>)` (plus `page message` for FI-03). Success responses are registered under both `returns <x>` and `returning <x>`. Error responses check `errorClassName`, and for FI-05 that `errorInternals` has a number `code` and a string `detail`                                                                                                                  | verification passes                                                                                                                                                           |
| VER-05 | verify an HTTP client contract against a server     | HC       | starts the [example server](#example-http-server), `baseUrlUnderTest`, the state handlers from [States](#states-and-state-handlers) (with setup/teardown and returned variables)                                                                                                                                                                                                                                                                            | verification passes                                                                                                                                                           |
| VER-06 | state handlers in the verifier's base config        | HC       | As VER-05, but state handlers are given to the verifier's constructor, not per run                                                                                                                                                                                                                                                                                                                                                                          | verification passes                                                                                                                                                           |
| VER-07 | verify an HTTP server contract with trigger groups  | HS       | Trigger groups for every request description in the HS contract (see the jest `index.http.server.spec.verify.ts`). Success responses are registered under both `returns …` and `…`, and assert the same as the HC case                                                                                                                                                                                                                                      | verification passes. Java verifies the **Jest** HS contract (`../contract-case-dsl-js-jest/case-contracts/http-request-provider/`), which proves cross-language compatibility |
| VER-08 | failing verification with `throwOnFail: false`      | FC       | `contractDir: verifiable-contracts`, functions registered wrongly, every state handler a no-op, `throwOnFail: false`, prepared verification                                                                                                                                                                                                                                                                                                                 | doesn't throw. Result compatibility is `INCOMPATIBLE`                                                                                                                         |
| VER-09 | missing state handlers                              | FC       | `contractDir: verifiable-contracts`, no state handlers, `throwOnFail: true`                                                                                                                                                                                                                                                                                                                                                                                 | `ContractCaseConfigurationError`                                                                                                                                              |
| VER-10 | many states don't interfere (verify)                | RS       | `getValue` returns the current value. 23 state handlers `The value is <n>` set it. `runVerification`                                                                                                                                                                                                                                                                                                                                                        | verification passes                                                                                                                                                           |
| VER-11 | many states don't interfere (prepared verify)       | RS       | As VER-10, using `prepareVerification` + `runPreparedTest`                                                                                                                                                                                                                                                                                                                                                                                                  | verification passes                                                                                                                                                           |
| VER-12 | verify with a loaded plugin                         | PL       | `loadPlugins('@contract-case/test-plugin-fixture')`, registers `returnsPluginMatchedValue` returning a value that differs from the example                                                                                                                                                                                                                                                                                                                  | verification passes (the plugin's matcher accepts anything)                                                                                                                   |

**Why both `returns X` and `X`?** Response descriptions changed between
ContractCase versions, so contracts on the broker can have either. Registering
both keeps verification working against older contracts. If you add a
trigger group, register both forms until we decide to drop the old one.

---

## Documentation examples

The documentation site (`packages/documentation`) imports code snippets from
`packages/documentation/docs/examples/generated/`. These are made by
[`example-extractor`](https://www.npmjs.com/package/example-extractor) (`npm run update-docs` at the
repo root). It copies the code between these comment markers:

```
// example-extract <tag>     start of a snippet, written to <tag>.<ext>.mdx
// ignore-extract            stop copying (boilerplate)
// end-ignore                start copying again
// end-example               end of the snippet
```

**Today, none of the snippets run.** The TypeScript snippets are in
`packages/contract-case-dsl-js-jest/src/__tests__/documentation/*.spec-norun.ts`,
which Jest doesn't match. The Java snippets are in
`packages/dsl-java/src/test/java/io/contract_testing/contractcase/documentation/`,
and those classes have no `@Test` methods. They are compiled, so the API
calls type-check, but nothing checks that they behave.

**The goal** is for every snippet to sit inside a test that runs, so a broken
example fails the build. Steps to get there:

1. When a snippet shows the same interaction as a spec case, move the
   `example-extract` markers into that case's test, and delete the `norun`
   copy. Use `ignore-extract` / `end-ignore` to hide fixture code and
   test-framework boilerplate. Readers should see what they'd write.
2. When a snippet only teaches something (for example, `inState('A user with id "foo" exists')`),
   either change the snippet to use the canonical states and fixtures and
   move it into a test, or add a new spec case for it.
3. Snippets are extracted from **one** TypeScript package (Jest), because the
   docs show one TypeScript tab. Vitest still implements the case, but
   without markers. Otherwise two packages would write the same `.ts.mdx`
   file.
4. Only use snippets with no test behind them (like `_trigger-type`, which is
   a type declaration in `contract-case-dsl-js-internals`) when there's
   nothing to run.

The checklist has a row for each tag, showing which case should feed it.

| Tag                                           | Shows                                          | Should be fed by          | Notes                                                               |
| --------------------------------------------- | ---------------------------------------------- | ------------------------- | ------------------------------------------------------------------- |
| `_creating-a-contract`                        | define harness setup                           | HC suite setup            | Snippet uses `Example-Client` / `Example-Server`                    |
| `_defining-an-example`                        | a plain `willSendHttpRequest`                  | HC-09                     | Snippet uses literal `/users/foo`                                   |
| `_defining-an-example-config`                 | trigger and `testResponse`                     | HC-09                     |                                                                     |
| `_defining-an-example-states`                 | interaction with states                        | HC-09                     | Snippet uses state `A user with id "foo" exists`                    |
| `_defining-states`                            | a list of states                               | HC-07                     | as above                                                            |
| `_defining-states-order`                      | the order states run in                        | HC-03                     | as above                                                            |
| `_matchers-intro`                             | `anyString` in a body                          | HC-09                     |                                                                     |
| `_matchers-state-no-vars`                     | state without variables                        | HC-07                     |                                                                     |
| `_matchers-state-with-vars`                   | state with variables                           | HC-07                     |                                                                     |
| `_matchers-state-vars-complete`               | full interaction using state variables         | HC-09                     |                                                                     |
| `_state-variables`                            | `inState(name, variables)`                     | HC-07                     |                                                                     |
| `_state-matchers`                             | `stringPrefix` + `stateVariable` in a path     | HC-09                     |                                                                     |
| `_trigger-http-client`                        | trigger reading a state variable               | HC-09                     |                                                                     |
| `_trigger-type`                               | the trigger type                               | – (type declaration)      | TS: `contract-case-dsl-js-internals/src/entities/types.triggers.ts` |
| `_end-record`                                 | calling `endRecord()`                          | HC-11                     | Java only. JS harness calls it for you                              |
| `_function-caller-define`                     | `willCallFunction`                             | FC-02 (TS) / FC-03 (Java) | Once the languages agree, use one case                              |
| `_function-caller-throwing`                   | `willCallThrowingFunction`                     | FC-07                     |                                                                     |
| `_function-caller-throwing-error-internals`   | `errorInternals`                               | FC-08                     |                                                                     |
| `_function-receiver-define`                   | `willReceiveFunctionCall` + `registerFunction` | FI-02                     |                                                                     |
| `_function-receiver-marshaller`               | marshalling JSON arguments                     | FI-03                     | Java only                                                           |
| `_function-receiver-throwing`                 | `willReceiveFunctionCallAndThrow`              | FI-04                     |                                                                     |
| `_function-receiver-throwing-error-internals` | throwing with `errorInternals`                 | FI-05                     |                                                                     |
| `_http-server-state-handlers`                 | state handlers for a server                    | HS suite setup            |                                                                     |
| `_http-server-config`                         | `baseUrlUnderTest` + state handlers            | HS suite setup            |                                                                     |
| `_http-server-interactions`                   | `willReceiveHttpRequest`                       | HS-01                     |                                                                     |
| `_verify-register-functions`                  | `registerFunction` on a verifier               | VER-01                    |                                                                     |
| `_verify-register-marshaller`                 | marshalling in a registered function           | VER-01                    | Java only                                                           |
| `_verify-trigger-groups`                      | trigger groups                                 | VER-07                    |                                                                     |
| `_verify-trigger-state-variables`             | trigger group reading a state variable         | VER-07                    |                                                                     |
| `_verifying-state-handlers`                   | state handlers at verification                 | VER-05                    |                                                                     |
