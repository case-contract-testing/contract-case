import { spawn } from 'node:child_process';
import * as path from 'node:path';
import * as readline from 'node:readline';

// Resolved when this file loads, because the broker tests change directory
const FAKE_BROKER_SCRIPT = path.resolve(
  '../case-connector/test-fixtures/fake-broker/fake-broker.mjs',
);

const PORT_PREFIX = 'FAKE_BROKER_PORT=';

export type RecordedRequest = {
  method: string;
  path: string;
  /** The header names are always lowercase */
  headers: Record<string, string>;
  body: unknown;
};

export type FakeBroker = {
  url: string;
  /** Everything that the broker has received, in the order it arrived */
  requests: () => Promise<RecordedRequest[]>;
  stop: () => Promise<void>;
};

/**
 * Starts the fake broker that is shared by the tests of every language wrapper.
 *
 * @param contractFiles - paths to the contracts that the broker should serve
 */
export const startFakeBroker = async (
  ...contractFiles: string[]
): Promise<FakeBroker> => {
  // The broker exits when its stdin closes, so it can't outlive this process
  const broker = spawn(
    process.execPath,
    [FAKE_BROKER_SCRIPT, ...contractFiles],
    { stdio: ['pipe', 'pipe', 'inherit'] },
  );
  const exited = new Promise<void>((resolve) => {
    broker.on('exit', () => resolve());
  });

  const port = await new Promise<string>((resolve, reject) => {
    broker.on('error', reject);
    broker.on('exit', (code) =>
      reject(new Error(`The fake broker exited early, with code ${code}`)),
    );
    readline.createInterface(broker.stdout).on('line', (line) => {
      if (line.startsWith(PORT_PREFIX)) {
        resolve(line.slice(PORT_PREFIX.length));
      }
    });
  });

  const url = `http://127.0.0.1:${port}`;
  return {
    url,
    requests: async () => {
      const response = await fetch(`${url}/__fake-broker__/requests`);
      return (await response.json()) as RecordedRequest[];
    },
    stop: () => {
      broker.stdin.end();
      return exited;
    },
  };
};
