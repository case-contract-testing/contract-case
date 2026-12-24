package io.contract_testing.contractcase.test.httpserver.verification;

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
 * Verifies the HTTP client contract written by {@code HttpApiExampleTest} against the example
 * HTTP server, with the state handlers given per run.
 */
public class HttpClientContractVerificationTest {

  private static final int PORT = 8131;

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
  @DisplayName("[VER-05] state handlers against a real server")
  public void testVerifyWithStateHandlers() {
    try (var verifier = new ContractVerifier(ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("Java Example HTTP Client")
        .providerName("Java Example HTTP Server")
        .publish(PublishType.NEVER)
        .build())) {
      verifier.runVerification(states.withStateHandlers(
              ContractCaseConfigBuilder.aContractCaseConfig()
                  .printResults(true)
                  .throwOnFail(true)
                  .mockConfig(
                      "http",
                      Map.of("baseUrlUnderTest", ExampleServerStates.baseUrl(PORT))
                  ))
          .build());
    }
  }
}
