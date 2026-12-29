package io.contract_testing.contractcase.test.state;

import static io.contract_testing.contractcase.test.state.RecordedCalls.INTERACTION;
import static io.contract_testing.contractcase.test.state.RecordedCalls.setup;
import static io.contract_testing.contractcase.test.state.RecordedCalls.teardown;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.HTTP_CLIENT_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.HTTP_CLIENT_PROVIDER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.HTTP_SV_02_CONTRACT_DIR;
import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.http.WillReceiveHttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpResponse;
import io.contract_testing.contractcase.dsl.states.InState;
import io.contract_testing.contractcase.test.httpserver.implementation.ExampleHttpServer;
import io.contract_testing.contractcase.test.httpserver.implementation.HealthService;
import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * When state handlers run, for an interaction where the code under test is an HTTP server.
 */
public class HttpStateHandlerOrderTest {

  private static final String SERVER_IS_UP = "Server is up";
  private static final String ACTIVE_ETAG = "With an active etag of abc123";
  private static final String ETAG = "\"abc123\"";

  private final RecordedCalls calls = new RecordedCalls();

  private volatile boolean ready = false;
  private volatile String etag = null;

  private ExampleHttpServer server;
  private String baseUrl;

  @BeforeEach
  void startServer() throws IOException {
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

  @AfterEach
  void stopServer() {
    server.close();
  }

  @Test
  @DisplayName("[HTTP-SD-17] state handlers run around the request (definer)")
  void definer(@TempDir Path contractDir) {
    var contract = new ContractDefiner(withRecordingHandlers(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("State Handler HTTP Consumer")
            .providerName("State Handler HTTP Provider")
            .contractDir(contractDir.toString())
            .changedContracts(ChangedContractsBehaviour.OVERWRITE)
            .publish(PublishType.NEVER))
        .build());

    // HTTP-SD-03
    contract.runInteraction(new InteractionDefinition<>(
        List.of(new InState(SERVER_IS_UP), new InState(ACTIVE_ETAG)),
        WillReceiveHttpRequest.builder()
            .request(HttpRequest.builder()
                .method("GET")
                .path("/health")
                .headers(Map.of("accept", "application/json", "if-none-match", ETAG))
                .build())
            .response(HttpResponse.builder().status(304).build())
            .build()));
    contract.endRecord();

    assertHandlersRanAroundTheRequest();
  }

  @Test
  @DisplayName("[HTTP-SV-02] state handlers run around the request (verifier)")
  void verifier() {
    try (var verifier = new ContractVerifier(withRecordingHandlers(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName(HTTP_CLIENT_CONSUMER)
            .providerName(HTTP_CLIENT_PROVIDER)
            // This contract has only the HTTP-CD-03 interaction
            .contractDir(HTTP_SV_02_CONTRACT_DIR)
            .publish(PublishType.NEVER)
            .throwOnFail(true))
        .build())) {
      WholeContract.verify(verifier);
    }

    assertHandlersRanAroundTheRequest();
  }

  private ContractCaseConfigBuilder withRecordingHandlers(ContractCaseConfigBuilder config) {
    return config
        .mockConfig("http", Map.of("baseUrlUnderTest", baseUrl))
        .stateHandler(SERVER_IS_UP, calls.setupAndTeardown(SERVER_IS_UP, () -> {
          ready = true;
        }))
        .stateHandler(ACTIVE_ETAG, calls.setupAndTeardown(ACTIVE_ETAG, () -> {
          etag = ETAG;
        }));
  }

  private void assertHandlersRanAroundTheRequest() {
    var recorded = calls.list();
    assertThat(recorded).hasSize(5);
    assertThat(recorded.subList(0, 3))
        .containsExactly(setup(SERVER_IS_UP), setup(ACTIVE_ETAG), INTERACTION);
    // The spec doesn't give an order for the teardowns
    assertThat(recorded.subList(3, 5))
        .containsExactlyInAnyOrder(teardown(SERVER_IS_UP), teardown(ACTIVE_ETAG));
  }
}
