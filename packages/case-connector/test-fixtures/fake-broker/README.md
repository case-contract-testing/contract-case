# Fake broker

A small contract broker for the `BRK` cases in the
[DSL test specification](../../../../docs/maintainers/DslTestSpec.md#brk-broker).
Every language wrapper's tests start the same script. It has no dependencies,
and isn't part of any published package.

It serves the endpoints that ContractCase's broker client uses
(`packages/case-core/src/connectors/broker/broker.ts`), and records every
request, so that a test can assert on what a broker would have received.

## Using it

Start it as a child process, with the paths of any contracts it should serve:

```sh
node fake-broker.mjs [contract.case.json ...]
```

- **Finding it:** it listens on a free port on `127.0.0.1`. The first line it
  prints is `FAKE_BROKER_PORT=<port>`.
- **Reading the requests:** `GET /__fake-broker__/requests` gives a JSON array
  of `{ method, path, headers, body }`, in the order they arrived. Header names
  are lowercase, and a JSON body is already parsed. This request isn't recorded.
- **Stopping it:** close its standard input. That also happens if your test
  process dies, so the broker never outlives it. This means that you must give
  it a piped standard input, and hold it open.

Requests without an `authorization` header get a `401`. The credentials aren't
checked: assert on the recorded header instead.

## Never contact a real broker

CI sets `CASE_BROKER_BASEURL` and `CASE_BROKER_CI_TOKEN` for a real broker.
Always give the fake broker's URL and made-up credentials explicitly, and clear
or replace every `CASE_BROKER_*` and `CASE_broker*` variable. Configuration
takes precedence over the environment, except that a `CASE_BROKER_CI_TOKEN` in
the environment is used in place of a configured `brokerBasicAuth`.
