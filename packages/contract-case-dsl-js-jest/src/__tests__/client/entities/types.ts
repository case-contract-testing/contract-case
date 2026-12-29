export type ServerHealth = 'up' | 'down';

/** Either a bearer token, or a username and password for basic auth */
export type Credentials = string | { username: string; password: string };
