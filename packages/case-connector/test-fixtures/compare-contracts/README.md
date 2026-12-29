# Contract comparison

Every wrapper must write the same contracts (see
[the test spec](../../../../docs/maintainers/DslTestSpec.md#the-same-contracts-in-every-language)).
This script compares a wrapper's committed contracts with the reference
contracts, which are Jest's. It takes the directory of each wrapper's package,
and compares:

- the contracts in `case-contracts/`
- the [fixture contracts](../../../../docs/maintainers/DslTestSpec.md#verifier-fixture-contracts)
  in `verifier-fixture-contracts/` and `single-case-contracts/`
- the [contract with the broker](../../../../docs/maintainers/DslTestSpec.md#the-outer-contract)
  in `broker-contracts/pact-broker/`

```sh
node compare-contracts.mjs <reference package dir> <actual package dir> [--allow=<gap>]...
```

It exits with 1 and lists the problems if any contract is different or missing,
or if there's more than one contract with the broker. That one is found by its
directory, because its file name includes the name of the wrapper.

It ignores:

- the contract's hash, which depends on the order of the JSON keys
- the names of the spec's error classes, which are idiom in each language
- the consumer name in the contract with the broker, which is the name of the
  wrapper. Consumer names are still compared in every other contract

`--allow` names a known gap from the
[checklist](../../../../docs/maintainers/DslTestChecklist.md#parity-gaps-in-the-wrappers).
Don't add one to make a failure go away: fix the wrapper. The script fails if
an allowance isn't needed, so that it's removed along with the gap.

The wrappers' own tests run this (vitest: `index.same.contracts.spec.ts`, Java:
`SameContractsTest`). Definition tests fail if they'd change a committed
contract, so comparing the committed files is enough.
