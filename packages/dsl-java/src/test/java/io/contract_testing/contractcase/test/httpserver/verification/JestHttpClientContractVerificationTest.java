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
 * Verifies the HTTP client contract written by the Jest wrapper against the Java example HTTP
 * server. This proves the Java wrapper agrees with the Jest one on behaviour.
 */
public class JestHttpClientContractVerificationTest {

  private static final int PORT = 8133;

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
  @DisplayName("[XL-03] verifies the reference HC contract")
  public void testVerifyJestHttpClientContract() {
    try (var verifier = new ContractVerifier(ContractCaseConfigBuilder.aContractCaseConfig()
        .providerName("http response provider")
        .publish(PublishType.NEVER)
        .contractDir("../contract-case-dsl-js-jest/case-contracts/http-response-provider/")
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
