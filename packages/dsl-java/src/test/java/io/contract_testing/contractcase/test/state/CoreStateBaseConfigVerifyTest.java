package io.contract_testing.contractcase.test.state;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.test.httpserver.ExampleServerStates;
import io.contract_testing.contractcase.test.httpserver.implementation.ExampleHttpServer;
import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifies the HTTP client contract written by {@code HttpCdDefineTest} against the example
 * HTTP server, with the state handlers given to the verifier's constructor, and no per-run
 * config.
 */
@DisplayName("CORE-STATE: state handlers in the base config (verifier)")
public class CoreStateBaseConfigVerifyTest {

  private static final int PORT = 8132;

  private ExampleServerStates states;
  private ExampleHttpServer server;

  @BeforeEach
  void startServer() throws IOException {
    states = new ExampleServerStates();
    server = states.startServer(PORT);
  }

  @AfterEach
  void stopServer() {
    server.close();
  }

  @Test
  @DisplayName("[CORE-STATE-08] state handlers in the base config")
  public void testVerifyWithStateHandlersInConstructor() {
    try (var verifier = new ContractVerifier(states.withStateHandlers(
            ContractCaseConfigBuilder.aContractCaseConfig()
                .consumerName("http response consumer")
                .providerName("http response provider")
                .publish(PublishType.NEVER)
                .printResults(true)
                .throwOnFail(true)
                .mockConfig(
                    "http",
                    Map.of("baseUrlUnderTest", ExampleServerStates.baseUrl(PORT))
                ))
        .build())) {
      verifier.runVerification();
    }
  }
}
