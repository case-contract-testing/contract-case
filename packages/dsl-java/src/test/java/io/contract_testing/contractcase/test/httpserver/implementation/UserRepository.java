package io.contract_testing.contractcase.test.httpserver.implementation;

import java.util.List;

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

  /**
   * @param name the name of the user to create
   * @return the new user, with {@code active} and {@code score} set
   */
  default ServerUser create(String name) {
    return new ServerUser("1001", name, List.of(), true, 0.5);
  }
}
