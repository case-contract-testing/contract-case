export interface ErrorResponse {
  message: string;
}

// This will need to change when we build out the service
export type HelloResponse = { hello: string };

export interface User {
  userId: string;
  name: string;
  // Optional. Users without their own tags get the default tags
  tags?: Array<string>;
  active?: boolean;
  score?: number;
}

export interface NewUser {
  name: string;
  avatar?: string;
  preferences?: Record<string, string>;
}

export type UserTagsResponse = { tags: Array<string> };
