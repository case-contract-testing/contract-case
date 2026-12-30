# Changelog

## [0.32.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.31.4...@contract-case/case-definition-dsl-v0.32.0) (2026-12-30)


### ⚠ BREAKING CHANGES

* **js:** Missing a test function now correctly returns an error MISSING_TEST_FUNCTION instead of INVALID_CONFIG. This is marked as a breaking change, as some users may be relying on the error codes in their own wrappers.
* There were some rare cases where it was possible for state variables to incorrectly be matched exactly. Now, all state variables are matched by an implied `shapedLike`, as intended. This isn't strictly a breaking change, but may result in some contracts needing to be rewritten. If you run into `OVERWRITE_CONTRACTS_NEEDED` after updating, regenerate with `changedContracts` set to overwrite.
* **java:** A trigger with no test response now throws the error code `MISSING_TEST_FUNCTION` instead of `INVALID_CONFIG`. This is marked as a breaking change, as some users may be relying on the error codes in their own wrappers.

### Features

* **java:** `availableContractDescriptions()` is now implemented ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))
* **java:** Functions that return `null` are now supported. We still recommend you don't have contracts where returning `null` has meaning other than "no object". As a side effect of this, some matcher fields previously marked as `@NotNull` are now `@Nullable` ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))
* **java:** Now matchers generate multiple constructors where some parameters are optional. ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))
* **js:** `invocationName`, and `responseName` are now supported in function contracts ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** Added `referenceMatch` matcher (convenience version of `namedMatch` without the ambiguity of `namedMatch`), and also added the function matchers (`functionArguments`,  `functionNamedArguments`, `functionReturnValue` and `functionThrownError`) ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** both the `defineContract` DSL and the `ContractCaseDefiner` lower level object can now be given a custom `ContractCasePrinter`. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))


### Bug Fixes

* A trigger function that returned when it was expected to throw now no longer contains an internal stack trace ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **java:** A trigger with no test response now throws the error code `MISSING_TEST_FUNCTION` instead of `INVALID_CONFIG`. This is marked as a breaking change, as some users may be relying on the error codes in their own wrappers. ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))
* **java:** The StringifiedJson matcher now works ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))
* **js:** `closePreparedVerification` now returns the verification result ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** A testResponse function that failed now throws a `ContractCaseExpectationsNotMet` This is for consistency with the Java side. Previously it threw a `ConfigurationError`. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** A trigger function that threw when it was expected to return a value now contains the user's stack trace from the trigger function ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** Added `changeLogLevel` matcher, as a synonym for the `logLevel` matcher that doesn't collide in other languages. The `logLevel` matcher is now deprecated and will be removed in a future version. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** Missing a test function now correctly returns an error MISSING_TEST_FUNCTION instead of INVALID_CONFIG. This is marked as a breaking change, as some users may be relying on the error codes in their own wrappers. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** On our error objects, correct spelling of `userFacingStacktrace` -&gt; `userFacingStackTrace`. This shouldn't affect any users unless you're doing anything custom. We've kept the old spelling as a deprecated fallback, and will remove it in a future version. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** The contract file contained `_case:MockHttpClient` when it should have contained `_case:MockHttpServer`. This doesn't affect behaviour, but it does mean contract files will need to be regenerated. ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* **js:** You can now put `namedMatch` around an HTTP request definition ([3618e79](https://github.com/case-contract-testing/contract-case/commit/3618e7983a48af224ec723559075666af95b90cc))
* There were some rare cases where it was possible for state variables to incorrectly be matched exactly. Now, all state variables are matched by an implied `shapedLike`, as intended. This isn't strictly a breaking change, but may result in some contracts needing to be rewritten. If you run into `OVERWRITE_CONTRACTS_NEEDED` after updating, regenerate with `changedContracts` set to overwrite. ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.31.4 to 0.32.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.31.4 to 0.32.0
    * @contract-case/case-entities-internal bumped from 0.31.4 to 0.32.0
    * @contract-case/case-plugin-dsl-types bumped from 0.31.4 to 0.32.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.31.4 to 0.32.0
    * @contract-case/case-maintainer-config bumped from 0.31.4 to 0.32.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.4 to 0.32.0

## [0.31.4](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.31.3...@contract-case/case-definition-dsl-v0.31.4) (2026-10-08)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.31.3 to 0.31.4
    * @contract-case/case-core-plugin-http-dsl bumped from 0.31.3 to 0.31.4
    * @contract-case/case-entities-internal bumped from 0.31.3 to 0.31.4
    * @contract-case/case-plugin-dsl-types bumped from 0.31.3 to 0.31.4
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.31.3 to 0.31.4
    * @contract-case/case-maintainer-config bumped from 0.31.3 to 0.31.4
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.3 to 0.31.4

## [0.31.3](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.31.2...@contract-case/case-definition-dsl-v0.31.3) (2026-10-02)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.31.2 to 0.31.3
    * @contract-case/case-core-plugin-http-dsl bumped from 0.31.2 to 0.31.3
    * @contract-case/case-entities-internal bumped from 0.31.2 to 0.31.3
    * @contract-case/case-plugin-dsl-types bumped from 0.31.2 to 0.31.3
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.31.2 to 0.31.3
    * @contract-case/case-maintainer-config bumped from 0.31.2 to 0.31.3
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.2 to 0.31.3

## [0.31.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.31.1...@contract-case/case-definition-dsl-v0.31.2) (2026-08-31)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.31.1 to 0.31.2
    * @contract-case/case-core-plugin-http-dsl bumped from 0.31.1 to 0.31.2
    * @contract-case/case-entities-internal bumped from 0.31.1 to 0.31.2
    * @contract-case/case-plugin-dsl-types bumped from 0.31.1 to 0.31.2
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.31.1 to 0.31.2
    * @contract-case/case-maintainer-config bumped from 0.31.1 to 0.31.2
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.1 to 0.31.2

## [0.31.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.31.0...@contract-case/case-definition-dsl-v0.31.1) (2026-08-31)


### Features

* **functions:** Add payload matching for thrown function errors. Also fixes a bug in typescript, where errors in function contracts didn't behave correctly ([#1404](https://github.com/case-contract-testing/contract-case/issues/1404)) ([b3f127d](https://github.com/case-contract-testing/contract-case/commit/b3f127dbbf7ee6982712102a769f4a5056bc04d5))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.31.0 to 0.31.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.31.0 to 0.31.1
    * @contract-case/case-entities-internal bumped from 0.31.0 to 0.31.1
    * @contract-case/case-plugin-dsl-types bumped from 0.31.0 to 0.31.1
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.31.0 to 0.31.1
    * @contract-case/case-maintainer-config bumped from 0.31.0 to 0.31.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.0 to 0.31.1

## [0.31.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.30.1...@contract-case/case-definition-dsl-v0.31.0) (2026-08-28)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.30.1 to 0.31.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.30.1 to 0.31.0
    * @contract-case/case-entities-internal bumped from 0.30.1 to 0.31.0
    * @contract-case/case-plugin-dsl-types bumped from 0.30.1 to 0.31.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.30.1 to 0.31.0
    * @contract-case/case-maintainer-config bumped from 0.30.1 to 0.31.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.30.1 to 0.31.0

## [0.30.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.30.0...@contract-case/case-definition-dsl-v0.30.1) (2026-07-18)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.30.0 to 0.30.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.30.0 to 0.30.1
    * @contract-case/case-entities-internal bumped from 0.30.0 to 0.30.1
    * @contract-case/case-plugin-dsl-types bumped from 0.30.0 to 0.30.1
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.30.0 to 0.30.1
    * @contract-case/case-maintainer-config bumped from 0.30.0 to 0.30.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.30.0 to 0.30.1

## [0.30.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.29.1...@contract-case/case-definition-dsl-v0.30.0) (2026-07-05)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.29.1 to 0.30.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.29.1 to 0.30.0
    * @contract-case/case-entities-internal bumped from 0.29.1 to 0.30.0
    * @contract-case/case-plugin-dsl-types bumped from 0.29.1 to 0.30.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.29.1 to 0.30.0
    * @contract-case/case-maintainer-config bumped from 0.29.1 to 0.30.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.29.1 to 0.30.0

## [0.29.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.29.0...@contract-case/case-definition-dsl-v0.29.1) (2026-06-04)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.29.0 to 0.29.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.29.0 to 0.29.1
    * @contract-case/case-entities-internal bumped from 0.29.0 to 0.29.1
    * @contract-case/case-plugin-dsl-types bumped from 0.29.0 to 0.29.1
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.29.0 to 0.29.1
    * @contract-case/case-maintainer-config bumped from 0.29.0 to 0.29.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.29.0 to 0.29.1

## [0.29.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.28.2...@contract-case/case-definition-dsl-v0.29.0) (2026-05-31)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.28.2 to 0.29.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.28.2 to 0.29.0
    * @contract-case/case-entities-internal bumped from 0.28.2 to 0.29.0
    * @contract-case/case-plugin-dsl-types bumped from 0.28.2 to 0.29.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.28.2 to 0.29.0
    * @contract-case/case-maintainer-config bumped from 0.28.2 to 0.29.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.28.2 to 0.29.0

## [0.28.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.28.1...@contract-case/case-definition-dsl-v0.28.2) (2026-02-12)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.28.1 to 0.28.2
    * @contract-case/case-core-plugin-http-dsl bumped from 0.28.1 to 0.28.2
    * @contract-case/case-entities-internal bumped from 0.28.1 to 0.28.2
    * @contract-case/case-plugin-dsl-types bumped from 0.28.1 to 0.28.2
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.28.1 to 0.28.2
    * @contract-case/case-maintainer-config bumped from 0.28.1 to 0.28.2
    * @contract-case/eslint-config-case-maintainer bumped from 0.28.1 to 0.28.2

## [0.28.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.28.0...@contract-case/case-definition-dsl-v0.28.1) (2026-01-19)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.28.0 to 0.28.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.28.0 to 0.28.1
    * @contract-case/case-entities-internal bumped from 0.28.0 to 0.28.1
    * @contract-case/case-plugin-dsl-types bumped from 0.28.0 to 0.28.1
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.28.0 to 0.28.1
    * @contract-case/case-maintainer-config bumped from 0.28.0 to 0.28.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.28.0 to 0.28.1

## [0.28.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.27.3...@contract-case/case-definition-dsl-v0.28.0) (2025-12-14)


### ⚠ BREAKING CHANGES

* **definition-dsl:** Deprecate io.contract_testing.contractcase.definitions, it is no longer published by this package. Ultimately, we will remove @contract-case/case-definition-dsl in favour of the new generator package. This is a breaking change because the definitions package is no longer required (or usable by) the java packages.
* In order to support the upcoming replacement of JSii, the function invocation matcher has changed to no longer have the function name associated with it, it is now injected by the plugin at runtime. This is not a functional change, but it is still a breaking change as contracts with function plugins will have different definitions and will need to be updated.

### Miscellaneous Chores

* **definition-dsl:** Deprecate io.contract_testing.contractcase.definitions, it is no longer published by this package. Ultimately, we will remove @contract-case/case-definition-dsl in favour of the new generator package. This is a breaking change because the definitions package is no longer required (or usable by) the java packages. ([bf1c94c](https://github.com/case-contract-testing/contract-case/commit/bf1c94c8283301bfd5b0d4ef9251165b9ca1c9d1))


### Code Refactoring

* In order to support the upcoming replacement of JSii, the function invocation matcher has changed to no longer have the function name associated with it, it is now injected by the plugin at runtime. This is not a functional change, but it is still a breaking change as contracts with function plugins will have different definitions and will need to be updated. ([d1e5762](https://github.com/case-contract-testing/contract-case/commit/d1e57627e85609b4cbdf7d3b7d61bd6f0a97af29))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.27.3 to 0.28.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.27.3 to 0.28.0
    * @contract-case/case-entities-internal bumped from 0.27.3 to 0.28.0
    * @contract-case/case-plugin-dsl-types bumped from 0.27.3 to 0.28.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.27.3 to 0.28.0
    * @contract-case/case-maintainer-config bumped from 0.27.3 to 0.28.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.27.3 to 0.28.0

## [0.27.3](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.27.2...@contract-case/case-definition-dsl-v0.27.3) (2025-10-25)


### Features

* **core:** Contracts now contain the hash in their metadata ([a5b4b92](https://github.com/case-contract-testing/contract-case/commit/a5b4b92a35713fca055d99e96727ca567106a0f3))
* **functions:** Add ability to give a collection of arguments an invocation name ([021d2d4](https://github.com/case-contract-testing/contract-case/commit/021d2d496644a1a1930ddb5cebbc419b2ae0c141))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.27.2 to 0.27.3
    * @contract-case/case-core-plugin-http-dsl bumped from 0.27.2 to 0.27.3
    * @contract-case/case-entities-internal bumped from 0.27.2 to 0.27.3
    * @contract-case/case-plugin-dsl-types bumped from 0.27.2 to 0.27.3
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.27.2 to 0.27.3
    * @contract-case/case-maintainer-config bumped from 0.27.2 to 0.27.3
    * @contract-case/eslint-config-case-maintainer bumped from 0.27.2 to 0.27.3

## [0.27.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.27.1...@contract-case/case-definition-dsl-v0.27.2) (2025-08-26)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.27.1 to 0.27.2
    * @contract-case/case-core-plugin-http-dsl bumped from 0.27.1 to 0.27.2
    * @contract-case/case-entities-internal bumped from 0.27.1 to 0.27.2
    * @contract-case/case-plugin-dsl-types bumped from 0.27.1 to 0.27.2
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.27.1 to 0.27.2
    * @contract-case/case-maintainer-config bumped from 0.27.1 to 0.27.2
    * @contract-case/eslint-config-case-maintainer bumped from 0.27.1 to 0.27.2

## [0.27.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.27.0...@contract-case/case-definition-dsl-v0.27.1) (2025-08-20)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.27.0 to 0.27.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.27.0 to 0.27.1
    * @contract-case/case-entities-internal bumped from 0.27.0 to 0.27.1
    * @contract-case/case-plugin-dsl-types bumped from 0.27.0 to 0.27.1
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.27.0 to 0.27.1
    * @contract-case/case-maintainer-config bumped from 0.27.0 to 0.27.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.27.0 to 0.27.1

## [0.27.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.26.1...@contract-case/case-definition-dsl-v0.27.0) (2025-07-30)


### Features

* **java-dsl:** Allow overriding the crash advice with the `adviceOverride` `"CASE_CRASH_ADVICE"` ([60aceb3](https://github.com/case-contract-testing/contract-case/commit/60aceb36e7c7310c44eaa20e46c00d6bfb4f22d8))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.26.1 to 0.27.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.26.1 to 0.27.0
    * @contract-case/case-entities-internal bumped from 0.26.1 to 0.27.0
    * @contract-case/case-plugin-dsl-types bumped from 0.26.1 to 0.27.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.26.1 to 0.27.0
    * @contract-case/case-maintainer-config bumped from 0.26.1 to 0.27.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.26.1 to 0.27.0

## [0.26.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.26.0...@contract-case/case-definition-dsl-v0.26.1) (2025-07-13)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.26.0 to 0.26.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.26.0 to 0.26.1
    * @contract-case/case-entities-internal bumped from 0.26.0 to 0.26.1
    * @contract-case/case-plugin-dsl-types bumped from 0.26.0 to 0.26.1
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.26.0 to 0.26.1
    * @contract-case/case-maintainer-config bumped from 0.26.0 to 0.26.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.26.0 to 0.26.1

## [0.26.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.25.2...@contract-case/case-definition-dsl-v0.26.0) (2025-07-11)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.25.2 to 0.26.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.25.2 to 0.26.0
    * @contract-case/case-entities-internal bumped from 0.25.2 to 0.26.0
    * @contract-case/case-plugin-dsl-types bumped from 0.25.2 to 0.26.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.25.2 to 0.26.0
    * @contract-case/case-maintainer-config bumped from 0.25.2 to 0.26.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.25.2 to 0.26.0

## [0.25.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.25.1...@contract-case/case-definition-dsl-v0.25.2) (2025-06-22)


### Features

* **DSL:** Add WillReceiveFunctionCallAndThrow, for defining contracts of throwing functions at the implementer side of the contract ([4f01609](https://github.com/case-contract-testing/contract-case/commit/4f01609c5b4544cc50ef0312ed7e1fc657a74e40))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.25.1 to 0.25.2
    * @contract-case/case-core-plugin-http-dsl bumped from 0.25.1 to 0.25.2
    * @contract-case/case-entities-internal bumped from 0.25.1 to 0.25.2
    * @contract-case/case-plugin-dsl-types bumped from 0.25.1 to 0.25.2
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.25.1 to 0.25.2
    * @contract-case/case-maintainer-config bumped from 0.25.1 to 0.25.2
    * @contract-case/eslint-config-case-maintainer bumped from 0.25.1 to 0.25.2

## [0.25.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.25.0...@contract-case/case-definition-dsl-v0.25.1) (2025-06-18)


### Features

* **core:** Add ability to match throwing functions ([88f8978](https://github.com/case-contract-testing/contract-case/commit/88f8978e653a5a725cc58732d27348f2880fd484))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.25.0 to 0.25.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.25.0 to 0.25.1
    * @contract-case/case-entities-internal bumped from 0.25.0 to 0.25.1
    * @contract-case/case-plugin-dsl-types bumped from 0.25.0 to 0.25.1
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.25.0 to 0.25.1
    * @contract-case/case-maintainer-config bumped from 0.25.0 to 0.25.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.25.0 to 0.25.1

## [0.25.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.24.2...@contract-case/case-definition-dsl-v0.25.0) (2025-06-18)


### ⚠ BREAKING CHANGES

* **function-plugin:** Fix an issue where serialisation in the function plugin would fail in some circumstances. This is a breaking change for users of function plugins - the contracts will need to be rewritten.

### Bug Fixes

* **function-plugin:** Fix an issue where serialisation in the function plugin would fail in some circumstances. This is a breaking change for users of function plugins - the contracts will need to be rewritten. ([6fd0ce2](https://github.com/case-contract-testing/contract-case/commit/6fd0ce2543fa682b870a00e812ccbb70bb3b5d2f))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.24.2 to 0.25.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.24.2 to 0.25.0
    * @contract-case/case-entities-internal bumped from 0.24.2 to 0.25.0
    * @contract-case/case-plugin-dsl-types bumped from 0.24.2 to 0.25.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.24.2 to 0.25.0
    * @contract-case/case-maintainer-config bumped from 0.24.2 to 0.25.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.24.2 to 0.25.0

## [0.24.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.24.1...@contract-case/case-definition-dsl-v0.24.2) (2025-06-11)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.24.1 to 0.24.2
    * @contract-case/case-core-plugin-http-dsl bumped from 0.24.1 to 0.24.2
    * @contract-case/case-entities-internal bumped from 0.24.1 to 0.24.2
    * @contract-case/case-plugin-dsl-types bumped from 0.24.1 to 0.24.2
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.24.1 to 0.24.2
    * @contract-case/case-maintainer-config bumped from 0.24.1 to 0.24.2
    * @contract-case/eslint-config-case-maintainer bumped from 0.24.1 to 0.24.2

## [0.24.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.24.0...@contract-case/case-definition-dsl-v0.24.1) (2025-06-09)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.24.0 to 0.24.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.24.0 to 0.24.1
    * @contract-case/case-entities-internal bumped from 0.24.0 to 0.24.1
    * @contract-case/case-plugin-dsl-types bumped from 0.24.0 to 0.24.1
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.24.0 to 0.24.1
    * @contract-case/case-maintainer-config bumped from 0.24.0 to 0.24.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.24.0 to 0.24.1

## [0.24.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.23.1...@contract-case/case-definition-dsl-v0.24.0) (2025-05-26)


### Bug Fixes

* **java-dsl:** Bump jsii version to get fix for aws/jsii[#4801](https://github.com/case-contract-testing/contract-case/issues/4801) - casuing console errors that weren't really errors ([a3924e7](https://github.com/case-contract-testing/contract-case/commit/a3924e7d6e426dc575e55f55c14626322a17ccd8))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.23.1 to 0.24.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.23.1 to 0.24.0
    * @contract-case/case-entities-internal bumped from 0.23.1 to 0.24.0
    * @contract-case/case-plugin-dsl-types bumped from 0.23.1 to 0.24.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.23.1 to 0.24.0
    * @contract-case/case-maintainer-config bumped from 0.23.1 to 0.24.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.23.1 to 0.24.0

## [0.23.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.23.0...@contract-case/case-definition-dsl-v0.23.1) (2025-05-04)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.23.0 to 0.23.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.23.0 to 0.23.1
    * @contract-case/case-entities-internal bumped from 0.23.0 to 0.23.1
    * @contract-case/case-plugin-dsl-types bumped from 0.23.0 to 0.23.1
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.23.0 to 0.23.1
    * @contract-case/case-maintainer-config bumped from 0.23.0 to 0.23.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.23.0 to 0.23.1

## [0.23.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.22.0...@contract-case/case-definition-dsl-v0.23.0) (2025-04-28)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.22.0 to 0.23.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.22.0 to 0.23.0
    * @contract-case/case-entities-internal bumped from 0.22.0 to 0.23.0
    * @contract-case/case-plugin-dsl-types bumped from 0.22.0 to 0.23.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.22.0 to 0.23.0
    * @contract-case/case-maintainer-config bumped from 0.22.0 to 0.23.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.22.0 to 0.23.0

## [0.22.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.21.0...@contract-case/case-definition-dsl-v0.22.0) (2025-04-14)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-core-plugin-function-dsl bumped from 0.21.0 to 0.22.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.21.0 to 0.22.0
    * @contract-case/case-entities-internal bumped from 0.21.0 to 0.22.0
    * @contract-case/case-plugin-dsl-types bumped from 0.21.0 to 0.22.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.21.0 to 0.22.0
    * @contract-case/case-maintainer-config bumped from 0.21.0 to 0.22.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.21.0 to 0.22.0

## [0.21.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.20.1...@contract-case/case-definition-dsl-v0.21.0) (2025-03-25)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.20.1 to 0.21.0
    * @contract-case/case-plugin-dsl-types bumped from 0.20.1 to 0.21.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.20.1 to 0.21.0
    * @contract-case/case-core-plugin-function-dsl bumped from 0.20.1 to 0.21.0
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.20.1 to 0.21.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.20.1 to 0.21.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.20.1 to 0.21.0

## [0.20.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.20.0...@contract-case/case-definition-dsl-v0.20.1) (2025-03-22)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.20.0 to 0.20.1
    * @contract-case/case-plugin-dsl-types bumped from 0.20.0 to 0.20.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.20.0 to 0.20.1
    * @contract-case/case-core-plugin-function-dsl bumped from 0.20.0 to 0.20.1
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.20.0 to 0.20.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.20.0 to 0.20.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.20.0 to 0.20.1

## [0.20.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.19.2...@contract-case/case-definition-dsl-v0.20.0) (2025-03-20)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.19.2 to 0.20.0
    * @contract-case/case-plugin-dsl-types bumped from 0.19.2 to 0.20.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.19.2 to 0.20.0
    * @contract-case/case-core-plugin-function-dsl bumped from 0.19.2 to 0.20.0
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.19.2 to 0.20.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.19.2 to 0.20.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.19.2 to 0.20.0

## [0.19.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.19.1...@contract-case/case-definition-dsl-v0.19.2) (2025-03-19)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.19.1 to 0.19.2
    * @contract-case/case-plugin-dsl-types bumped from 0.19.1 to 0.19.2
    * @contract-case/case-core-plugin-http-dsl bumped from 0.19.1 to 0.19.2
    * @contract-case/case-core-plugin-function-dsl bumped from 0.19.1 to 0.19.2
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.19.1 to 0.19.2
    * @contract-case/eslint-config-case-maintainer bumped from 0.19.1 to 0.19.2
    * @contract-case/case-core-plugin-http-dsl bumped from 0.19.1 to 0.19.2

## [0.19.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.19.0...@contract-case/case-definition-dsl-v0.19.1) (2025-03-18)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.19.0 to 0.19.1
    * @contract-case/case-plugin-dsl-types bumped from 0.19.0 to 0.19.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.19.0 to 0.19.1
    * @contract-case/case-core-plugin-function-dsl bumped from 0.19.0 to 0.19.1
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.19.0 to 0.19.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.19.0 to 0.19.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.19.0 to 0.19.1

## [0.19.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.18.0...@contract-case/case-definition-dsl-v0.19.0) (2025-03-15)


### ⚠ BREAKING CHANGES

* The `mocks` module has been renamed `interactions`; and `AnyMockDescriptor` has been renamed `AnyInteractionDescriptor`. You may need to update your imports
* Move the matchers to packages grouped around related functionality - please update your imports following the matcher documentation

### Features

* Expose docs-json for auto-documentation purposes ([2ff4e97](https://github.com/case-contract-testing/contract-case/commit/2ff4e97501bc29af4af085d7a751b752bad8e82c))


### Code Refactoring

* Move the matchers to packages grouped around related functionality - please update your imports following the matcher documentation ([1edbda0](https://github.com/case-contract-testing/contract-case/commit/1edbda04c1fc6bcee19bfb13beb30980714bbfb6))
* The `mocks` module has been renamed `interactions`; and `AnyMockDescriptor` has been renamed `AnyInteractionDescriptor`. You may need to update your imports ([f3f4b0d](https://github.com/case-contract-testing/contract-case/commit/f3f4b0dafb6f9be2a5055fe198dda03025b5682b))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.18.0 to 0.19.0
    * @contract-case/case-plugin-dsl-types bumped from 0.18.0 to 0.19.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.18.0 to 0.19.0
    * @contract-case/case-core-plugin-function-dsl bumped from 0.18.0 to 0.19.0
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.1.0 to 0.19.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.1.1 to 0.19.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.18.0 to 0.19.0

## [0.18.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.17.1...@contract-case/case-definition-dsl-v0.18.0) (2024-10-17)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.17.1 to 0.18.0
    * @contract-case/case-plugin-dsl-types bumped from 0.17.1 to 0.18.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.17.1 to 0.18.0
    * @contract-case/case-core-plugin-function-dsl bumped from 0.17.1 to 0.18.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.17.1 to 0.18.0

## [0.17.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.17.0...@contract-case/case-definition-dsl-v0.17.1) (2024-10-08)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.17.0 to 0.17.1
    * @contract-case/case-plugin-dsl-types bumped from 0.17.0 to 0.17.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.17.0 to 0.17.1
    * @contract-case/case-core-plugin-function-dsl bumped from 0.17.0 to 0.17.1
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.17.0 to 0.17.1

## [0.17.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.16.3...@contract-case/case-definition-dsl-v0.17.0) (2024-10-02)


### Miscellaneous Chores

* **@contract-case/case-definition-dsl:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.16.3 to 0.17.0
    * @contract-case/case-plugin-dsl-types bumped from 0.16.3 to 0.17.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.16.3 to 0.17.0
    * @contract-case/case-core-plugin-function-dsl bumped from 0.16.3 to 0.17.0
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.16.3 to 0.17.0

## [0.16.3](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.16.2...@contract-case/case-definition-dsl-v0.16.3) (2024-10-02)


### Bug Fixes

* Correct included jsii dependencies ([352f4b3](https://github.com/case-contract-testing/contract-case/commit/352f4b3753c16b83088fb6391aadddd4ef0628d3))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.16.2 to 0.16.3
    * @contract-case/case-plugin-base bumped from 0.16.2 to 0.16.3
    * @contract-case/case-core-plugin-http-dsl bumped from 0.16.2 to 0.16.3
    * @contract-case/case-core-plugin-function-dsl bumped from 0.16.2 to 0.16.3
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.16.2 to 0.16.3

## [0.16.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.16.1...@contract-case/case-definition-dsl-v0.16.2) (2024-10-02)


### Bug Fixes

* Include pretty-format in package too ([c17b646](https://github.com/case-contract-testing/contract-case/commit/c17b646d0f52c24032df283c34cc517ff3cb6724))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.16.1 to 0.16.2
    * @contract-case/case-plugin-base bumped from 0.16.1 to 0.16.2
    * @contract-case/case-core-plugin-http-dsl bumped from 0.16.1 to 0.16.2
    * @contract-case/case-core-plugin-function-dsl bumped from 0.16.1 to 0.16.2
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.16.1 to 0.16.2

## [0.16.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.16.0...@contract-case/case-definition-dsl-v0.16.1) (2024-10-01)


### Bug Fixes

* Correct broken JS includes ([a439292](https://github.com/case-contract-testing/contract-case/commit/a43929236dcf4130c4ec145bcacc95effacc6f15))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.16.0 to 0.16.1
    * @contract-case/case-plugin-base bumped from 0.16.0 to 0.16.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.16.0 to 0.16.1
    * @contract-case/case-core-plugin-function-dsl bumped from 0.16.0 to 0.16.1
  * devDependencies
    * @contract-case/case-core-plugin-http-dsl bumped from 0.16.0 to 0.16.1

## [0.16.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-dsl-v0.15.7...@contract-case/case-definition-dsl-v0.16.0) (2024-10-01)


### ⚠ BREAKING CHANGES

* Replace test-equivalence-matchers and case-example-mock-types with one package named "case-definition-dsl"

### Features

* Add function caller mocks ([e05b370](https://github.com/case-contract-testing/contract-case/commit/e05b370380d67f1b0774631bbd83d5e0c83d6a59))
* Add MockFunctionCall to the definition dsl ([172fbe2](https://github.com/case-contract-testing/contract-case/commit/172fbe2b2c9a60942042e797e9ccf4e97bd39650))


### Bug Fixes

* Correct documentation for And matcher ([70ed28d](https://github.com/case-contract-testing/contract-case/commit/70ed28d08ded1897acbf666dff863c42d3f89994))


### Code Refactoring

* Replace test-equivalence-matchers and case-example-mock-types with one package named "case-definition-dsl" ([031ce1e](https://github.com/case-contract-testing/contract-case/commit/031ce1e1eef309f37b17dfff6dc90a2317cac122))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.15.7 to 0.16.0
    * @contract-case/case-plugin-base bumped from 0.15.7 to 0.16.0
    * @contract-case/case-core-plugin-http-dsl bumped from 0.15.7 to 0.16.0
    * @contract-case/case-core-plugin-function-dsl bumped from 0.15.7 to 0.16.0
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.0.4 to 0.1.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.1.0 to 0.1.1
    * @contract-case/case-core-plugin-http-dsl bumped from 0.15.7 to 0.16.0

## [0.15.7](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.15.6...@contract-case/case-example-mock-types-v0.15.7) (2024-05-16)


### Miscellaneous Chores

* **@contract-case/case-example-mock-types:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.15.6 to 0.15.7
  * devDependencies
    * @contract-case/eslint-config-case-maintainer bumped from 0.0.3 to 0.1.0
    * @contract-case/test-equivalence-matchers bumped from 0.15.6 to 0.15.7
  * peerDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.6 to 0.15.7

## [0.15.6](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.15.5...@contract-case/case-example-mock-types-v0.15.6) (2024-02-11)


### Miscellaneous Chores

* **@contract-case/case-example-mock-types:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.15.5 to 0.15.6
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.5 to 0.15.6
  * peerDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.5 to 0.15.6

## [0.15.5](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.15.4...@contract-case/case-example-mock-types-v0.15.5) (2024-01-30)


### Features

* Add a new AnyState supertype for the state variables ([854c312](https://github.com/case-contract-testing/contract-case/commit/854c312f1eac72e35c79d463936c089240c91fa6))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.15.4 to 0.15.5
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.4 to 0.15.5
  * peerDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.4 to 0.15.5

## [0.15.4](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.15.3...@contract-case/case-example-mock-types-v0.15.4) (2024-01-23)


### Features

* Add InState and InStateWithVariables for describing states during example runs ([cb2d437](https://github.com/case-contract-testing/contract-case/commit/cb2d4372d405d7b25d2e27e67a0b9199366f8745))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.15.3 to 0.15.4
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.0.3 to 0.0.4
    * @contract-case/test-equivalence-matchers bumped from 0.15.3 to 0.15.4
  * peerDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.3 to 0.15.4

## [0.15.3](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.15.2...@contract-case/case-example-mock-types-v0.15.3) (2024-01-18)


### Miscellaneous Chores

* **@contract-case/case-example-mock-types:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.15.2 to 0.15.3
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.2 to 0.15.3
  * peerDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.2 to 0.15.3

## [0.15.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.15.1...@contract-case/case-example-mock-types-v0.15.2) (2024-01-06)


### Bug Fixes

* Correctly expose java types from jsii modules ([f40fc13](https://github.com/case-contract-testing/contract-case/commit/f40fc1371a3bc2565692e491125762b82b5e068b))
* Improve AnyMock documentation ([b518a6d](https://github.com/case-contract-testing/contract-case/commit/b518a6d4ef410506da4e1f3d5e9035878f596bc9))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.15.1 to 0.15.2
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.1 to 0.15.2
  * peerDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.1 to 0.15.2

## [0.15.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.15.0...@contract-case/case-example-mock-types-v0.15.1) (2024-01-06)


### Features

* Add a stringified convenience method to the mock descriptors ([a6fa77e](https://github.com/case-contract-testing/contract-case/commit/a6fa77e2c79073f183c603336f43503194f6d3b2))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.15.0 to 0.15.1
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.0 to 0.15.1
  * peerDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.15.0 to 0.15.1

## [0.15.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.14.0...@contract-case/case-example-mock-types-v0.15.0) (2023-12-25)


### Miscellaneous Chores

* **@contract-case/case-example-mock-types:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.14.0 to 0.15.0
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.14.0 to 0.15.0
  * peerDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.14.0 to 0.15.0

## [0.14.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.13.1...@contract-case/case-example-mock-types-v0.14.0) (2023-10-11)


### ⚠ BREAKING CHANGES

* Only expose types in modules. Root imports will need to be updated to include the module name

### Features

* Add developer documentation ([8524363](https://github.com/case-contract-testing/contract-case/commit/85243632ef5f93c0d0fe639256ffdb5edbfb612c))


### Bug Fixes

* Correct issue where core code wasn't included in package ([7f70b3c](https://github.com/case-contract-testing/contract-case/commit/7f70b3c41cfab833dbeca56567bfda075275ac79))
* No longer include coverage directories in package ([b5f42a0](https://github.com/case-contract-testing/contract-case/commit/b5f42a039b966c0fe908231adcc0154a1403846c))


### Code Refactoring

* Only expose types in modules. Root imports will need to be updated to include the module name ([015dc7a](https://github.com/case-contract-testing/contract-case/commit/015dc7a449805920a5c08cc54ca486ec8bcbc888))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.13.1 to 0.14.0
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.0.2 to 0.0.3
    * @contract-case/eslint-config-case-maintainer bumped from 0.0.2 to 0.0.3
    * @contract-case/test-equivalence-matchers bumped from 0.13.1 to 0.14.0

## [0.13.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.13.0...@contract-case/case-example-mock-types-v0.13.1) (2023-10-11)


### Features

* Add developer documentation ([8524363](https://github.com/case-contract-testing/contract-case/commit/85243632ef5f93c0d0fe639256ffdb5edbfb612c))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.13.0 to 0.13.1
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.0.1 to 0.0.2
    * @contract-case/eslint-config-case-maintainer bumped from 0.0.1 to 0.0.2
    * @contract-case/test-equivalence-matchers bumped from 0.13.0 to 0.13.1

## [0.13.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.12.2...@contract-case/case-example-mock-types-v0.13.0) (2023-06-09)


### ⚠ BREAKING CHANGES

* Only expose types in modules. Root imports will need to be updated to include the module name

### Bug Fixes

* Correct issue where core code wasn't included in package ([7f70b3c](https://github.com/case-contract-testing/contract-case/commit/7f70b3c41cfab833dbeca56567bfda075275ac79))
* No longer include coverage directories in package ([b5f42a0](https://github.com/case-contract-testing/contract-case/commit/b5f42a039b966c0fe908231adcc0154a1403846c))


### Code Refactoring

* Only expose types in modules. Root imports will need to be updated to include the module name ([015dc7a](https://github.com/case-contract-testing/contract-case/commit/015dc7a449805920a5c08cc54ca486ec8bcbc888))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.12.2 to 0.13.0
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.12.2 to 0.13.0

## [0.12.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.12.1...@contract-case/case-example-mock-types-v0.12.2) (2023-06-01)


### Miscellaneous Chores

* **@contract-case/case-example-mock-types:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.12.1 to 0.12.2
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.12.1 to 0.12.2

## [0.12.1](https://github.com/TimothyJones/ContractCaseTest/compare/@contract-case/case-example-mock-types-v0.12.0...@contract-case/case-example-mock-types-v0.12.1) (2023-05-19)


### Miscellaneous Chores

* **@contract-case/case-example-mock-types:** Synchronize ContractCase Core versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.12.0 to 0.12.1
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.12.0 to 0.12.1

## [0.12.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.11.0...@contract-case/case-example-mock-types-v0.12.0) (2023-05-17)


### Miscellaneous Chores

* **@contract-case/case-example-mock-types:** Synchronize ContractCase Core versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.11.0 to 0.12.0
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.11.0 to 0.12.0

## [0.11.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-example-mock-types-v0.11.0...@contract-case/case-example-mock-types-v0.11.0) (2023-05-09)


### Miscellaneous Chores

* **@contract-case/case-example-mock-types:** Synchronize ContractCase Core versions

## [0.11.0](https://github.com/case-contract-testing/case/compare/@contract-case/case-example-mock-types-v0.10.0...@contract-case/case-example-mock-types-v0.11.0) (2023-05-08)


### Miscellaneous Chores

* **@contract-case/case-example-mock-types:** Synchronize ContractCase Core versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.10.0 to 0.11.0
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.10.0 to 0.11.0

## [0.10.0](https://github.com/case-contract-testing/case/compare/@contract-case/case-example-mock-types-v0.9.1...@contract-case/case-example-mock-types-v0.10.0) (2023-05-06)


### Features

* Add Case Example Mock Types package ([7f79879](https://github.com/case-contract-testing/case/commit/7f7987951174de9d57f68106e29c7104745a6296))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.9.1 to 0.10.0
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.9.1 to 0.10.0

## [0.9.1](https://github.com/case-contract-testing/case/compare/@contract-case/case-example-mock-types-v0.9.0...@contract-case/case-example-mock-types-v0.9.1) (2023-05-03)


### Miscellaneous Chores

* **@contract-case/case-example-mock-types:** Synchronize ContractCase Core versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.9.0 to 0.9.1
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.9.0 to 0.9.1

## [0.9.0](https://github.com/case-contract-testing/case/compare/@contract-case/case-example-mock-types-v0.0.4...@contract-case/case-example-mock-types-v0.9.0) (2023-04-26)


### Features

* Add Case Example Mock Types package ([7f79879](https://github.com/case-contract-testing/case/commit/7f7987951174de9d57f68106e29c7104745a6296))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.8.0 to 0.9.0
  * devDependencies
    * @contract-case/test-equivalence-matchers bumped from 0.0.4 to 0.9.0
