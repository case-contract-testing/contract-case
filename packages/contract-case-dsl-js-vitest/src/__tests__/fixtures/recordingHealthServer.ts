import type { AddressInfo } from 'node:net';

import start from '../server/http.js';
import { baseService } from '../server/domain/baseService.js';
import { userRepo } from '../server/domain/users/defaultUserRepository.js';
import type { StateHandlers } from '../../index.js';
import { makeStateRecorder } from './stateRecorder.js';

export type RecordingHealthServer = {
  /** Everything recorded so far, in order */
  calls: string[];
  baseUrl: string;
  stateHandlers: StateHandlers;
  close: () => Promise<void>;
};

const SERVER_IS_UP = 'Server is up';
const ACTIVE_ETAG = 'With an active etag of abc123';

/**
 * Starts the example server with recording state handlers (setup and teardown)
 * for the two states of the "not modified" interaction. The server records
 * `interaction` whenever it gets a request to its health endpoint.
 */
export const startRecordingHealthServer =
  async (): Promise<RecordingHealthServer> => {
    const recorder = makeStateRecorder();
    let healthy = false;
    let etag: string | undefined;

    // Port 0 asks the operating system for any free port
    const server = await start(0, {
      healthService: {
        ready: () => {
          recorder.recordInteraction();
          return healthy;
        },
        etag: () => etag,
      },
      baseService,
      userRepository: userRepo,
    });

    return {
      calls: recorder.calls,
      baseUrl: `http://localhost:${(server.address() as AddressInfo).port}`,
      stateHandlers: {
        ...recorder.setupAndTeardown(SERVER_IS_UP, {
          onSetup: () => {
            healthy = true;
          },
          onTeardown: () => {
            healthy = false;
          },
        }),
        ...recorder.setupAndTeardown(ACTIVE_ETAG, {
          onSetup: () => {
            etag = '"abc123"';
          },
          onTeardown: () => {
            etag = undefined;
          },
        }),
      },
      close: () =>
        new Promise<void>((resolve, reject) => {
          server.close((err?: Error) => {
            if (err) reject(err);
            else resolve();
          });
        }),
    };
  };
