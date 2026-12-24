package io.contract_testing.contractcase.test.httpserver.implementation;

/**
 * The user repository dependency of the {@link ExampleHttpServer}. State handlers replace this to
 * control the server.
 */
public interface UserRepository {

  /**
   * @param id the user ID
   * @return the user, or null if there's no user with this ID
   */
  ServerUser get(String id);
}
