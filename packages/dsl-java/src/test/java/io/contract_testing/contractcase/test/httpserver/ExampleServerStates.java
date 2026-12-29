package io.contract_testing.contractcase.test.httpserver;

import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.StateHandler;
import io.contract_testing.contractcase.test.httpserver.implementation.ExampleHttpServer;
import io.contract_testing.contractcase.test.httpserver.implementation.HealthService;
import io.contract_testing.contractcase.test.httpserver.implementation.ServerUser;
import io.contract_testing.contractcase.test.httpserver.implementation.UserRepository;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Starts the example HTTP server with mocked dependencies, and provides the state handlers that
 * control them.
 */
public class ExampleServerStates {

  private volatile boolean mockHealthStatus = true;
  private volatile String mockHealthEtag = null;
  private volatile Function<String, ServerUser> mockGetUser = (id) -> null;

  private final HealthService healthService = new HealthService() {
    @Override
    public boolean ready() {
      return mockHealthStatus;
    }

    @Override
    public String etag() {
      return mockHealthEtag;
    }
  };

  private final UserRepository userRepository = (id) -> mockGetUser.apply(id);

  /**
   * Starts the example server with this object's mocked dependencies.
   *
   * @param port the port to listen on
   * @return the running server
   * @throws IOException if the server can't start
   */
  public ExampleHttpServer startServer(int port) throws IOException {
    return ExampleHttpServer.start(port, healthService, userRepository);
  }

  /**
   * @param port the port the server listens on
   * @return the base URL of a server started with {@link #startServer(int)}
   */
  public static String baseUrl(int port) {
    return "http://localhost:" + port;
  }

  /**
   * @return the state handlers for every state the HTTP contracts use
   */
  public Map<String, StateHandler> stateHandlers() {
    return Map.of(
        "Server is up",
        StateHandler.setupFunction(() -> {
          mockHealthStatus = true;
        }),
        "Server is down",
        StateHandler.setupFunction(() -> {
          mockHealthStatus = false;
        }),
        "With an active etag of abc123",
        StateHandler.setupAndTeardown(
            () -> {
              mockHealthEtag = "\"abc123\"";
            },
            () -> {
              mockHealthEtag = null;
            }
        ),
        "A user exists",
        StateHandler.setupAndTeardown(
            () -> {
              final var userId = "42";
              mockGetUser = (id) -> userId.equals(id)
                  ? new ServerUser(userId, "John", List.of("admin"))
                  : null;
              return Map.of("userId", userId);
            },
            () -> {
              mockGetUser = (id) -> null;
            }
        ),
        "No users exist",
        StateHandler.setupFunction(() -> {
          mockGetUser = (id) -> null;
          return Map.of("userId", "12");
        })
    );
  }

  /**
   * Adds every state handler from {@link #stateHandlers()} to a config builder.
   *
   * @param builder the config builder
   * @return the same builder
   */
  public ContractCaseConfigBuilder withStateHandlers(ContractCaseConfigBuilder builder) {
    stateHandlers().forEach(builder::stateHandler);
    return builder;
  }
}
