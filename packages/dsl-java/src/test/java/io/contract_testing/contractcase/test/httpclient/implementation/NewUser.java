package io.contract_testing.contractcase.test.httpclient.implementation;

import java.util.Map;

/**
 * The details of a user to create.
 *
 * @param name        the user's name
 * @param avatar      the user's avatar, or null to leave it out. The client sends it base64-encoded
 * @param preferences the user's preferences, or null to leave them out. The client sends them as a
 *                    JSON string
 */
public record NewUser(String name, String avatar, Map<String, String> preferences) {

  public NewUser(String name) {
    this(name, null, null);
  }
}
