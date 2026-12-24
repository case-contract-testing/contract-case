# Changelog

## [0.32.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.31.4...@contract-case/case-definition-generator-v0.32.0) (2026-12-24)


### ⚠ BREAKING CHANGES

* There were some rare cases where it was possible for state variables to incorrectly be matched exactly. Now, all state variables are matched by an implied `shapedLike`, as intended. This isn't strictly a breaking change, but may result in some contracts needing to be rewritten. If you run into `OVERWRITE_CONTRACTS_NEEDED` after updating, regenerate with `changedContracts` set to overwrite.
* **java:** A trigger with no test response now throws the error code `MISSING_TEST_FUNCTION` instead of `INVALID_CONFIG`. This is marked as a breaking change, as some users may be relying on the error codes in their own wrappers.

### Features

* **java:** `availableContractDescriptions()` is now implemented ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))
* **java:** Functions that return `null` are now supported. We still recommend you don't have contracts where returning `null` has meaning other than "no object". As a side effect of this, some matcher fields previously marked as `@NotNull` are now `@Nullable` ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))
* **java:** Now matchers generate multiple constructors where some parameters are optional. ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))


### Bug Fixes

* **java:** A trigger with no test response now throws the error code `MISSING_TEST_FUNCTION` instead of `INVALID_CONFIG`. This is marked as a breaking change, as some users may be relying on the error codes in their own wrappers. ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))
* **java:** The StringifiedJson matcher now works ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))
* There were some rare cases where it was possible for state variables to incorrectly be matched exactly. Now, all state variables are matched by an implied `shapedLike`, as intended. This isn't strictly a breaking change, but may result in some contracts needing to be rewritten. If you run into `OVERWRITE_CONTRACTS_NEEDED` after updating, regenerate with `changedContracts` set to overwrite. ([052c236](https://github.com/case-contract-testing/contract-case/commit/052c23684266b571469ef118e05f8895dc1ee402))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.31.4 to 0.32.0
    * @contract-case/case-plugin-base bumped from 0.31.4 to 0.32.0
    * @contract-case/case-core-plugin-http bumped from 0.31.4 to 0.32.0
    * @contract-case/case-core-plugin-function bumped from 0.31.4 to 0.32.0
    * @contract-case/case-plugin-dsl-types bumped from 0.31.4 to 0.32.0
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.31.4 to 0.32.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.4 to 0.32.0

## [0.31.4](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.31.3...@contract-case/case-definition-generator-v0.31.4) (2026-10-08)


### Miscellaneous Chores

* **@contract-case/case-definition-generator:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.31.3 to 0.31.4
    * @contract-case/case-plugin-base bumped from 0.31.3 to 0.31.4
    * @contract-case/case-core-plugin-http bumped from 0.31.3 to 0.31.4
    * @contract-case/case-core-plugin-function bumped from 0.31.3 to 0.31.4
    * @contract-case/case-plugin-dsl-types bumped from 0.31.3 to 0.31.4
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.31.3 to 0.31.4
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.3 to 0.31.4

## [0.31.3](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.31.2...@contract-case/case-definition-generator-v0.31.3) (2026-10-02)


### Miscellaneous Chores

* **@contract-case/case-definition-generator:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.31.2 to 0.31.3
    * @contract-case/case-plugin-base bumped from 0.31.2 to 0.31.3
    * @contract-case/case-core-plugin-http bumped from 0.31.2 to 0.31.3
    * @contract-case/case-core-plugin-function bumped from 0.31.2 to 0.31.3
    * @contract-case/case-plugin-dsl-types bumped from 0.31.2 to 0.31.3
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.31.2 to 0.31.3
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.2 to 0.31.3

## [0.31.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.31.1...@contract-case/case-definition-generator-v0.31.2) (2026-08-31)


### Miscellaneous Chores

* **@contract-case/case-definition-generator:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.31.1 to 0.31.2
    * @contract-case/case-plugin-base bumped from 0.31.1 to 0.31.2
    * @contract-case/case-core-plugin-http bumped from 0.31.1 to 0.31.2
    * @contract-case/case-core-plugin-function bumped from 0.31.1 to 0.31.2
    * @contract-case/case-plugin-dsl-types bumped from 0.31.1 to 0.31.2
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.31.1 to 0.31.2
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.1 to 0.31.2

## [0.31.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.31.0...@contract-case/case-definition-generator-v0.31.1) (2026-08-31)


### Miscellaneous Chores

* **@contract-case/case-definition-generator:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.31.0 to 0.31.1
    * @contract-case/case-plugin-base bumped from 0.31.0 to 0.31.1
    * @contract-case/case-core-plugin-http bumped from 0.31.0 to 0.31.1
    * @contract-case/case-core-plugin-function bumped from 0.31.0 to 0.31.1
    * @contract-case/case-plugin-dsl-types bumped from 0.31.0 to 0.31.1
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.31.0 to 0.31.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.31.0 to 0.31.1

## [0.31.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.30.1...@contract-case/case-definition-generator-v0.31.0) (2026-08-28)


### Features

* Make the DSL generator runnable by plugin authors ([#1387](https://github.com/case-contract-testing/contract-case/issues/1387)) ([7576a42](https://github.com/case-contract-testing/contract-case/commit/7576a4207b3c1fa4d8b58d6db233634f9e791c4c))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-entities-internal bumped from 0.30.1 to 0.31.0
    * @contract-case/case-plugin-base bumped from 0.30.1 to 0.31.0
    * @contract-case/case-core-plugin-http bumped from 0.30.1 to 0.31.0
    * @contract-case/case-core-plugin-function bumped from 0.30.1 to 0.31.0
    * @contract-case/case-plugin-dsl-types bumped from 0.30.1 to 0.31.0
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.30.1 to 0.31.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.30.1 to 0.31.0

## [0.30.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.30.0...@contract-case/case-definition-generator-v0.30.1) (2026-07-18)


### Miscellaneous Chores

* **@contract-case/case-definition-generator:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-plugin-base bumped from 0.30.0 to 0.30.1
    * @contract-case/case-core-plugin-http bumped from 0.30.0 to 0.30.1
    * @contract-case/case-core-plugin-function bumped from 0.30.0 to 0.30.1
    * @contract-case/case-plugin-dsl-types bumped from 0.30.0 to 0.30.1
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.30.0 to 0.30.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.30.0 to 0.30.1

## [0.30.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.29.1...@contract-case/case-definition-generator-v0.30.0) (2026-07-05)


### Miscellaneous Chores

* **@contract-case/case-definition-generator:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-plugin-base bumped from 0.29.1 to 0.30.0
    * @contract-case/case-core-plugin-http bumped from 0.29.1 to 0.30.0
    * @contract-case/case-core-plugin-function bumped from 0.29.1 to 0.30.0
    * @contract-case/case-plugin-dsl-types bumped from 0.29.1 to 0.30.0
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.29.1 to 0.30.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.29.1 to 0.30.0

## [0.29.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.29.0...@contract-case/case-definition-generator-v0.29.1) (2026-06-04)


### Miscellaneous Chores

* **@contract-case/case-definition-generator:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-plugin-base bumped from 0.29.0 to 0.29.1
    * @contract-case/case-core-plugin-http bumped from 0.29.0 to 0.29.1
    * @contract-case/case-core-plugin-function bumped from 0.29.0 to 0.29.1
    * @contract-case/case-plugin-dsl-types bumped from 0.29.0 to 0.29.1
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.29.0 to 0.29.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.29.0 to 0.29.1

## [0.29.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.28.2...@contract-case/case-definition-generator-v0.29.0) (2026-05-31)


### Miscellaneous Chores

* **@contract-case/case-definition-generator:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-plugin-base bumped from 0.28.2 to 0.29.0
    * @contract-case/case-core-plugin-http bumped from 0.28.2 to 0.29.0
    * @contract-case/case-core-plugin-function bumped from 0.28.2 to 0.29.0
    * @contract-case/case-plugin-dsl-types bumped from 0.28.2 to 0.29.0
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.28.2 to 0.29.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.28.2 to 0.29.0

## [0.28.2](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.28.1...@contract-case/case-definition-generator-v0.28.2) (2026-02-12)


### Miscellaneous Chores

* **@contract-case/case-definition-generator:** Synchronize ContractCase versions


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-plugin-base bumped from 0.28.1 to 0.28.2
    * @contract-case/case-core-plugin-http bumped from 0.28.1 to 0.28.2
    * @contract-case/case-core-plugin-function bumped from 0.28.1 to 0.28.2
    * @contract-case/case-plugin-dsl-types bumped from 0.28.1 to 0.28.2
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.28.1 to 0.28.2
    * @contract-case/eslint-config-case-maintainer bumped from 0.28.1 to 0.28.2

## [0.28.1](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.28.0...@contract-case/case-definition-generator-v0.28.1) (2026-01-19)


### Features

* **plugin-base:** Plugins now can expose DSL definitions that can be built by the DSL generator ([e665a55](https://github.com/case-contract-testing/contract-case/commit/e665a556054ccd4bef20c469de5885d6425f8268))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-plugin-base bumped from 0.28.0 to 0.28.1
    * @contract-case/case-core-plugin-http bumped from 0.28.0 to 0.28.1
    * @contract-case/case-core-plugin-function bumped from 0.28.0 to 0.28.1
    * @contract-case/case-plugin-dsl-types bumped from 0.28.0 to 0.28.1
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.28.0 to 0.28.1
    * @contract-case/eslint-config-case-maintainer bumped from 0.28.0 to 0.28.1

## [0.28.0](https://github.com/case-contract-testing/contract-case/compare/@contract-case/case-definition-generator-v0.27.3...@contract-case/case-definition-generator-v0.28.0) (2025-12-14)


### ⚠ BREAKING CHANGES

* **java-dsl:** Remove JSii. This is a substantial ergonomic improvement, but it also means that the previous DSL classes in \`io.contract_testing.contractcase.definitions\` need to be replaced with the classes in \`io.contract_testing.contractcase.dsl\`. The functionality has been preserved, but there are minor differences in the way the DSL is expressed. Please see the documentation or official test code for examples of usage.

### Features

* **java:** Generated DSL classes now all have the ContractCaseDsl annotation on the class, to assist with custom serialisation ([77f3fca](https://github.com/case-contract-testing/contract-case/commit/77f3fcaa550c90b12fe43d240e60afc39dd80a9b))


### Code Refactoring

* **java-dsl:** Remove JSii. This is a substantial ergonomic improvement, but it also means that the previous DSL classes in \`io.contract_testing.contractcase.definitions\` need to be replaced with the classes in \`io.contract_testing.contractcase.dsl\`. The functionality has been preserved, but there are minor differences in the way the DSL is expressed. Please see the documentation or official test code for examples of usage. ([6fa0d75](https://github.com/case-contract-testing/contract-case/commit/6fa0d75157de65a52cc41e297fd4fe0103de5cfc))


### Dependencies

* The following workspace dependencies were updated
  * dependencies
    * @contract-case/case-plugin-base bumped from 0.27.3 to 0.28.0
    * @contract-case/case-plugin-dsl-types bumped from 0.27.3 to 0.28.0
  * devDependencies
    * @contract-case/case-maintainer-config bumped from 0.27.3 to 0.28.0
    * @contract-case/eslint-config-case-maintainer bumped from 0.27.3 to 0.28.0
