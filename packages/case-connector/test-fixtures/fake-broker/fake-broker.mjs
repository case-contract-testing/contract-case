#!/usr/bin/env node
/**
 * A fake contract broker, shared by the tests of every language wrapper. It
 * has no dependencies, and nothing publishes it. See the README in this
 * directory for how to use it.
 */
import * as fs from 'node:fs';
import * as http from 'node:http';

const PORT_PREFIX = 'FAKE_BROKER_PORT=';
const CONTROL_PREFIX = '/__fake-broker__';

/** Everything the code under test sent, in the order it arrived */
const recordedRequests = [];

/** The contracts to serve: the paths are given as arguments */
const contracts = process.argv
  .slice(2)
  .map((filePath) => JSON.parse(fs.readFileSync(filePath, 'utf-8')));

const parseBody = (text) => {
  if (text === '') return null;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
};

const readBody = async (request) => {
  const chunks = [];
  for await (const chunk of request) {
    chunks.push(chunk);
  }
  return Buffer.concat(chunks).toString('utf-8');
};

const describeContract = ({ description }) =>
  `Pact between ${description.consumerName} and ${description.providerName}`;

/** What a real broker adds to a contract when it serves it */
const withLinks = (contract, index, baseUrl) => ({
  ...contract,
  createdAt: '2024-01-01T00:00:00+00:00',
  _links: {
    self: {
      title: 'Pact',
      name: describeContract(contract),
      href: `${baseUrl}/contracts/${index}`,
    },
    'pb:pact-version': {
      title: 'Pact content version permalink',
      name: `fake-version-${index}`,
      href: `${baseUrl}/contracts/${index}`,
    },
    'pb:publish-verification-results': {
      title: 'Publish verification results',
      href: `${baseUrl}/contracts/${index}/verification-results`,
    },
  },
});

/** Returns [status, body] for a request to the broker's own API */
const respond = (method, pathname, body, baseUrl) => {
  if (method === 'POST' && pathname === '/contracts/publish') {
    return [
      200,
      {
        notices: [
          {
            type: 'debug',
            text: `Created ${body?.pacticipantName} version ${body?.pacticipantVersionNumber}`,
          },
        ],
      },
    ];
  }

  const forVerification = /^\/pacts\/provider\/([^/]+)\/for-verification$/.exec(
    pathname,
  );
  if (method === 'POST' && forVerification) {
    const providerName = decodeURIComponent(forVerification[1]);
    return [
      200,
      {
        _embedded: {
          pacts: contracts.flatMap((contract, index) =>
            contract.description.providerName === providerName
              ? [
                  {
                    verificationProperties: { notices: [] },
                    _links: {
                      self: {
                        name: describeContract(contract),
                        href: `${baseUrl}/contracts/${index}`,
                      },
                    },
                  },
                ]
              : [],
          ),
        },
        _links: {
          self: {
            title: 'Pacts to be verified',
            href: `${baseUrl}${pathname}`,
          },
        },
      },
    ];
  }

  const contractPath = /^\/contracts\/(\d+)(\/verification-results)?$/.exec(
    pathname,
  );
  const contract = contractPath && contracts[Number(contractPath[1])];
  if (contract && method === 'GET' && !contractPath[2]) {
    return [200, withLinks(contract, Number(contractPath[1]), baseUrl)];
  }
  if (contract && method === 'POST' && contractPath[2]) {
    return [201, { ...body, _links: {} }];
  }

  return [404, { error: `The fake broker has no ${method} ${pathname}` }];
};

const server = http.createServer(async (request, response) => {
  const send = (status, body) => {
    response.writeHead(status, { 'content-type': 'application/hal+json' });
    response.end(JSON.stringify(body));
  };

  const body = parseBody(await readBody(request));
  const { pathname } = new URL(request.url, 'http://localhost');

  if (pathname === `${CONTROL_PREFIX}/requests` && request.method === 'GET') {
    send(200, recordedRequests);
    return;
  }

  // The headers' names are always lowercase
  recordedRequests.push({
    method: request.method,
    path: pathname,
    headers: request.headers,
    body,
  });

  if (request.headers.authorization === undefined) {
    send(401, { error: 'The fake broker needs an authorization header' });
    return;
  }
  send(
    ...respond(
      request.method,
      pathname,
      body,
      `http://127.0.0.1:${server.address().port}`,
    ),
  );
});

// Our parent holds the other end of stdin. It closes when the parent closes
// it, and also when the parent dies for any reason, so we can't be left running.
process.stdin.on('end', () => process.exit(0));
process.stdin.on('error', () => process.exit(0));
process.stdin.resume();

server.listen(0, '127.0.0.1', () => {
  process.stdout.write(`${PORT_PREFIX}${server.address().port}\n`);
});
