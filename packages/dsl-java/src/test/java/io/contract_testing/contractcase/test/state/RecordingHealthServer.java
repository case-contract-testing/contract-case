package io.contract_testing.contractcase.test.state;

import static io.contract_testing.contractcase.test.state.RecordedCalls.INTERACTION;
import static io.contract_testing.contractcase.test.state.RecordedCalls.setup;
import static io.contract_testing.contractcase.test.state.RecordedCalls.teardown;
import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.test.httpserver.implementation.ExampleHttpServer;
import io.contract_testing.contractcase.test.httpserver.implementation.HealthService;
import java.io.IOException;
import java.net.ServerSocket;

/**
 * An example HTTP server that records when each health request arrives, with recording state handlers
 * for the states of HTTP-CD-03 and HTTP-SD-03. {@link #assertHandlersRanAroundTheRequest()} checks
 * the order.
 */
public final class RecordingHealthServer implements AutoCloseable {

  public static final String SERVER_IS_UP = "Server is up";
  public static final String ACTIVE_ETAG = "With an active etag of abc123";
  public static final String ETAG = "\"abc123\"";

  private final RecordedCalls calls = new RecordedCalls();

  private volatile boolean ready = false;
  private volatile String etag = null;

  private final ExampleHttpServer server;
  private final String baseUrl;

  private RecordingHealthServer() throws IOException {
    int port;
    try (var socket = new ServerSocket(0)) {
      port = socket.getLocalPort();
    }
    baseUrl = "http://localhost:" + port;
    server = ExampleHttpServer.start(
        port,
        new HealthService() {
          @Override
          public boolean ready() {
            // The server calls this once for each health request
            calls.interaction();
            return ready;
          }

          @Override
          public String etag() {
            return etag;
          }
        },
        // These tests only request /health, which doesn't use the user repository
        null);
  }

  /**
   * Starts the server on any free port
   */
  public static RecordingHealthServer start() throws IOException {
    return new RecordingHealthServer();
  }

  public String baseUrl() {
    return baseUrl;
  }

  @Override
  public void close() {
    server.close();
  }

  /**
   * Adds the recording state handlers to a config builder
   */
  public ContractCaseConfigBuilder withRecordingHandlers(ContractCaseConfigBuilder config) {
    return config
        .stateHandler(SERVER_IS_UP, calls.setupAndTeardown(SERVER_IS_UP, () -> {
          ready = true;
        }))
        .stateHandler(ACTIVE_ETAG, calls.setupAndTeardown(ACTIVE_ETAG, () -> {
          etag = ETAG;
        }));
  }

  /**
   * Fails unless both setups ran in order, then the request, then both teardowns
   */
  public void assertHandlersRanAroundTheRequest() {
    var recorded = calls.list();
    assertThat(recorded).hasSize(5);
    assertThat(recorded.subList(0, 3))
        .containsExactly(setup(SERVER_IS_UP), setup(ACTIVE_ETAG), INTERACTION);
    // The spec doesn't give an order for the teardowns
    assertThat(recorded.subList(3, 5))
        .containsExactlyInAnyOrder(teardown(SERVER_IS_UP), teardown(ACTIVE_ETAG));
  }
}
