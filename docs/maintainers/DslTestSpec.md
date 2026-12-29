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

## How the cases are grouped

The groups follow the way ContractCase itself is built, and the way its
documentation is laid out: a core, plus plugins that each own an interaction
type. A case belongs to whichever of these owns the behaviour it tests.

| Suite               | Group        | Covers                                                                   |
| ------------------- | ------------ | ------------------------------------------------------------------------ |
| **Core**            | `CORE-CFG`   | configuration, and the definition and verification lifecycle             |
|                     | `CORE-PLG`   | loading plugins                                                          |
|                     | `CORE-FILE`  | writing, finding and reading contract files                              |
|                     | `CORE-STATE` | every way of setting a state handler                                     |
|                     | `CORE-RPT`   | reporting: logging, result printing, error types and stack traces        |
| **Broker**          | `BRK`        | publishing contracts and results, and verifying contracts after download |
| **Function plugin** | `FN-CD`      | defining a contract as the function **caller**                           |
|                     | `FN-ID`      | defining a contract as the function **implementer**                      |
|                     | `FN-IV`      | verifying a caller's contract as the **implementer**                     |
|                     | `FN-CV`      | verifying an implementer's contract as the **caller**                    |
| **HTTP plugin**     | `HTTP-CD`    | defining a contract as the HTTP **client**                               |
|                     | `HTTP-SD`    | defining a contract as the HTTP **server**                               |
|                     | `HTTP-SV`    | verifying a client's contract as the **server**                          |
|                     | `HTTP-CV`    | verifying a server's contract as the **client**                          |
| **Fixtures**        | `FIX`        | writing the small contracts that some verifier cases read                |

The principles behind this:

- **Each plugin has its own suite, with four groups.** An interaction type
  has two roles. A contract can be defined from either role, and verified
  from the other. That gives definition and verification groups for each
  role. A new plugin (gRPC, for example) brings its own four groups, and
  changes nothing in the core.
- **The core suite holds what doesn't depend on the interaction type.** Core
  cases use the [test plugin](#the-test-plugin), so that a core failure
  can't be caused by the HTTP or function plugin.
- **The broker is separate from the core.** It isn't a plugin today, but its
  cases are kept together so that they can move with it if it becomes one.
- **Matchers have no group of their own.** Each plugin suite uses the
  matchers that are likely with its interaction type (auth headers and
  encoded strings in HTTP, array and object matchers in function arguments).
  The [feature inventory](#feature-inventory) checks that every matcher is
  used by at least one case. When matchers move out of the core into their
  own plugins, each of those plugins gets a suite too.
- **States are split by what is being tested.** The ways of _setting_ a
  state handler are the same for every interaction type, so they're tested
  once, in `CORE-STATE`. _When_ handlers are called differs by interaction
  type and role, so each plugin suite has cases for that.
- **There is no cross-language group.** Compatibility between languages is a
  property of the whole spec: every definition case
  [writes the same contract in every language](#the-same-contracts-in-every-language).

## Where the feature set comes from

The wrappers are thin. All behaviour lives in the core, and a wrapper only
maps it into its language (see [AddingDsl.md](./AddingDsl.md)). So the full
feature set of a wrapper is fixed by four things outside it. These are the
sources of truth for this spec:

| Source                                                                                                    | Defines                                                                                                                                              | Spec groups                                  |
| --------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------- |
| `case-connector-proto/proto/contract_case_stream.proto`, `ContractCaseConfig`                             | every configuration option                                                                                                                           | `CORE-*`, `BRK`                              |
| `contract_case_stream.proto`, `DefinitionRequest` / `VerificationRequest` / `ContractResponse`            | every definer and verifier operation, and every callback into the wrapper (state handlers, triggers, registered functions, logging, result printing) | `CORE-*`, and each plugin suite              |
| `case-definition-dsl` and the `dsl` declarations in `case-core-plugin-http` / `case-core-plugin-function` | every matcher, interaction and state type                                                                                                            | each plugin suite, by way of the inventory   |
| `case-plugin-base/src/errors/ErrorCodes.ts`, plus the exception types in [AddingDsl.md](./AddingDsl.md)   | every user-facing error, and how it is reported                                                                                                      | `CORE-RPT`, and the group that owns the code |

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
- **A case goes in the group that owns the behaviour.** If the behaviour is
  the same for every interaction type, it's a core case. If it belongs to
  one interaction type, it goes in that plugin's suite, in the group for the
  phase (definition or verification) and the role under test.
- **Case IDs are stable.** Never renumber or reuse an ID. A retired case
  keeps its row, marked _Retired_.
- **The test output is the evidence.** You should be able to read the output
  of a full run next to this spec, and see each case pass. So:
  - **Start the test's own name with the case ID**, not only the name of the
    block around it. For example,
    `[FN-CD-02] returns the concatenation of its arguments`. In JUnit, use
    `@DisplayName`.
  - **Give each case its own test.** Don't cover several IDs in one test. If
    a case needs others to run first (FN-ID-11, for example), use tests that
    run in order. One case can have several tests with the same ID.
  - **Only use an ID for a test of that case.** A test that isn't for a spec
    case has no ID, and goes in a file that isn't named after a group. List
    it in the checklist's
    [wrapper-specific tests](./DslTestChecklist.md#wrapper-specific-tests-outside-the-spec).
  - **If the library names the tests** (such as `verifyContract` in JS, which
    makes a test for each interaction in the contract), put the ID in the name
    of the block around them, with nothing else in that block.
  - **Print the name of every test that passes**, not only the failures or the
    file names.
- **A test file covers one group, and its name says which.** A group can have
  more than one file, such as one for definition and one for verification. In
  JS, that's `index.<group>[.<detail>].define.spec.ts`,
  `index.<group>[.<detail>].spec.verify.ts`, or `.spec.ts` for both, with the
  group in lower case: `index.core-state.define.spec.ts`. In Java, the class
  name starts with the group (`CoreStateHandlerTest`), and so does its
  `@DisplayName`. Two groups have a longer name: `BRK` files say `broker`, and
  Java's `FIX` class is `VerifierFixtureContractsDefineTest`.
- **Interactions are identical across languages.** Consumer and provider
  names, function names, arguments, states, state variables, paths and
  bodies are fixed here. That's what makes every
  wrapper write [the same contracts](#the-same-contracts-in-every-language).
- **Only idiom may differ.** Builders versus object literals, overloads
  versus optional parameters, exceptions versus rejected promises, and the
  names of error classes are fine. Behaviour may not differ.
- **Assert on error codes, not on class names.** What a language calls an
  error class is idiom: an `Error` in one language may be an `Exception` in
  another. So a case names the _kind_ of error (configuration error,
  expectations not met, core crash), which the
  [notation table](#notation-and-terminology) maps to each language, and
  the error code that ContractCase puts on it. The code must be the same in
  every language. When you implement a case that names a configuration
  error without a code, find the code the core gives, and add it to the
  case.
- **Don't assert on the content of a contract file.** Cases check behaviour:
  that a contract can be written, found and read back, and what happens when
  it is verified. The only check on content is the comparison between
  languages.
- **Write object keys in alphabetical order.** Generated descriptions and
  names follow the order of the keys, and some wrappers (Java) always send
  them to the core sorted.
- **Change the spec and the checklist together.** A changed case is ❌ or ⚠️
  for every wrapper that hasn't caught up yet.

## Notation and terminology

Cases use a neutral notation: the canonical construct names from
`case-definition-dsl` in lowerCamelCase (`willCallFunction`, `anyInteger(2)`,
`inState('A user exists', { userId: '123' })`), and JSON-style values. Each
wrapper writes these in its own idiom.

This table maps the neutral terms to each wrapper. A new wrapper adds a
column.

| Neutral term               | Jest / Vitest                                                                   | Java                                                               |
| -------------------------- | ------------------------------------------------------------------------------- | ------------------------------------------------------------------ |
| definer                    | `ContractCaseDefiner`, or the `defineContract(config, (contract) => …)` harness | `ContractDefiner`                                                  |
| verifier                   | `ContractVerifier`, or the `verifyContract(config, (verifier) => …)` harness    | `ContractVerifier`                                                 |
| `endRecord()`              | called by the harness in `afterAll`                                             | `endRecord()`, usually in `@AfterAll`                              |
| `runInteraction`           | `runInteraction`                                                                | `runInteraction`                                                   |
| `runRejectingInteraction`  | `runRejectingInteraction`                                                       | `runThrowingInteraction`                                           |
| trigger, test response     | `trigger`, `testResponse`, `testErrorResponse`                                  | `withTrigger`, `withTestResponse`, `withTestErrorResponse`         |
| trigger groups             | `TriggerGroupMap`                                                               | `TriggerGroups` / `TriggerGroup`                                   |
| `stripMatchers`            | `stripMatchers(value)`                                                          | `stripMatchers(value)`, plus a typed `stripMatchers(value, Class)` |
| custom printer             | second constructor argument of the definer and the verifier                     | `LogPrinter` constructor argument                                  |
| function error             | `FunctionCompletedExceptionally`                                                | `FunctionCompletedExceptionally`                                   |
| configuration error + code | error `name` `ContractCaseConfigurationError`, `contractCaseErrorCode`          | `ContractCaseConfigurationError`, `getErrorCode()`                 |
| expectations not met       | error `name` `ContractCaseExpectationsNotMet`                                   | `ContractCaseExpectationsNotMet`                                   |
| core crash                 | error `name` `ContractCaseCoreError`                                            | `ContractCaseCoreError`                                            |
| user-facing stack trace    | `userFacingStackTrace`                                                          | `HasUserFacingStackTrace.userFacingStackTrace()`                   |

**Expected failures under a harness.** If your framework's harness calls
`endRecord()` or runs verification for you, test the cases where that is
_expected_ to fail with the definer or verifier class directly, and assert on
the failure. `index.core-cfg.define.spec.ts` in the Jest package shows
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

A function contract records the class name of a thrown error
(`errorClassName`), so this is the one place where idiom reaches a contract
file. The [comparison between languages](#the-same-contracts-in-every-language)
leaves that field out.

### Example HTTP API client

This is the code under test for HTTP-CD cases, and the trigger target for
HTTP-CV-01.

| Method                    | Request                                                                                       | On success                            | On failure                                                                                                                   |
| ------------------------- | --------------------------------------------------------------------------------------------- | ------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------- |
| `health()`                | `GET /health`, `accept: application/json`                                                     | the body's `status` string            | non-2xx: the **API error** (TS `ApiError`; Java: exception with message `The server is not ready`)                           |
| `healthIfNoneMatch(etag)` | as `health()`, plus `if-none-match: <etag>`                                                   | `304` gives the string `not-modified` | as `health()`                                                                                                                |
| `getUserByQuery(id)`      | `GET /users?id=<id>`                                                                          | the user object                       | `404`: the **user-not-found error** (TS `UserNotFoundConsumerError`; Java `UserNotFoundException`, message `User not found`) |
| `getUserByPath(id)`       | `GET /users/<id>` (the ID is URI-encoded)                                                     | the user object                       | as `getUserByQuery`                                                                                                          |
| `getUserTags(id)`         | `GET /users/<id>/tags`                                                                        | the `tags` array                      | as `getUserByQuery`                                                                                                          |
| `createUser(user)`        | `POST /users`, JSON body. `avatar` is sent base64-encoded, and `preferences` as a JSON string | the user object                       | non-2xx: the API error                                                                                                       |

The client takes an optional bearer token, or an optional username and
password, and sends the matching `authorization` header on every request.

### Example HTTP server

This is the code under test for HTTP-SD cases and HTTP-SV verification. It
must have injectable dependencies, so that state handlers can control it:

- `healthService.ready(): boolean`. When false, `GET /health` gives `503`
  with body `{ "status": "down" }`.
- `healthService.etag(): string | undefined`. When it equals the request's
  `if-none-match` header, `GET /health` gives `304`.
- `userRepository.get(id): User | undefined`. Backs `GET /users?id=`,
  `GET /users/:id` and `GET /users/:id/tags`. An unknown ID gives `404`.
- `userRepository.create(user): User`. Backs `POST /users`, which gives
  `201` and the new user, with `active` and `score` set.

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
through. For that to work, every wrapper matches `inState` variables by type,
not exactly.

The user's `tags` must not be empty: the core rejects an empty array for
`arrayEachEntryMatches` (HTTP-CD-06 / HTTP-SD-06).

### The test plugin

Core cases need a plugin that does nothing except exist for tests, so that
they don't depend on the HTTP or function plugin. Plugin loading has broken
in the user-facing wrappers before, so it needs direct tests too.

`@contract-case/test-plugin-fixture`
(`packages/case-connector/test-fixtures/contract-case-test-plugin`) is the
start of this. Today it has one matcher, and one entry point for each way of
packaging a plugin (default export, `module.exports`, ESM default, named
exports, and a package that isn't a plugin).

**To create:** an interaction type for the test plugin. It needs two roles,
and no network or user code beyond a trigger. Its design belongs with the
plugin. This spec only needs it to support states, a trigger, and
verification from both roles.

**Until it exists,** core cases use these stand-ins from the function
plugin, and count as passing when they do:

| Stand-in                     | Is                                                                                                                     | Used where the case needs …                                    |
| ---------------------------- | ---------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------- |
| the **caller stand-in**      | `willCallFunction` `zeroArgs`, as [FN-CD-01](#fn-cd-defining-a-contract-as-the-function-caller)                        | an interaction with a trigger                                  |
| the **implementer stand-in** | `willReceiveFunctionCall` for `NO ARG FUNCTION`, as [FN-ID-01](#fn-id-defining-a-contract-as-the-function-implementer) | an interaction where the code under test is the providing side |

### The recording state handler

`CORE-STATE` and the state cases in each plugin suite use a state handler
that records its calls, in order, to a list the test can read: `setup:<state
name>` and `teardown:<state name>`. The trigger, registered function or
example server appends `interaction` to the same list when it runs. A case
then asserts on the list directly, so a failure reads "teardown wasn't
called" and not "verification failed".

### Shared fixtures

These are shared across languages, so they live outside any one wrapper, in
`packages/case-connector/test-fixtures/`:

- **The contract comparison** for
  [the same contracts](#the-same-contracts-in-every-language), in
  `compare-contracts/`.
- **The test plugin**, in `contract-case-test-plugin/`. Its interaction type,
  described above, is still to be created.

### Verifier fixture contracts

Some verifier cases need a few small contracts that don't change when the
main suites do. Ordinary definition tests write them, with
`contractsToWrite: ['main']`. They're committed, and never published. A test
fails if it would change its contract. To change one on purpose, run the test
with `CASE_changedContracts=OVERWRITE`.

These definition tests are the `FIX` group. They're here to write a contract,
and don't test a feature, so a test that writes one uses its `FIX` ID, and not
the ID of the case that has the same interaction.

These are together in `verifier-fixture-contracts`:

| ID     | Consumer                | Provider             | Interactions                    | Why                                                           |
| ------ | ----------------------- | -------------------- | ------------------------------- | ------------------------------------------------------------- |
| FIX-01 | `function caller`       | `function execution` | as FN-CD-01, FN-CD-02, FN-CD-06 | the contract that most of these cases verify                  |
| FIX-02 | `other function caller` | `function execution` | as FN-CD-01                     | the same provider, so filtering by consumer name is tested    |
| FIX-03 | `function execution`    | `function definer`   | as FN-ID-01                     | a different provider, so filtering by provider name is tested |

These each have one interaction, for one case that checks what happens around
it. Each has its own directory, `single-case-contracts/<ID of that case>`, so
the case can verify the whole contract:

| ID     | Consumer                 | Provider                 | Interactions  | Verified by |
| ------ | ------------------------ | ------------------------ | ------------- | ----------- |
| FIX-04 | `function caller`        | `function execution`     | as FN-CD-06   | FN-IV-03    |
| FIX-05 | `http response consumer` | `http response provider` | as HTTP-CD-03 | HTTP-SV-02  |

## The same contracts in every language

Every definition case is the same in every language, so the contract a
wrapper writes for a suite must be the same file that every other wrapper
writes. This one check replaces two things that an earlier draft of this
spec had as groups of their own:

- **A test of the DSL surface.** If two wrappers build a matcher, an
  interaction or a state differently, their contracts differ.
- **Cross-language verification.** If two wrappers write the same contract,
  then whatever can verify one can verify the other.

How it works:

- The **reference contracts** are the ones the Jest wrapper writes, in
  `packages/contract-case-dsl-js-jest/`: the ones in `case-contracts/`, the
  [fixture contracts](#verifier-fixture-contracts) in
  `verifier-fixture-contracts/` and `single-case-contracts/`, and the
  [contract with the broker](#the-outer-contract) in `broker-contracts/`.
  If Jest's contracts are missing a feature, the reference moves to whichever
  wrapper is complete.
- Every other wrapper has a test that runs
  `packages/case-connector/test-fixtures/compare-contracts/compare-contracts.mjs`
  on its committed contracts. They must be equal to the reference contracts
  as JSON, and a missing contract is a failure. (Definition tests fail if they
  would change a committed contract, so the committed contracts are the ones the
  wrapper writes.)
- A known gap can be allowed by name while it's open. The script fails if an
  allowance isn't needed.
- This needs no support in the wrappers. The checklist has [a table for it](./DslTestChecklist.md#the-same-contracts-in-every-language).

What follows from this:

- **Consumer and provider names are the same in every language.** Two wrappers that publish from
  CI will publish the same contract under the same names, which is harmless
  when the contracts are equal. The exception is the
  [contract with the broker](#the-outer-contract), which is never published.
- **Anything in a contract that depends on the language** must be left out
  of the comparison, and listed here:
  - `errorClassName` in a function contract, which records the name of a
    thrown [error class](#error-classes), and the generated names that
    include it. Error class names are idiom.
  - `metadata._case.hash`, which depends on the order of the JSON keys.
  - `description.consumerName` in the contract with the broker, and so its file
    name. The consumer there is the wrapper itself. This is the only contract
    where names may differ.

## Contracts

| Contract             | Consumer                  | Provider                     | Written by    | Verified by               |
| -------------------- | ------------------------- | ---------------------------- | ------------- | ------------------------- |
| function caller      | `function caller`         | `function execution`         | FN-CD-\*      | FN-IV-01, CORE-CFG-04, 09 |
| function implementer | `function execution`      | `function definer`           | FN-ID-01…08   | FN-CV-01                  |
| HTTP client          | `http response consumer`  | `http response provider`     | HTTP-CD-\*    | HTTP-SV-\*                |
| HTTP server          | `http request consumer`   | `http request provider`      | HTTP-SD-01…15 | HTTP-CV-01                |
| repeated state       | `repeated state caller`   | `repeated state implementer` | CORE-STATE-12 | CORE-STATE-13, 14         |
| plugin fixture       | `plugin fixture consumer` | `plugin fixture provider`    | CORE-PLG-01   | CORE-PLG-02               |

The BRK cases also write a contract, between the wrapper itself and the broker.
Its consumer is named after the wrapper, it goes in its own directory,
`broker-contracts`, and no wrapper verifies it. See
[the outer contract](#the-outer-contract).

Cases that are expected to fail, or that test where a contract is written,
use their own names (given in the case) and a temporary directory, so they
don't change these contracts.

---

## Core suite

### CORE-CFG: configuration and lifecycle

| ID          | Feature                                    | Setup                                                                                                                                                                                                                                                                                                                                          | Asserts                                                                                                                                                                                                                                                             |
| ----------- | ------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CORE-CFG-01 | contract with no interactions              | definer for `empty contract consumer` / `empty contract provider`, no interactions                                                                                                                                                                                                                                                             | `endRecord()` fails: configuration error, code `NO_INTERACTIONS_DEFINED`                                                                                                                                                                                            |
| CORE-CFG-02 | contract-written result                    | one caller stand-in, then `endRecord()`                                                                                                                                                                                                                                                                                                        | the result has the consumer and provider slugs of the suite's names, and two contract paths (main and hash), each ending in `.case.json`                                                                                                                            |
| CORE-CFG-03 | an interaction after `endRecord()`         | one stand-in, `endRecord()`, then another stand-in                                                                                                                                                                                                                                                                                             | configuration error                                                                                                                                                                                                                                                 |
| CORE-CFG-04 | config in the verifier's constructor       | verify the function caller contract as FN-IV-01, with `throwOnFail` and everything else in the constructor config, and no per-run config                                                                                                                                                                                                       | passes                                                                                                                                                                                                                                                              |
| CORE-CFG-05 | per-run config overrides the constructor   | constructor config with `throwOnFail: false`, against the [FIX-01](#verifier-fixture-contracts) contract, with wrongly behaving functions and no-op state handlers. Run it with no per-run config, and with `throwOnFail: true` for the run                                                                                                    | doesn't throw with the constructor config alone. Throws with the override: expectations not met                                                                                                                                                                     |
| CORE-CFG-06 | per-interaction config overrides the suite | [HTTP-SD-01](#http-sd-defining-a-contract-as-the-http-server), with the suite's `mockConfig.http.baseUrlUnderTest` pointing at a port where nothing listens, and the interaction's own config pointing at the real server. Write to a temporary directory with `OVERWRITE`. (HTTP is the stand-in until the test plugin has config of its own) | passes (it fails with a connection error if the override is ignored)                                                                                                                                                                                                |
| CORE-CFG-07 | `adviceOverrides`                          | CORE-FILE-04 (an existing contract in a temporary directory, rewritten with a new interaction), with `adviceOverrides: { OVERWRITE_CONTRACTS_NEEDED: 'custom advice' }`. The core doesn't apply overrides to `NO_INTERACTIONS_DEFINED`                                                                                                         | the error message contains `custom advice`                                                                                                                                                                                                                          |
| CORE-CFG-08 | `throwOnFail: false`                       | the [FIX-01](#verifier-fixture-contracts) contract, wrongly behaving functions, no-op state handlers, prepared verification                                                                                                                                                                                                                    | doesn't throw. The result's compatibility is `INCOMPATIBLE`                                                                                                                                                                                                         |
| CORE-CFG-09 | prepared verification and its result       | as FN-IV-01, via prepare → run each prepared test → close                                                                                                                                                                                                                                                                                      | at least one contract. The result has consumer and provider slugs and names, a contract path, the ContractCase version in its metadata (nested as `metadata._case.version` in JS, flattened to `metadata["_case.version"]` in Java), and compatibility `COMPATIBLE` |

### CORE-PLG: loading plugins

These use the [test plugin](#the-test-plugin).

| ID          | Feature                         | Setup                                                                                                                                                                                                     | Asserts                                                                                    |
| ----------- | ------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------ |
| CORE-PLG-01 | `loadPlugins` on the definer    | `loadPlugins('@contract-case/test-plugin-fixture')`. `willCallFunction` `returnsPluginMatchedValue`, args `[]`, returns `{ '_case:matcher:type': 'test-fixture:default-export:Matcher' }`                 | the trigger gives `'stripped-by-default-export'`                                           |
| CORE-PLG-02 | `loadPlugins` on the verifier   | loads the test plugin, and verifies the plugin fixture contract. `returnsPluginMatchedValue` gives a value that differs from the example                                                                  | passes                                                                                     |
| CORE-PLG-03 | a plugin that isn't installed   | `loadPlugins('definitely-not-an-installed-plugin')`                                                                                                                                                       | configuration error whose message contains the package name                                |
| CORE-PLG-04 | every way of packaging a plugin | CORE-PLG-01 once for each entry point: `/module-exports`, `/esm-default` and `/named-exports` (the default export is CORE-PLG-01). Each entry point's matcher type and stripped value carry its own name. | each one loads, and the trigger gives that entry point's value                             |
| CORE-PLG-05 | a package that isn't a plugin   | `loadPlugins('@contract-case/test-plugin-fixture/not-a-plugin')`.                                                                                                                                         | configuration error, code `INVALID_PLUGIN_MODULE`, whose message contains the package name |

### CORE-FILE: contract files

These check that contracts can be written, found and read back. None of them
looks inside a contract file.

| ID           | Feature                                 | Setup                                                                                                                                                                                                                     | Asserts                                                                     |
| ------------ | --------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------- |
| CORE-FILE-01 | round trip                              | define two caller stand-in interactions (differently named) into a temporary `contractDir`, with `contractsToWrite: ['main']` (otherwise the verifier finds both files) and `OVERWRITE`, then verify from that directory. | the verifier prepares and passes exactly two tests                          |
| CORE-FILE-02 | `contractsToWrite: ['main']`            | one caller stand-in, contract `Write Main Only` / `No Provider`                                                                                                                                                           | `endRecord()` reports exactly one contract path, and the file exists        |
| CORE-FILE-03 | `contractsToWrite: ['hash']`            | as CORE-FILE-02, contract `Write Hash Only`                                                                                                                                                                               | as CORE-FILE-02                                                             |
| CORE-FILE-04 | `changedContracts` default (`FAIL`)     | an interaction that differs from the contract on disk                                                                                                                                                                     | `endRecord()` fails: configuration error, code `OVERWRITE_CONTRACTS_NEEDED` |
| CORE-FILE-05 | `changedContracts: 'OVERWRITE'`         | as CORE-FILE-04, with `OVERWRITE` and `contractsToWrite: ['main']`. `OVERWRITE` replaces the contract, so the second definer defines the old interaction and the new one                                                  | `endRecord()` succeeds. Verifying from that directory then runs both        |
| CORE-FILE-06 | `contractDir` (definer)                 | `contractDir` set to a temporary directory                                                                                                                                                                                | every reported contract path is inside it                                   |
| CORE-FILE-07 | `contractFilename`                      | `contractFilename` set to a temporary path                                                                                                                                                                                | the main contract is written to exactly that path                           |
| CORE-FILE-08 | `availableContractDescriptions`         | the [verifier fixture contracts](#verifier-fixture-contracts), and `providerName` set (the connector requires it)                                                                                                         | lists exactly the contracts for that provider, and not the others           |
| CORE-FILE-09 | filtering by consumer and provider name | the [verifier fixture contracts](#verifier-fixture-contracts), filtered to `function caller` and `function execution`                                                                                                     | only that contract's interactions run (count the tests prepared)            |

### CORE-STATE: state handlers

These cover every way of setting a state handler. They all use the
[recording state handler](#the-recording-state-handler), and the implementer
stand-in (so that the handlers are called), with the state `The value is 1`
unless the case says otherwise. CORE-STATE-08, CORE-STATE-09 and the verifier
half of CORE-STATE-10 verify a caller stand-in contract with the same state
instead, because verifying an implementer's contract never calls state
handlers.

What a handler looks like:

| ID            | Feature                                 | Setup                                                                                                                                                                                                    | Asserts (the recorded list)                                                                    |
| ------------- | --------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| CORE-STATE-01 | setup only                              | a handler that is one setup function, returning nothing.                                                                                                                                                 | `setup`, `interaction`                                                                         |
| CORE-STATE-02 | setup that returns variables            | state `A value exists` with default `{ value: 'default' }`. The setup returns `{ value: 'from-handler' }`. The interaction is `echo`, args `[stateVariable('value')]`, returns `stateVariable('value')`. | `setup`, `interaction`, and the interaction saw `value` as `from-handler`                      |
| CORE-STATE-03 | setup and teardown                      | a handler with a setup and a teardown.                                                                                                                                                                   | `setup`, `interaction`, `teardown`                                                             |
| CORE-STATE-04 | setup and teardown, returning variables | CORE-STATE-02 and CORE-STATE-03 together.                                                                                                                                                                | `setup`, `interaction`, `teardown`, and the interaction saw `from-handler`                     |
| CORE-STATE-05 | synchronous and asynchronous handlers   | CORE-STATE-03 once with each form the language has (in JS, plain functions and functions that return a promise which resolves later).                                                                    | as CORE-STATE-03 for each form. The interaction never starts before an asynchronous setup ends |

Where a handler can be set:

| ID            | Feature                       | Setup                                                                                                                                                | Asserts                            |
| ------------- | ----------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------- |
| CORE-STATE-06 | in the definer's config       | CORE-STATE-03, with the handler in the definer's config                                                                                              | `setup`, `interaction`, `teardown` |
| CORE-STATE-07 | in one interaction's config   | CORE-STATE-03, with the handler given to that interaction only, and no handlers in the definer's config.                                             | `setup`, `interaction`, `teardown` |
| CORE-STATE-08 | in the verifier's constructor | verify the caller stand-in contract, with the handler in the constructor config, and none per run                                                    | `setup`, `interaction`, `teardown` |
| CORE-STATE-09 | per verification run          | as CORE-STATE-08, with the handler given to the run, and none in the constructor                                                                     | `setup`, `interaction`, `teardown` |
| CORE-STATE-10 | which one wins                | two recording handlers for the same state, labelled `outer` and `inner`. Once as definer config and interaction config, once as constructor and run. | only `inner` is called, both times |

How handlers behave together:

| ID            | Feature                                | Setup                                                                                                                            | Asserts                                                                                                               |
| ------------- | -------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------- |
| CORE-STATE-11 | several states on one interaction      | states `First`, `Second`, `Third`, in that order, each with a setup and a teardown.                                              | the setups are called in the order the states are listed, all before `interaction`. Every teardown is called after it |
| CORE-STATE-12 | many states don't interfere (definer)  | 23 caller stand-in style interactions, each with state `The value is <n>`: `willCallFunction` `getValue`, args `[]`, returns `n` | each trigger gives `n`                                                                                                |
| CORE-STATE-13 | many states don't interfere (verifier) | verify the repeated state contract. `getValue` gives the current value. 23 handlers `The value is <n>` set it                    | passes                                                                                                                |
| CORE-STATE-14 | as CORE-STATE-13, prepared             | as CORE-STATE-13, via prepare and run                                                                                            | passes                                                                                                                |

When a handler is wrong:

| ID            | Feature                    | Setup                                                                                                                        | Asserts                                                                                                                               |
| ------------- | -------------------------- | ---------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------- |
| CORE-STATE-15 | missing handler (definer)  | a state with no state handler, on the implementer stand-in                                                                   | configuration error, code `MISSING_STATE_HANDLER`                                                                                     |
| CORE-STATE-16 | missing handler (verifier) | the [FIX-01](#verifier-fixture-contracts) contract, with its functions registered but no state handlers, `throwOnFail: true` | configuration error, code `MISSING_STATE_HANDLER`                                                                                     |
| CORE-STATE-17 | a setup that throws        | CORE-STATE-03, with a setup that throws `setup broke`.                                                                       | configuration error, code `UNDOCUMENTED`, whose message contains the state name and `setup broke`. `interaction` is not recorded      |
| CORE-STATE-18 | two handlers for one state | set a handler for the same state twice in the same config.                                                                   | configuration error, code `INVALID_CONFIG`. N/A where the language can't express it (an object literal can't hold the same key twice) |

### CORE-RPT: reporting

Logging and result printing need a custom printer that records calls. Every
wrapper must let users supply one to both the definer and the verifier.

| ID          | Feature                   | Setup                                                                                                                                                                         | Asserts                                                                                                                                                                                           |
| ----------- | ------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CORE-RPT-01 | `logLevel` (definer)      | the caller stand-in with `logLevel: 'debug'`, then with `logLevel: 'none'`                                                                                                    | the printer gets log calls at `debug`, and none at `none`                                                                                                                                         |
| CORE-RPT-02 | `logLevel` (verifier)     | FN-IV-01 with the same two levels                                                                                                                                             | as CORE-RPT-01                                                                                                                                                                                    |
| CORE-RPT-03 | `printResults` (definer)  | the caller stand-in and CORE-RPT-09 with `printResults: true`, then `false`                                                                                                   | `true`: a success test title for the pass, and a message error (`printMessageError`) for the failure, because `testResponse` is the user's code, not a matcher. `false`: no test titles or errors |
| CORE-RPT-04 | `printResults` (verifier) | FN-IV-01 and CORE-CFG-08, both against the [FIX-01](#verifier-fixture-contracts) contract, with `printResults: true`, then `false`                                            | `true`: a success test title for each pass, and a match error (`printMatchError`) for each wrong return value. `false`: no test titles or errors                                                  |
| CORE-RPT-05 | `changeLogLevel` matcher  | FN-CD-02 with an argument wrapped in `changeLogLevel('deepMaintainerDebug', …)` and `logLevel: 'none'` (on the definer side the return value is only stripped, never matched) | the printer gets log calls only while that matcher runs                                                                                                                                           |

The error cases assert the exception type and, for configuration errors, the
error code. Where the error has a user-facing stack trace, it must name the
user's test file. They need an interaction with a trigger that has a success
form and a rejecting form. Until the test plugin has one, they use an HTTP
client contract (`GET /health`).

| ID          | Situation                                                                                     | Asserts                                                   |
| ----------- | --------------------------------------------------------------------------------------------- | --------------------------------------------------------- |
| CORE-RPT-06 | trigger throws, in a success interaction                                                      | configuration error. The stack trace names the test file  |
| CORE-RPT-07 | trigger throws, in a rejecting interaction, and `testErrorResponse` doesn't expect that error | expectations not met. The stack trace names the test file |
| CORE-RPT-08 | trigger fails an assertion, in a rejecting interaction                                        | configuration error. The stack trace names the test file  |
| CORE-RPT-09 | `testResponse` fails an assertion                                                             | expectations not met. The stack trace names the test file |
| CORE-RPT-10 | trigger throws the framework's assertion error, in a success interaction                      | configuration error. The stack trace names the test file  |
| CORE-RPT-11 | `endRecord()` after CORE-RPT-06…10                                                            | expectations not met                                      |
| CORE-RPT-12 | an interaction that needs a trigger, with no trigger                                          | configuration error, code `MISSING_TRIGGER_FUNCTION`      |
| CORE-RPT-13 | a trigger with no test response                                                               | configuration error, code `MISSING_TEST_FUNCTION`         |

---

## Broker suite

### BRK: broker

BRK-01, 02, 03 and 05 are contract tests of the wrapper's own requests to the
broker. An HTTP client contract plays the broker, and the wrapper is the code
under test. There's no separate broker to run.

| ID     | Feature                                | Setup                                                                                                                                                                                                         | Asserts                                                                                                                                                            |
| ------ | -------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| BRK-01 | publish with `brokerCiAccessToken`     | the inner definer, with `brokerCiAccessToken: 'made-up-token-from-config'` and `autoVersionFrom: 'TAG'`                                                                                                       | the outer interaction passes: a [publish request](#the-publish-request) with `Authorization: Bearer made-up-token-from-config` and version `1.2.3`                 |
| BRK-02 | publish with `brokerBasicAuth`         | as BRK-01, with the username `some-user` and the password `some:password` instead of the token, and no `CASE_BROKER_CI_TOKEN` in the environment                                                              | as BRK-01, with `Authorization: Basic <base64 of some-user:some:password>`                                                                                         |
| BRK-03 | `autoVersionFrom`                      | as BRK-01, with `GIT_SHA`, then `TAG`                                                                                                                                                                         | as BRK-01, with the repository's SHA as the version, then `1.2.3`. Write two tests. The `TAG` one is the same interaction as BRK-01, but still has its own example |
| BRK-04 | verify a downloaded contract           | a [downloaded contract](#downloaded-contracts) in the default contract directory. Verify it with its functions registered, as in FN-IV-01, with no `contractDir` and `publish: 'NEVER'`. No outer interaction | passes, and a test is prepared for every interaction in the contract                                                                                               |
| BRK-05 | publish verification results           | as BRK-04, with `publish: 'ALWAYS'`, and the token from BRK-01, in the trigger of an outer interaction                                                                                                        | the outer interaction passes: a [verification result](#the-verification-result)                                                                                    |
| BRK-06 | `publish` reaches the core             | one caller stand-in, `publish: 'ALWAYS'`, no broker URL (environment cleared)                                                                                                                                 | `endRecord()` fails: configuration error, code `INVALID_CONFIG`. With `publish: 'NEVER'` it succeeds                                                               |
| BRK-07 | broker URL supplied by the environment | BRK-06, with the broker URL given by `CASE_BROKER_BASEURL` instead of config                                                                                                                                  | the error is no longer `INVALID_CONFIG` about the missing base URL                                                                                                 |

BRK-06 and BRK-07 only look at the error, so they don't need the setup below.
BRK-07's URL must be on this machine, never a real broker.

These cases don't use the CLI. The core has its own broker contract, in
`packages/case-core/src/connectors/broker/broker.case.spec.ts`. It covers the
broker client's requests for finding and downloading contracts, and for
publishing contracts and verification results. The BRK cases only prove that
the wrapper's configuration reaches that client, and that the wrapper can verify
a contract that came from a broker.

#### The outer contract

The wrapper's normal definer writes it, with this config:

| Option             | Value                                                                                                                  |
| ------------------ | ---------------------------------------------------------------------------------------------------------------------- |
| `consumerName`     | `ContractCase <language or framework> wrapper`, for example `ContractCase Jest wrapper` or `ContractCase Java wrapper` |
| `providerName`     | `Pact Broker`                                                                                                          |
| `contractDir`      | `broker-contracts` in the wrapper's package, as an absolute path, because the tests change directory                   |
| `contractsToWrite` | `['main']`                                                                                                             |
| `publish`          | `'NEVER'`                                                                                                              |

The consumer name shows which wrapper a contract came from. It's also in the
file name, for example
`broker-contracts/pact-broker/contractcase-jest-wrapper-main.case.json`. If you
rename the consumer, delete the old file: there must be only one.

Commit the contract. Apart from the consumer name, it must be
[the same in every language](#the-same-contracts-in-every-language), and that
includes the order of the examples. So run the interactions in this order:
BRK-01, BRK-02, BRK-03 with `GIT_SHA`, BRK-03 with `TAG`, then BRK-05. Don't
set `changedContracts`, so that the tests fail if the contract would change. To
update it on purpose, run them with `CASE_changedContracts=OVERWRITE`.

Each interaction is a `willSendHttpRequest`, so ContractCase starts a mock
broker for it. The **trigger** runs the wrapper itself: a second ("inner")
definer or verifier, with `publish: 'ALWAYS'` and `brokerBaseUrl` set to the
mock's base URL from the trigger's setup. If the wrapper sends the wrong
request, or none, the outer interaction fails. ContractCase needs a
`testResponse` with every trigger, but it can be empty, because the mock has
already checked the request.

For the publishing cases, the trigger creates the inner definer, runs one
interaction (the caller stand-in), and calls `endRecord()`, which publishes. Its
config is:

| Option                         | Value                 |
| ------------------------------ | --------------------- |
| `consumerName`                 | `publishing consumer` |
| `providerName`                 | `publishing provider` |
| `contractDir`                  | a temporary directory |
| `changedContracts`             | `'OVERWRITE'`         |
| `publish`                      | `'ALWAYS'`            |
| `brokerBaseUrl`                | the mock's base URL   |
| credentials, `autoVersionFrom` | from the case         |

#### The publish request

`POST /contracts/publish`, with the case's `authorization` header and this body:

| Field                      | Value                 |
| -------------------------- | --------------------- |
| `pacticipantName`          | `publishing consumer` |
| `pacticipantVersionNumber` | the case's version    |
| `branch`                   | `test-branch`         |
| `tags`                     | `[]`                  |
| `contracts`                | one entry, below      |

The entry in `contracts`:

| Field           | Value                                                                                                                                                           |
| --------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `consumerName`  | `publishing consumer`                                                                                                                                           |
| `providerName`  | `publishing provider`                                                                                                                                           |
| `specification` | `pact`                                                                                                                                                          |
| `contentType`   | `application/json`                                                                                                                                              |
| `content`       | `base64Encoded(stringifiedJson({ contractType: 'case::contract', description: { consumerName: 'publishing consumer', providerName: 'publishing provider' } }))` |

The published contract has more in it than `content` says, which is allowed.
Don't wrap these values in `shapedLike`: it only checks types, so a wrong name
would pass.

The response is `200` with the body `{ notices: [] }`.

#### Downloaded contracts

A broker adds links to the contracts it serves, and the verifier publishes its
results to one of them. To make a contract as it looks after downloading, copy
`function-caller-main.case.json` from the wrapper's
[verifier fixture contracts](#verifier-fixture-contracts), and add this at the
top level:

```json
"_links": {
  "pb:publish-verification-results": {
    "href": "<mock base URL>/verification-results"
  }
}
```

Write it to the default contract directory, `case-contracts` in the current
(temporary) directory. BRK-04 has no mock, so it can use any URL on the
[unreachable broker](#never-reaching-a-real-broker).

#### The verification result

`POST /verification-results`, with the token from BRK-01 and this body:

| Field                        | Value                                   |
| ---------------------------- | --------------------------------------- |
| `branch`                     | `test-branch`                           |
| `executionDate`              | `anyString('2024-01-01T00:00:00.000Z')` |
| `providerApplicationVersion` | `1.2.3`                                 |
| `success`                    | `true`                                  |
| `tags`                       | `[]`                                    |
| `verifiedByImplementation`   | `ContractCase`                          |
| `verifiedByVersion`          | `anyString('1.0.0')`                    |

The response is `201` with the body `{}`.

#### The git repository

ContractCase takes the published version and branch from the git repository in
the current directory. The checkout can't be used: its SHA changes with every
commit, and in CI it may have no tags. So run the BRK-01 to BRK-05 cases in a
temporary repository that is the same every time:

| Part                    | Value                                                               |
| ----------------------- | ------------------------------------------------------------------- |
| branch                  | `test-branch`                                                       |
| commits                 | one empty commit, with the message `test commit`                    |
| author and committer    | `test`, `test@example.com`                                          |
| author and commit dates | `2024-01-01T00:00:00Z` (`GIT_AUTHOR_DATE` and `GIT_COMMITTER_DATE`) |
| tag                     | `v1.2.3`, a lightweight tag                                         |

The commit's SHA is then always `9a6b6f0f7cbdce3a65b89290149623c664755ca3`,
which is why it can be written in the contract. If yours differs, check for:

- **The developer's git config.** Commit signing changes the SHA, for example.
  Turn it off, or ignore the global and system config.
- **Git's own `GIT_*` variables.** Remove them when you create the repository.
  If the tests run in a git hook, they point git at this repository instead of
  the temporary one.

If your language can't change the current directory or the environment of a
running process (Java can't), run the inner definer or verifier in a child
process, and make the trigger fail if the child fails. The outer definer stays
in the test's own process.

#### Never reaching a real broker

These tests publish, and CI sets `CASE_BROKER_BASEURL` and
`CASE_BROKER_CI_TOKEN` for a real broker. If a wrapper lost its broker config,
the core would fall back to those. So while the tests run, remove every `CASE_*`
variable except `CASE_CONNECTOR_*` and `CASE_MAINTAINER_*`, which don't
configure the broker, and then set:

| Variable               | Value                                       |
| ---------------------- | ------------------------------------------- |
| `CASE_BROKER_BASEURL`  | `http://127.0.0.1:1`, where nothing listens |
| `CASE_BROKER_CI_TOKEN` | `made-up-token-from-environment`            |

Restore the environment afterwards. This does three things:

- A mistake gives a connection error, and never publishes anything.
- The cases also prove that configuration takes precedence over the
  environment.
- BRK-04 needs no mock to show that `publish: 'NEVER'` contacts nothing.

There are two exceptions:

- **BRK-02 has no `CASE_BROKER_CI_TOKEN`.** The core uses that token in place
  of a configured `brokerBasicAuth`.
- **`CASE_changedContracts` must still reach the outer definer**, or the
  contract can't be updated. If the outer definer runs in the environment that
  you clear, leave this variable in it. It doesn't affect the inner definer,
  which sets `changedContracts` in its config.

---

## Function plugin suite

### FN-CD: defining a contract as the function caller

The test code calls a mock function that ContractCase provides. The trigger
gets the mock from the interaction setup (the `functionHandle` mock setup
value), and calls it.

**States in this role.** The code under test is the caller, so no state
handlers are needed: a state only names the situation, and supplies default
variables. FN-CD-06 is the only case with states.

| ID       | Name                                  | Definition                                                                                                                                                                                                                                                    | Trigger calls                                                   | Asserts                                                                                                                                               |
| -------- | ------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- |
| FN-CD-01 | function with no arguments            | `willCallFunction` `zeroArgs`, args `[]`, returns `null`                                                                                                                                                                                                      | `zeroArgs()`                                                    | gives `null`                                                                                                                                          |
| FN-CD-02 | function with literal arguments       | `willCallFunction` `concatenate`, args `['example', 2]`, returns `'example2'`                                                                                                                                                                                 | `concatenate('example', 2)`                                     | gives `'example2'`                                                                                                                                    |
| FN-CD-03 | matcher in an argument                | `willCallFunction` `pageNumbers`, args `[anyInteger(2)]`, returns `'2 pages'`                                                                                                                                                                                 | `pageNumbers(2)`                                                | gives `'2 pages'`                                                                                                                                     |
| FN-CD-04 | matcher nested inside an argument     | `willCallFunction` `containsBanana`, args `[{ one: arrayContains({ banana: 'yellow' }) }]`, returns `namedMatch('void', anyNull())`, `responseName: 'returns void'`. Without the response name, it clashes with FN-CD-01's generated name `returns null`      | `containsBanana({ one: ['one', 'two', { banana: 'yellow' }] })` | gives `null`                                                                                                                                          |
| FN-CD-05 | complex return value, `stripMatchers` | `willCallFunction` `complexReturn`, args `[anyInteger(2)]`, returns `{ a: { b: anyInteger(2) }, c: 'd' }`                                                                                                                                                     | `complexReturn(2)`                                              | gives `{ a: { b: 2 }, c: 'd' }`, which equals `stripMatchers` of the return value (and, where the language has typed stripping, of the typed variant) |
| FN-CD-06 | states on a function interaction      | states `The map is not null`, `The key 'foo' is set to 'bar'`. `willCallFunction` `keyValueStore`, args `['foo']`, returns `'bar'`                                                                                                                            | `keyValueStore('foo')`                                          | gives `'bar'`, with no state handlers configured                                                                                                      |
| FN-CD-07 | function that throws                  | `willCallThrowingFunction` `throwsError`, args `[]`, `errorClassName` = plain custom error                                                                                                                                                                    | `throwsError()`                                                 | rejecting. A function error whose `errorClassName` matches                                                                                            |
| FN-CD-08 | function that throws error internals  | `willCallThrowingFunction` `throwsErrorWithInternals`, args `['example']`, `errorClassName` = error with internals, `errorInternals: shapedLike({ code: 123, detail: 'some detail' })`, `responseName: 'throwing an ErrorWithInternals with error internals'` | `throwsErrorWithInternals('example')`                           | a function error whose `errorClassName` matches, and whose `errorInternals` equals `{ code: 123, detail: 'some detail' }`                             |
| FN-CD-09 | named invocation                      | `willCallFunctionWithNamedArguments` `namedArgs`, `invocationName: 'named args with name and count'`, args `[{ name: 'example', count: anyInteger(2) }]`, returns `'example2'`                                                                                | `namedArgs({ name: 'example', count: 2 })`                      | gives `'example2'`                                                                                                                                    |
| FN-CD-10 | named invocation, throwing            | `willCallThrowingFunctionWithNamedArguments` `namedArgsThrows`, `invocationName: 'named args with name'`, args `[{ name: 'example' }]`, `errorClassName` = plain custom error, `message: stringContaining('went wrong', 'something went wrong')`              | `namedArgsThrows({ name: 'example' })`                          | a function error whose `errorClassName` matches                                                                                                       |
| FN-CD-11 | primitive matchers                    | `willCallFunction` `describeValues`, args `[anyBoolean(true), anyNumber(1.5), anyNull()]`, returns `and([anyString('true 1.5 null'), stringContaining('1.5', 'true 1.5 null')])`.                                                                             | `describeValues(true, 1.5, null)`                               | gives `'true 1.5 null'`                                                                                                                               |
| FN-CD-12 | array matchers                        | `willCallFunction` `total`, args `[arrayEachEntryMatchesWithExample(anyNumber(1), [1, 2, 3]), withExample(arrayLength({ minLength: 1, maxLength: 3 }), ['a', 'b'])]`, returns `arrayStartsWith([6, anyString('items')])`.                                     | `total([1, 2, 3], ['a', 'b'])`                                  | gives `[6, 'items']`                                                                                                                                  |
| FN-CD-13 | object matchers                       | `willCallFunction` `countKeys`, args `[withExample(and([objectEachKeyMatches(stringPrefix('id-', anyString('1'))), objectEachValueMatches(anyInteger(1))]), { 'id-1': 1, 'id-2': 2 })]`, returns `exactlyLike({ count: 2 })`.                                 | `countKeys({ 'id-1': 1, 'id-2': 2 })`                           | gives `{ count: 2 }`                                                                                                                                  |

### FN-ID: defining a contract as the function implementer

The test registers a real function with `registerFunction(handle, fn)`.
ContractCase calls it and checks the result. There is no trigger.

**States in this role.** The code under test is the implementer, so a state
on one of these interactions calls its state handler before the registered
function runs. `CORE-STATE` tests that with the implementer stand-in, so
there is no separate case here.

| ID       | Name                                 | Registered function                                                                                           | Definition                                                                                                                                                                                                                          |
| -------- | ------------------------------------ | ------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| FN-ID-01 | function with no arguments           | `NO ARG FUNCTION`: returns nothing                                                                            | `willReceiveFunctionCall`, args `[]`, returns `null`                                                                                                                                                                                |
| FN-ID-02 | function with literal arguments      | `HAS ARGS FUNCTION`: `(s, n) => s + n`                                                                        | `willReceiveFunctionCall`, args `['example', 2]`, returns `'example2'`                                                                                                                                                              |
| FN-ID-03 | matcher argument, invocation name    | `PAGE NUMBERS`: `(n) => n + ' pages'`                                                                         | `willReceiveNamedArgumentsToFunctionCall` (or `willReceiveFunctionCall` with `invocationName`), args `[anyInteger(2)]`, returns `'2 pages'`, `invocationName: 'page message'`                                                       |
| FN-ID-04 | function that throws                 | `THROWING FUNCTION`: throws the plain custom error                                                            | `willReceiveFunctionCallAndThrow`, args `[]`, `errorClassName` = plain custom error                                                                                                                                                 |
| FN-ID-05 | function that throws error internals | `THROWING FUNCTION WITH ERROR INTERNALS`: throws the error with internals, `code 123`, `detail 'some detail'` | `willReceiveFunctionCallAndThrow`, args `[]`, `errorInternals: shapedLike({ code: 123, detail: 'some detail' })`, `responseName: 'throwing an ErrorWithInternals with error internals'`                                             |
| FN-ID-06 | named invocation                     | `NAMED ARGS FUNCTION`: `({ name, count }) => name + count`                                                    | `willReceiveNamedArgumentsToFunctionCall`, `invocationName: 'named args with name and count'`, args `[{ name: 'example', count: anyInteger(2) }]`, returns `'example2'`                                                             |
| FN-ID-07 | named invocation, throwing           | `NAMED ARGS THROWING FUNCTION`: throws the plain custom error, message `something went wrong`                 | `willReceiveNamedArgumentsToFunctionCallAndThrow`, `invocationName: 'named args with name'`, args `[{ name: 'example' }]`, `errorClassName` = plain custom error, `message: stringContaining('went wrong', 'something went wrong')` |
| FN-ID-08 | registered function arities          | one function for each arity from 0 to 3 arguments                                                             | one `willReceiveFunctionCall` for each, with handle `ARITY <n> FUNCTION` and args `'a'`, `'b'`, `'c'`, echoing its arguments joined with commas                                                                                     |

FN-ID-08 stops at three arguments so that every language writes the same
contract. A wrapper that supports more arities (Java goes to seven) tests the
rest in a [wrapper-specific test](./DslTestChecklist.md#wrapper-specific-tests-outside-the-spec).

These cases are expected to fail. They use their own contract, written to a
temporary directory:

| ID       | Situation                                                    | Asserts                                                 |
| -------- | ------------------------------------------------------------ | ------------------------------------------------------- |
| FN-ID-09 | registered function throws, but the contract says it returns | expectations not met                                    |
| FN-ID-10 | registered function returns, but the contract says it throws | expectations not met                                    |
| FN-ID-11 | `endRecord()` after FN-ID-09 and FN-ID-10                    | expectations not met                                    |
| FN-ID-12 | `willReceiveFunctionCall` for a handle that isn't registered | configuration error, code `MISSING_REGISTERED_FUNCTION` |

### FN-IV: verifying a caller's contract as the function implementer

The verifier reads the function caller contract, and calls the functions the
test registers.

| ID       | Feature                                 | Setup                                                                                                                                                                                                                                                                 | Asserts                                                                                                |
| -------- | --------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------ |
| FN-IV-01 | `registerFunction` on the verifier      | `throwOnFail: true`. Registers every FN-CD function. `complexReturn` gives `b: 10`, which proves the matcher. `throwsErrorWithInternals` throws `code 456` and a different `detail`, which proves only the shape is checked. State handlers for FN-CD-06's two states | passes                                                                                                 |
| FN-IV-02 | function not registered at verification | as FN-IV-01, without registering `concatenate`                                                                                                                                                                                                                        | configuration error, code `MISSING_REGISTERED_FUNCTION`                                                |
| FN-IV-03 | state handlers run around the function  | verify the whole [FIX-04](#verifier-fixture-contracts) contract, with `throwOnFail: true`, [recording handlers](#the-recording-state-handler) (setup and teardown) for both states, and a `keyValueStore` that records `interaction`.                                 | `setup:The map is not null`, `setup:The key 'foo' is set to 'bar'`, `interaction`, then both teardowns |

### FN-CV: verifying an implementer's contract as the function caller

The verifier reads the function implementer contract. The test supplies a
trigger group for each invocation, which calls the mock function that
ContractCase provides.

**States in this role.** As in FN-CD, the code under test is the caller, so
no state handlers are needed.

| ID       | Feature                               | Setup                                                                                                                                                                                                                                                                                                                             | Asserts |
| -------- | ------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------- |
| FN-CV-01 | trigger groups for function contracts | `throwOnFail: true`. A trigger group per FN-ID-01…08 interaction, `An invocation of <HANDLE>(<args>)` (and `page message` for FN-ID-03). Success responses under both `returns <x>` and `returning <x>`. Error responses check `errorClassName`, and for FN-ID-05 that `errorInternals` has a number `code` and a string `detail` | passes  |

**Why both `returns X` and `returning X`?** Response descriptions changed
between ContractCase versions, so contracts on the broker can have either.
Registering both keeps older contracts verifiable. The same applies to
HTTP-CV-01.

---

## HTTP plugin suite

### HTTP-CD: defining a contract as the HTTP client

ContractCase starts a mock server. The trigger points the
[example API client](#example-http-api-client) at the mock's `baseUrl`.

**States in this role.** The code under test is the client, so no state
handlers are needed. A state names the situation, and supplies the default
value of each state variable, which the trigger reads (HTTP-CD-07…10).

| ID         | Name                                    | States                                               | Request                                                                                                                                                          | Response                                                                                                              | Trigger / asserts                                                                                                       |
| ---------- | --------------------------------------- | ---------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------- |
| HTTP-CD-01 | health check (named request)            | `Server is up`                                       | `namedMatch('Get health', { method: 'GET', path: '/health', headers: { accept: 'application/json' } })`                                                          | `200`, `{ status: 'up' }`                                                                                             | `health()` gives `'up'`                                                                                                 |
| HTTP-CD-02 | any status (reference to named request) | `Server is up`                                       | `referenceMatch('Get health')`. Runs after HTTP-CD-01 in the same contract                                                                                       | `200`, `shapedLike({ status: 'whatever' })`                                                                           | `health()` gives `'whatever'`                                                                                           |
| HTTP-CD-03 | not modified (two ordered states)       | `Server is up`, `With an active etag of abc123`      | `GET /health`, `accept: application/json`, `if-none-match: "abc123"`                                                                                             | `304`, no body                                                                                                        | `healthIfNoneMatch('"abc123"')` gives `'not-modified'`                                                                  |
| HTTP-CD-04 | down, any error status                  | `Server is down`                                     | `GET /health`                                                                                                                                                    | `httpStatusCode(['4XX', '5XX'])`, no body                                                                             | rejecting. The API error                                                                                                |
| HTTP-CD-05 | down, specific response                 | `Server is down`                                     | `GET /health`                                                                                                                                                    | `503`, `{ status: 'down' }`                                                                                           | rejecting. The API error                                                                                                |
| HTTP-CD-06 | array in a response                     | `Server is up`, `A user exists` `{ userId: '123' }`  | `GET /users/<userId>/tags` (path built as `stringPrefix('/users/', stringSuffix(stateVariable('userId'), '/tags'))`)                                             | `200`, `{ tags: arrayEachEntryMatches(anyString('someTag')) }`                                                        | `getUserTags(userId)` gives `['someTag']`.                                                                              |
| HTTP-CD-07 | user by query: exists                   | `Server is up`, `A user exists` `{ userId: '123' }`  | `GET /users`, query `{ id: stateVariable('userId') }`                                                                                                            | `200`, `{ userId: stateVariable('userId') }`                                                                          | `getUserByQuery(<userId>)`. `stripMatchers(body)` equals `{ userId: '123' }`, and the user equals it                    |
| HTTP-CD-08 | user by query: not found                | `Server is up`, `No users exist` `{ userId: '123' }` | as HTTP-CD-07                                                                                                                                                    | `404`, no body                                                                                                        | rejecting. The user-not-found error                                                                                     |
| HTTP-CD-09 | user by path: exists                    | `Server is up`, `A user exists` `{ userId: '123' }`  | `GET`, path `stringPrefix('/users/', stateVariable('userId'))`                                                                                                   | `200`, `{ name: anyString('john smith'), userId: stateVariable('userId') }`                                           | `getUserByPath(<userId>)`. `stripMatchers(body)` equals `{ userId: '123', name: 'john smith' }`, and the user equals it |
| HTTP-CD-10 | user by path: not found                 | `Server is up`, `No users exist` `{ userId: '123' }` | as HTTP-CD-09                                                                                                                                                    | `404`, no body                                                                                                        | rejecting. The user-not-found error                                                                                     |
| HTTP-CD-11 | bearer token header                     | `Server is up`                                       | `GET /health`, headers `{ authorization: bearerTokenHeaderValue(anyString('token')) }`                                                                           | `200`, `{ status: 'up' }`                                                                                             | `health()` with a bearer token gives `'up'`.                                                                            |
| HTTP-CD-12 | basic auth header                       | `Server is up`                                       | `GET /health`, headers `{ authorization: basicAuthHeaderValue(anyString('user'), anyString('pass')) }`                                                           | `200`, `{ status: 'up' }`                                                                                             | `health()` with a username and password gives `'up'`.                                                                   |
| HTTP-CD-13 | request with a body                     | `Server is up`                                       | `POST /users`, `content-type: application/json`, body `{ name: anyString('john smith') }`                                                                        | `201`, `{ active: anyBoolean(true), name: anyString('john smith'), score: anyNumber(0.5), userId: anyString('123') }` | `createUser({ name: 'john smith' })` gives a user that equals `stripMatchers(body)`.                                    |
| HTTP-CD-14 | encoded values in a body                | `Server is up`                                       | `POST /users`, body `{ avatar: base64Encoded(anyString('picture')), name: anyString('john smith'), preferences: stringifiedJson({ theme: anyString('dark') }) }` | as HTTP-CD-13                                                                                                         | `createUser` with an avatar and preferences gives a user.                                                               |
| HTTP-CD-15 | URI-encoded path segment                | `Server is up`, `No users exist` `{ userId: '123' }` | `GET`, path `stringPrefix('/users/', uriEncodedString(anyString('john smith')))`                                                                                 | `404`, no body                                                                                                        | `getUserByPath('john smith')` is rejecting. The user-not-found error.                                                   |

### HTTP-SD: defining a contract as the HTTP server

ContractCase sends real requests to the [example server](#example-http-server),
which runs inside the test. The suite config gives the
[state handlers](#states-and-state-handlers) and the server's
`baseUrlUnderTest` (in `mockConfig.http`). There are no triggers.

**States in this role.** The code under test is the server, so every state
needs a state handler. The handlers set the server up before the request is
sent, and the variables they return replace the defaults in the request
(HTTP-SD-07…09) and the expected response.

`HTTP-SD-n` defines the same interaction as `HTTP-CD-n` for `n` from 01 to
15, using `willReceiveHttpRequest`, with these exceptions:

- `HTTP-SD-01` and `HTTP-SD-02` use literal requests, without the
  named/reference match. Adding them changes the trigger group names that
  HTTP-CV-01 relies on, so do that in its own change, everywhere at once.
- `HTTP-SD-02`'s request is `GET /health`, with no headers.
- `HTTP-SD-09`'s body is `{ userId: stateVariable('userId') }` only.
- `HTTP-SD-10` uses the literal path `stringPrefix('/users/', '123')`. This
  proves that a server-side interaction without a state variable keeps the
  literal value. HTTP-CV-01 has a `"/users/123"` trigger group because of
  it.

| ID         | Mirrors    | Kind      |     | ID         | Mirrors    | Kind      |
| ---------- | ---------- | --------- | --- | ---------- | ---------- | --------- |
| HTTP-SD-01 | HTTP-CD-01 | success   |     | HTTP-SD-09 | HTTP-CD-09 | success   |
| HTTP-SD-02 | HTTP-CD-02 | success   |     | HTTP-SD-10 | HTTP-CD-10 | rejecting |
| HTTP-SD-03 | HTTP-CD-03 | success   |     | HTTP-SD-11 | HTTP-CD-11 | success   |
| HTTP-SD-04 | HTTP-CD-04 | rejecting |     | HTTP-SD-12 | HTTP-CD-12 | success   |
| HTTP-SD-05 | HTTP-CD-05 | rejecting |     | HTTP-SD-13 | HTTP-CD-13 | success   |
| HTTP-SD-06 | HTTP-CD-06 | success   |     | HTTP-SD-14 | HTTP-CD-14 | success   |
| HTTP-SD-07 | HTTP-CD-07 | success   |     | HTTP-SD-15 | HTTP-CD-15 | rejecting |
| HTTP-SD-08 | HTTP-CD-08 | rejecting |     |            |            |           |

These cases are specific to the server role. They write to a temporary
directory, so they don't change the HTTP server contract:

| ID         | Feature                               | Setup                                                                                                                                                                                | Asserts                                                                                         |
| ---------- | ------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------- |
| HTTP-SD-16 | top-level `baseUrlUnderTest`          | HTTP-SD-01, with `baseUrlUnderTest` set at the top level instead of in `mockConfig`                                                                                                  | passes                                                                                          |
| HTTP-SD-17 | state handlers run around the request | HTTP-SD-03, with [recording handlers](#the-recording-state-handler) (setup and teardown) for both states, and an example server that records `interaction` when it gets the request. | `setup:Server is up`, `setup:With an active etag of abc123`, `interaction`, then both teardowns |

### HTTP-SV: verifying a client's contract as the HTTP server

The verifier reads the HTTP client contract, and sends each request to the
[example server](#example-http-server).

| ID         | Feature                               | Setup                                                                                                                                                                             | Asserts                                                                                        |
| ---------- | ------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| HTTP-SV-01 | verification against a real server    | the example server, `baseUrlUnderTest`, the state handlers (with setup, teardown and returned variables). The handlers return a `userId` that differs from the contract's default | passes, which proves that returned state variables reach the request and the expected response |
| HTTP-SV-02 | state handlers run around the request | verify the whole [FIX-05](#verifier-fixture-contracts) contract, with `throwOnFail: true`, and the server and recording handlers from HTTP-SD-17.                                 | as HTTP-SD-17                                                                                  |

### HTTP-CV: verifying a server's contract as the HTTP client

The verifier reads the HTTP server contract, and starts a mock server. The
test supplies a trigger group for each request, which points the
[example API client](#example-http-api-client) at the mock.

**States in this role.** As in HTTP-CD, the code under test is the client,
so no state handlers are needed. A trigger reads state variables from its
setup.

| ID         | Feature                           | Setup                                                                                                                                                                    | Asserts |
| ---------- | --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------- |
| HTTP-CV-01 | trigger groups for HTTP contracts | a trigger group for every request description in the HTTP server contract. Success responses under both `returns …` and `…`. At least one trigger reads a state variable | passes  |

---

## Feature inventory

This maps every feature from the [sources of truth](#where-the-feature-set-comes-from)
to the cases that exercise it. Add a row whenever a source gains a feature.

### Configuration, operations, callbacks and errors

| Feature                                                   | Source                | Cases                                                                                                |
| --------------------------------------------------------- | --------------------- | ---------------------------------------------------------------------------------------------------- |
| `providerName`, `consumerName`                            | config                | every suite. CORE-CFG-06, CORE-FILE-09                                                               |
| `logLevel`                                                | config                | CORE-RPT-01, CORE-RPT-02                                                                             |
| `contractDir`                                             | config                | CORE-FILE-01, CORE-FILE-06, CORE-FILE-08, CORE-CFG-08                                                |
| `contractFilename`                                        | config                | CORE-FILE-07                                                                                         |
| `contractsToWrite`                                        | config                | CORE-FILE-02, CORE-FILE-03                                                                           |
| `changedContracts`                                        | config                | CORE-FILE-04, CORE-FILE-05                                                                           |
| `publish`                                                 | config                | BRK-01, BRK-05, BRK-06                                                                               |
| `brokerBaseUrl`, `brokerCiAccessToken`, `brokerBasicAuth` | config                | BRK-01, BRK-02, BRK-07                                                                               |
| `autoVersionFrom`                                         | config                | BRK-03                                                                                               |
| `printResults`                                            | config                | CORE-RPT-03, CORE-RPT-04                                                                             |
| `throwOnFail`                                             | config                | FN-IV-01, CORE-CFG-05, CORE-CFG-08                                                                   |
| `stateHandlers` (setup, teardown, returned variables)     | config                | CORE-STATE-\*, HTTP-SD-\*, HTTP-SV-\*, FN-IV-01, FN-IV-03                                            |
| `triggers` (trigger groups)                               | config                | FN-CV-01, HTTP-CV-01                                                                                 |
| `trigger` / `testResponse` / `testErrorResponse`          | config                | FN-CD-\*, HTTP-CD-\*, CORE-RPT-06…13                                                                 |
| `baseUrlUnderTest` (top level)                            | config                | HTTP-SD-16                                                                                           |
| `mockConfig`                                              | config                | HTTP-SD-\*, HTTP-SV-01, CORE-CFG-06                                                                  |
| `adviceOverrides`                                         | config                | CORE-CFG-07                                                                                          |
| per-interaction config                                    | config                | CORE-CFG-06, CORE-STATE-07, CORE-STATE-10                                                            |
| `testRunId` (generated by the wrapper, never exposed)     | config                | every suite (see [AddingDsl.md](./AddingDsl.md))                                                     |
| begin and end definition (`endRecord`)                    | `DefinitionRequest`   | CORE-CFG-01…03, CORE-FILE-02, CORE-FILE-03                                                           |
| `runInteraction` / `runRejectingInteraction`              | `DefinitionRequest`   | FN-CD, FN-ID, HTTP-CD, HTTP-SD                                                                       |
| `stripMatchers`                                           | `DefinitionRequest`   | FN-CD-05, HTTP-CD-07, HTTP-CD-09, HTTP-CD-13                                                         |
| `loadPlugins` (definer, verifier)                         | both requests         | CORE-PLG-\*                                                                                          |
| `registerFunction` (definer, verifier)                    | both requests         | FN-ID-\*, FN-IV-01, FN-IV-02                                                                         |
| `availableContractDescriptions`                           | `VerificationRequest` | CORE-FILE-08                                                                                         |
| prepare, run and close verification, with result          | `VerificationRequest` | CORE-CFG-08, CORE-CFG-09, CORE-STATE-14                                                              |
| state handler callback                                    | `ContractResponse`    | CORE-STATE-\*, HTTP-SD-17, HTTP-SV-02, FN-IV-03                                                      |
| trigger callback                                          | `ContractResponse`    | FN-CD, HTTP-CD, FN-CV-01, HTTP-CV-01                                                                 |
| registered function callback                              | `ContractResponse`    | FN-ID, FN-IV-01                                                                                      |
| log callback                                              | `ContractResponse`    | CORE-RPT-01, CORE-RPT-02, CORE-RPT-05                                                                |
| print match error, message error and test title callbacks | `ContractResponse`    | CORE-RPT-03, CORE-RPT-04                                                                             |
| `ContractCaseConfigurationError` and error codes          | errors                | CORE-CFG-01, CORE-FILE-04, CORE-STATE-15…18, CORE-RPT-06…13, CORE-PLG-03, BRK-06, FN-ID-12, FN-IV-02 |
| `ContractCaseExpectationsNotMet`                          | errors                | CORE-RPT-07, CORE-RPT-09, CORE-RPT-11, FN-ID-09…11                                                   |
| `FunctionCompletedExceptionally` (+ `errorInternals`)     | errors                | FN-CD-07, FN-CD-08, FN-CV-01                                                                         |
| user-facing stack trace                                   | errors                | CORE-RPT-06…10                                                                                       |
| `ContractCaseCoreError`                                   | errors                | **none.** A core crash can't be triggered on purpose yet. Needs a test hook in the connector         |

### Matchers, interactions and states

Every DSL declaration must be used by at least one case, in a suite where
it's likely to be used. The
[comparison between languages](#the-same-contracts-in-every-language) then
proves that every wrapper builds it the same way.

| Construct                                                                                   | Cases                                                         |
| ------------------------------------------------------------------------------------------- | ------------------------------------------------------------- |
| `anyBoolean`                                                                                | FN-CD-11, HTTP-CD-13                                          |
| `anyInteger`                                                                                | FN-CD-03, FN-CD-13                                            |
| `anyNull`                                                                                   | FN-CD-04, FN-CD-11                                            |
| `anyNumber`                                                                                 | FN-CD-11, FN-CD-12, HTTP-CD-13                                |
| `anyString`                                                                                 | HTTP-CD-06, HTTP-CD-09, FN-CD-11                              |
| `arrayContains`                                                                             | FN-CD-04                                                      |
| `arrayEachEntryMatches`                                                                     | HTTP-CD-06                                                    |
| `arrayEachEntryMatchesWithExample`                                                          | FN-CD-12                                                      |
| `arrayLength`                                                                               | FN-CD-12                                                      |
| `arrayStartsWith`                                                                           | FN-CD-12                                                      |
| `objectEachKeyMatches`, `objectEachValueMatches`                                            | FN-CD-13                                                      |
| `stringContaining`                                                                          | FN-CD-10, FN-CD-11                                            |
| `stringPrefix`                                                                              | HTTP-CD-06, HTTP-CD-09, FN-CD-13                              |
| `stringSuffix`                                                                              | HTTP-CD-06                                                    |
| `stringifiedJson`, `base64Encoded`                                                          | HTTP-CD-14                                                    |
| `uriEncodedString`                                                                          | HTTP-CD-15                                                    |
| `exactlyLike`                                                                               | FN-CD-13                                                      |
| `shapedLike`                                                                                | HTTP-CD-02, FN-CD-08                                          |
| `and`                                                                                       | FN-CD-11, FN-CD-13                                            |
| `namedMatch`                                                                                | HTTP-CD-01, FN-CD-04                                          |
| `referenceMatch`                                                                            | HTTP-CD-02                                                    |
| `withExample`                                                                               | FN-CD-12, FN-CD-13                                            |
| `changeLogLevel`                                                                            | CORE-RPT-05                                                   |
| `stateVariable`                                                                             | HTTP-CD-06…10                                                 |
| `stringStateVariable`                                                                       | JS only, no case (it matches the same way as `stateVariable`) |
| `httpRequest`, `httpResponse`                                                               | HTTP-CD-\*, HTTP-SD-\* (through the interactions)             |
| `httpStatusCode` (a list of codes; a single code is the literal status in every other case) | HTTP-CD-04                                                    |
| `bearerTokenHeaderValue`                                                                    | HTTP-CD-11                                                    |
| `basicAuthHeaderValue`                                                                      | HTTP-CD-12                                                    |
| `functionArguments`, `functionNamedArguments`, `functionReturnValue`, `functionThrownError` | FN-CD-\*, FN-ID-\* (through the interactions)                 |
| `willSendHttpRequest`                                                                       | HTTP-CD-\*                                                    |
| `willReceiveHttpRequest`                                                                    | HTTP-SD-\*                                                    |
| `willCallFunction`                                                                          | FN-CD-01…06, FN-CD-11…13                                      |
| `willCallFunctionWithNamedArguments`                                                        | FN-CD-09                                                      |
| `willCallThrowingFunction`                                                                  | FN-CD-07, FN-CD-08                                            |
| `willCallThrowingFunctionWithNamedArguments`                                                | FN-CD-10                                                      |
| `willReceiveFunctionCall`                                                                   | FN-ID-01, FN-ID-02, FN-ID-08                                  |
| `willReceiveNamedArgumentsToFunctionCall`                                                   | FN-ID-03, FN-ID-06                                            |
| `willReceiveFunctionCallAndThrow`                                                           | FN-ID-04, FN-ID-05                                            |
| `willReceiveNamedArgumentsToFunctionCallAndThrow`                                           | FN-ID-07                                                      |
| `inState`                                                                                   | HTTP-CD-01, FN-CD-06                                          |
| `inStateWithVariables`                                                                      | HTTP-CD-06…10                                                 |

Variants that are idiom are fine (for example, JS folds
`arrayEachEntryMatchesWithExample` into an optional `example` argument of
`arrayEachEntryMatches`), as long as the contract is the same.

---

## Implementing a new language wrapper

Read [AddingDsl.md](./AddingDsl.md) first, for the hard rules and the
connector mapping. Then work through the spec in this order. Each milestone
builds on the one before.

1. **Plumbing.** Start the connector, then map config and errors. _Done when:_
   CORE-CFG-01 passes, which proves the round trip and the error-code
   mapping.
2. **Function plugin, definition.** The DSL for matchers, states and function
   interactions, the definer, triggers, test responses, `stripMatchers`, and
   `registerFunction`. _Done when:_ FN-CD-\* and FN-ID-\* pass.
3. **Function plugin, verification.** The verifier, state handlers and
   trigger groups. _Done when:_ FN-IV-\* and FN-CV-\* pass.
4. **HTTP plugin.** Build the example client and server fixtures. _Done
   when:_ HTTP-CD-\*, HTTP-SD-\*, HTTP-SV-\* and HTTP-CV-\* pass.
5. **The same contracts.** _Done when:_ every contract the wrapper has
   written so far equals its
   [reference contract](#the-same-contracts-in-every-language). Do this
   before the core suite, because it finds mistakes in the DSL that the
   cases above can't see.
6. **Configuration and contract files.** _Done when:_ CORE-CFG-\* and
   CORE-FILE-\* pass.
7. **State handlers.** _Done when:_ CORE-STATE-\* passes.
8. **Reporting.** _Done when:_ CORE-RPT-\* passes.
9. **Plugin loading.** _Done when:_ CORE-PLG-\* passes.
10. **Broker.** _Done when:_ BRK-\* passes.
11. **Documentation.** Add the `example-extract` markers (see
    [Documentation examples](#documentation-examples)), and add the
    language's tab to the docs site.

A wrapper is ready to release when every case in its checklist column is ✅
(or N/A with an accepted reason), and its contracts equal the reference
contracts. Add the column to the checklist at the start of milestone 1, with
every case ❌, and update it as you go.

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
| `_creating-a-contract`                        | definer setup                                  | HTTP-CD suite setup  |
| `_defining-an-example`                        | a plain `willSendHttpRequest`                  | HTTP-CD-09           |
| `_defining-an-example-config`                 | trigger and test response                      | HTTP-CD-09           |
| `_defining-an-example-states`                 | an interaction with states                     | HTTP-CD-09           |
| `_defining-states`                            | a list of states                               | HTTP-CD-07           |
| `_defining-states-order`                      | the order states run in                        | HTTP-CD-03           |
| `_matchers-intro`                             | `anyString` in a body                          | HTTP-CD-09           |
| `_matchers-state-no-vars`                     | state without variables                        | HTTP-CD-07           |
| `_matchers-state-with-vars`                   | state with variables                           | HTTP-CD-07           |
| `_matchers-state-vars-complete`               | a full interaction with state variables        | HTTP-CD-09           |
| `_state-variables`                            | `inStateWithVariables`                         | HTTP-CD-07           |
| `_state-matchers`                             | `stringPrefix` + `stateVariable` in a path     | HTTP-CD-09           |
| `_trigger-http-client`                        | a trigger reading a state variable             | HTTP-CD-09           |
| `_trigger-type`                               | the trigger type                               | – (type declaration) |
| `_end-record`                                 | `endRecord()`                                  | CORE-CFG-02          |
| `_function-caller-define`                     | `willCallFunction`                             | FN-CD-02             |
| `_function-caller-throwing`                   | `willCallThrowingFunction`                     | FN-CD-07             |
| `_function-caller-throwing-error-internals`   | `errorInternals`                               | FN-CD-08             |
| `_function-receiver-define`                   | `willReceiveFunctionCall` + `registerFunction` | FN-ID-02             |
| `_function-receiver-marshaller`               | marshalling arguments                          | FN-ID-03             |
| `_function-receiver-throwing`                 | `willReceiveFunctionCallAndThrow`              | FN-ID-04             |
| `_function-receiver-throwing-error-internals` | throwing with `errorInternals`                 | FN-ID-05             |
| `_http-server-state-handlers`                 | server state handlers                          | HTTP-SD suite setup  |
| `_http-server-config`                         | `baseUrlUnderTest` + state handlers            | HTTP-SD suite setup  |
| `_http-server-interactions`                   | `willReceiveHttpRequest`                       | HTTP-SD-01           |
| `_verify-register-functions`                  | `registerFunction` on a verifier               | FN-IV-01             |
| `_verify-register-marshaller`                 | marshalling in a registered function           | FN-IV-01             |
| `_verify-trigger-groups`                      | trigger groups                                 | HTTP-CV-01           |
| `_verify-trigger-state-variables`             | a trigger group reading a state variable       | HTTP-CV-01           |
| `_verifying-state-handlers`                   | state handlers at verification                 | HTTP-SV-01           |
