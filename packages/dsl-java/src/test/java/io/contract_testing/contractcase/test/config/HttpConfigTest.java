package io.contract_testing.contractcase.test.config;

import com.sun.net.httpserver.HttpServer;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.StateHandler;
import io.contract_testing.contractcase.dsl.interactions.http.WillReceiveHttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpResponse;
import io.contract_testing.contractcase.dsl.states.InState;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Configuration for HTTP interactions: the top-level <code>baseUrlUnderTest</code>, and
 * per-interaction overrides of the suite's configuration.
 * <p>
 * The provider-driven cases run against a tiny health check server, which always answers
 * <code>GET /health</code> with <code>200 {"status":"up"}</code>.
 */
public class HttpConfigTest {

  private static final int SERVER_PORT = 8140;
  private static final String SERVER_URL = "http://127.0.0.1:" + SERVER_PORT;

  /**
   * Nothing listens here.
   */
  private static final String UNUSED_URL = "http://127.0.0.1:8149";

  private static HttpServer server;

  @TempDir
  Path contractDir;

  @BeforeAll
  static void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", SERVER_PORT), 0);
    server.createContext("/health", (exchange) -> {
      var body = "{\"status\":\"up\"}".getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().add("content-type", "application/json");
      exchange.sendResponseHeaders(200, body.length);
      try (var out = exchange.getResponseBody()) {
        out.write(body);
      }
    });
    server.start();
  }

  @AfterAll
  static void stopServer() {
    server.stop(0);
  }

  private ContractCaseConfigBuilder baseConfig(String providerName) {
    return ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("Java Http Config Consumer")
        .providerName(providerName)
        .contractDir(contractDir.toString())
        .changedContracts(ChangedContractsBehaviour.OVERWRITE)
        .publish(PublishType.NEVER)
        .logLevel(LogLevel.NONE)
        .printResults(false)
        .stateHandler("Server is up", StateHandler.setupFunction(() -> {
        }));
  }

  /**
   * HTTP-SD-01
   */
  private static InteractionDefinition<WillReceiveHttpRequest> healthCheckReceived() {
    return new InteractionDefinition<>(
        List.of(new InState("Server is up")),
        WillReceiveHttpRequest.builder()
            .request(HttpRequest.builder()
                .method("GET")
                .path("/health")
                .headers(Map.of("accept", "application/json"))
                .build())
            .response(HttpResponse.builder()
                .status(200)
                .body(Map.of("status", "up"))
                .build())
            .build());
  }

  @Test
  @DisplayName("[HTTP-SD-16] top-level baseUrlUnderTest")
  void topLevelBaseUrlUnderTest() {
    var contract = new ContractDefiner(baseConfig("Java Http Config Provider")
        .baseUrlUnderTest(SERVER_URL)
        .build());

    contract.runInteraction(healthCheckReceived());
    contract.endRecord();
  }

  @Test
  @DisplayName("[CORE-CFG-06] per-interaction config override: mockConfig")
  void interactionOverridesMockConfig() {
    // The suite points at a URL where nothing listens, so this only passes
    // if the interaction's mockConfig takes effect
    var contract = new ContractDefiner(baseConfig("Java Http Config Provider")
        .mockConfig("http", Map.of("baseUrlUnderTest", UNUSED_URL))
        .build());

    // HTTP-SD-01
    contract.runInteraction(
        healthCheckReceived(),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .mockConfig("http", Map.of("baseUrlUnderTest", SERVER_URL)));
    contract.endRecord();
  }
}
