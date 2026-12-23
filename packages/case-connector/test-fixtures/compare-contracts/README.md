# Contract comparison

Every wrapper must write the same contracts (see
[the test spec](../../../../docs/maintainers/DslTestSpec.md#the-same-contracts-in-every-language)).
This script compares a wrapper's committed contracts with the reference
contracts, which are Jest's:

```sh
node compare-contracts.mjs <reference dir> <actual dir> [--allow=<gap>]...
```

It exits with 1 and lists the differences if there are any. It ignores:

- the contract's hash, which depends on the order of the JSON keys
- the names of the spec's error classes, which are idiom in each language

`--allow` names a known gap from the
[checklist](../../../../docs/maintainers/DslTestChecklist.md#parity-gaps-in-the-wrappers).
Don't add one to make a failure go away: fix the wrapper. The script fails if
an allowance isn't needed, so that it's removed along with the gap.

The wrappers' own tests run this (vitest: `index.same.contracts.spec.ts`, Java:
`SameContractsTest`). Definition tests fail if they'd change a committed
contract, so comparing the committed files is enough.
