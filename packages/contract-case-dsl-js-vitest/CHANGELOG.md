# Changelog

## [0.32.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/contract-case-vitest-v0.31.4...@contract-case/contract-case-vitest-v0.32.0) (2026-12-30)


### ⚠ BREAKING CHANGES

* **js:** Missing a test function now correctly returns an error MISSING_TEST_FUNCTION instead of INVALID_CONFIG. This is marked as a breaking change, as some users may be relying on the error codes in their own wrappers.

### Features

* **js:** `invocationName`, and `responseName` are now supported in function contracts ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** Added `referenceMatch` matcher (convenience version of `namedMatch` without the ambiguity of `namedMatch`), and also added the function matchers (`functionArguments`,  `functionNamedArguments`, `functionReturnValue` and `functionThrownError`) ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** both the `defineContract` DSL and the `ContractCaseDefiner` lower level object can now be given a custom `ContractCasePrinter`. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))


### Bug Fixes

* A trigger function that returned when it was expected to throw now no longer contains an internal stack trace ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** `closePreparedVerification` now returns the verification result ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** A testResponse function that failed now throws a `ContractCaseExpectationsNotMet` This is for consistency with the Java side. Previously it threw a `ConfigurationError`. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** A trigger function that threw when it was expected to return a value now contains the user's stack trace from the trigger function ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** Added `changeLogLevel` matcher, as a synonym for the `logLevel` matcher that doesn't collide in other languages. The `logLevel` matcher is now deprecated and will be removed in a future version. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** Missing a test function now correctly returns an error MISSING_TEST_FUNCTION instead of INVALID_CONFIG. This is marked as a breaking change, as some users may be relying on the error codes in their own wrappers. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** On our error objects, correct spelling of `userFacingStacktrace` -&gt; `userFacingStackTrace`. This shouldn't affect any users unless you're doing anything custom. We've kept the old spelling as a deprecated fallback, and will remove it in a future version. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** The contract file contained `_case:MockHttpClient` when it should have contained `_case:MockHttpServer`. This doesn't affect behaviour, but it does mean contract files will need to be regenerated. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** You can now put `namedMatch` around an HTTP request definition ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/contract-case-dsl-js bumped from 0.31.4 to 0.32.0
  * devDependencies
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.4 to 0.32.0

## [0.31.4](https://github.com/case-contract-testing/contract-case/compare/@contract-case/contract-case-vitest-v0.31.3...@contract-case/contract-case-vitest-v0.31.4) (2026-10-08)


### Miscellaneous Chores

* **@contract-case/contract-case-vitest:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/contract-case-dsl-js bumped from 0.31.3 to 0.31.4
  * devDependencies
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.3 to 0.31.4

## [0.31.3](https://github.com/case-contract-testing/contract-case/compare/@contract-case/contract-case-vitest-v0.31.2...@contract-case/contract-case-vitest-v0.31.3) (2026-10-02)


### Features

* Mark vitest ^5.0.0 as supported ([152d583](https://github.com/case-contract-testing/contract-case/commit/152d5832e685fd7688c974ee6553044fc82370c3))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/contract-case-dsl-js bumped from 0.31.2 to 0.31.3
  * devDependencies
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.2 to 0.31.3

## [0.31.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/contract-case-vitest-v0.31.1...@contract-case/contract-case-vitest-v0.31.2) (2026-08-31)


### Miscellaneous Chores

* **@contract-case/contract-case-vitest:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/contract-case-dsl-js bumped from 0.31.1 to 0.31.2
  * devDependencies
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.1 to 0.31.2

## [0.31.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/contract-case-vitest-v0.31.0...@contract-case/contract-case-vitest-v0.31.1) (2026-08-31)


### Bug Fixes

* **vitest:** Bump peer dependency to include vitest 4.x - this worked previously, but now it is explicit ([88b56e8](https://github.com/case-contract-testing/contract-case/commit/88b56e8707911cc5d6849b9237076504502f148e))
* **vitest:** Enable coloured logging, previously colours were stripped because of the way vitest runners work ([3ef9cc2](https://github.com/case-contract-testing/contract-case/commit/3ef9cc24bf034f7c45e6d3ce97e46d5eca061823))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/contract-case-dsl-js bumped from 0.31.0 to 0.31.1
  * devDependencies
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.0 to 0.31.1

## [0.31.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/contract-case-vitest-v0.30.1...@contract-case/contract-case-vitest-v0.31.0) (2026-08-28)


### Miscellaneous Chores

* **@contract-case/contract-case-vitest:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/contract-case-dsl-js bumped from 0.30.1 to 0.31.0
  * devDependencies
    * @contract-case/eslint-config-case-maintainer bumped from 0.30.1 to 0.31.0

## [0.30.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/contract-case-vitest-v0.30.0...@contract-case/contract-case-vitest-v0.30.1) (2026-07-18)


### Features

* Add vitest bindings with the same interface as the jest interface, and extract common TS-side user code to a shared package, `contract-case-dsl-js`, useful for anyone building non-jest or non-vitest bindings ([#1328](https://github.com/case-contract-testing/contract-case/issues/1328)) ([83534d1](https://github.com/case-contract-testing/contract-case/commit/83534d1b9a6a99da89e4b5ec3d4a89d995bc5a3d))


### Bug Fixes

* **vitest:** Correctly export ESM instead of CJS for the vitest bindings. This might sound like a breaking change, but because of the way vitest works, it could never have worked before ([9202ab6](https://github.com/case-contract-testing/contract-case/commit/9202ab66a392c21f7f669285748eea120e2af523))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/contract-case-dsl-js bumped from 0.30.0 to 0.30.1
  * devDependencies
    * @contract-case/eslint-config-case-maintainer bumped from 0.30.0 to 0.30.1

## [0.30.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/contract-case-dsl-js-vitest-v0.29.1...@contract-case/contract-case-dsl-js-vitest-v0.30.0) (2026-07-05)


### Features

* Add vitest bindings with the same interface as the jest interface, and extract common TS-side user code to a shared package, `contract-case-dsl-js`, useful for anyone building non-jest or non-vitest bindings ([#1328](https://github.com/case-contract-testing/contract-case/issues/1328)) ([83534d1](https://github.com/case-contract-testing/contract-case/commit/83534d1b9a6a99da89e4b5ec3d4a89d995bc5a3d))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/contract-case-dsl-js bumped from 0.29.1 to 0.30.0
  * devDependencies
    * @contract-case/eslint-config-case-maintainer bumped from 0.29.1 to 0.30.0
