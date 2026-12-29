package io.contract_testing.contractcase.test.httpserver.verification;

import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.HTTP_CLIENT_CONSUMER_NAME;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.HTTP_CLIENT_PROVIDER_NAME;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.HTTP_SV_02_CONTRACT_DIR;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.test.httpserver.ExampleServerStates;
import io.contract_testing.contractcase.test.httpserver.implementation.ExampleHttpServer;
import io.contract_testing.contractcase.test.state.RecordingHealthServer;
import io.contract_testing.contractcase.test.state.WholeContract;
import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifies the HTTP client contract written by {@code HttpCdDefineTest} against the example
 * HTTP server, with the state handlers given per run.
 */
@DisplayName("HTTP-SV: verifying HTTP servers")
public class HttpSvVerifyTest {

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
  @DisplayName("[HTTP-SV-01] state handlers against a real server")
  public void testVerifyWithStateHandlers() {
    try (var verifier = new ContractVerifier(ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("http response consumer")
        .providerName("http response provider")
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

  @Test
  @DisplayName("[HTTP-SV-02] state handlers run around the request (verifier)")
  void stateHandlersRunAroundTheRequest() throws IOException {
    try (var healthServer = RecordingHealthServer.start()) {
      try (var verifier = new ContractVerifier(healthServer.withRecordingHandlers(
              ContractCaseConfigBuilder.aContractCaseConfig()
                  .consumerName(HTTP_CLIENT_CONSUMER_NAME)
                  .providerName(HTTP_CLIENT_PROVIDER_NAME)
                  // This contract has only the HTTP-CD-03 interaction
                  .contractDir(HTTP_SV_02_CONTRACT_DIR)
                  .publish(PublishType.NEVER)
                  .throwOnFail(true)
                  .mockConfig("http", Map.of("baseUrlUnderTest", healthServer.baseUrl())))
          .build())) {
        WholeContract.verify(verifier);
      }

      healthServer.assertHandlersRanAroundTheRequest();
    }
  }
}
