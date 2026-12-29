import express from 'express';
import type * as http from 'http';
import bodyParser from 'body-parser';
import routes from './routes.js';
import { userRepo } from '../../domain/users/defaultUserRepository.js';
import { baseService } from '../../domain/baseService.js';
import { healthService } from '../../domain/healthService.js';
import { Dependencies } from '../../domain/types.js';

const PORT = 8282; // default port to listen

const defaultDependencies: Dependencies = {
  baseService,
  healthService,
  userRepository: userRepo,
};

const start = (
  port = PORT,
  dependencies = defaultDependencies,
): Promise<http.Server> =>
  new Promise((resolve, reject) => {
    try {
      // One for each server, so that two servers in a file don't share their routes
      const app = express();
      app.use(bodyParser.json());
      app.use(bodyParser.urlencoded({ extended: true }));
      routes(app, dependencies);
      // Listen on all interfaces. Node uses IPv6 (dual stack) where it's
      // available, and falls back to IPv4 where it isn't
      const server = app.listen(port);
      server.on('listening', () => {
        resolve(server);
      });
      // Without this, a failed listen leaves the promise pending forever
      server.on('error', reject);
    } catch (e) {
      reject(e);
    }
  });

export default start;
