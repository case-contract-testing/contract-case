package io.contract_testing.contractcase.test.config;

import static io.contract_testing.contractcase.test.config.ConfigTestInteractions.runConcatenate;
import static io.contract_testing.contractcase.test.config.ConfigTestInteractions.runZeroArgs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractCaseConfig;
import io.contract_testing.contractcase.configuration.ContractToWrite;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.http.WillReceiveHttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpResponse;
import io.contract_testing.contractcase.dsl.states.InState;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import io.contract_testing.contractcase.test.state.RecordingHealthServer;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("CORE-CFG: configuration and lifecycle (definer)")
public class CoreCfgDefineTest {

  /**
   * Nothing listens here.
   */
  private static final String UNUSED_URL = "http://127.0.0.1:8149";

  @TempDir
  Path tempDir;

  private static ContractCaseConfigBuilder baseConfig() {
    return ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("Java Config Consumer")
        .providerName("Java Config Provider")
        .publish(PublishType.NEVER)
        .logLevel(LogLevel.NONE)
        .printResults(false);
  }

  /**
   * Writes to a temporary directory, so that committed contracts are never touched
   */
  private ContractCaseConfigBuilder tempDirConfig() {
    return baseConfig()
        .contractDir(tempDir.toString())
        .changedContracts(ChangedContractsBehaviour.OVERWRITE);
  }

  private static ContractDefiner emptyContract() {
    return new ContractDefiner(
        ContractCaseConfig.ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("empty contract consumer")
            .providerName("empty contract provider")
            .publish(PublishType.NEVER)
            .logLevel(LogLevel.NONE)
            .printResults(false)
            .build());
  }

  @Test
  @DisplayName("[CORE-CFG-01] writing an empty contract fails with NO_INTERACTIONS_DEFINED")
  void writingAnEmptyContractFailsWithNoInteractionsDefined() {
    assertThatThrownBy(() -> emptyContract().endRecord())
        .isInstanceOf(ContractCaseConfigurationError.class)
        .satisfies((e) -> assertThat(
            ((ContractCaseConfigurationError) e).getErrorCode())
            .isEqualTo("NO_INTERACTIONS_DEFINED"));
  }

  @Test
  @DisplayName("[CORE-CFG-02] the contract-written result has the slugs and paths")
  void contractWrittenResult() {
    var contract = new ContractDefiner(tempDirConfig().build());
    runZeroArgs(contract);
    var result = contract.endRecord();

    assertThat(result.consumerSlug()).isEqualTo("java-config-consumer");
    assertThat(result.providerSlug()).isEqualTo("java-config-provider");
    // The main and hash contracts
    assertThat(result.contractPaths()).hasSize(2);
    assertThat(result.contractPaths()).allSatisfy(
        (path) -> assertThat(path).endsWith(".case.json"));
  }

  @Test
  @DisplayName("[CORE-CFG-03] an interaction after endRecord() fails with a configuration error")
  void interactionAfterEndRecord() {
    var contract = new ContractDefiner(tempDirConfig().build());
    runZeroArgs(contract);
    contract.endRecord();

    assertThatThrownBy(() -> runZeroArgs(contract))
        .isInstanceOf(ContractCaseConfigurationError.class);
  }

  @Test
  @DisplayName("[CORE-CFG-06] per-interaction config override: mockConfig")
  void interactionOverridesMockConfig() throws IOException {
    try (var server = RecordingHealthServer.start()) {
      // The suite points at a URL where nothing listens, so this only passes
      // if the interaction's mockConfig takes effect
      var contract = new ContractDefiner(server.withRecordingHandlers(tempDirConfig())
          .mockConfig("http", Map.of("baseUrlUnderTest", UNUSED_URL))
          .build());

      // HTTP-SD-01
      contract.runInteraction(
          new InteractionDefinition<>(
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
                  .build()),
          IndividualSuccessTestConfigBuilder.<String>builder()
              .mockConfig("http", Map.of("baseUrlUnderTest", server.baseUrl())));
      contract.endRecord();
    }
  }

  @Test
  @DisplayName("[CORE-CFG-07] adviceOverrides replaces the advice in an error")
  void adviceOverridesAreUsed() {
    var original = new ContractDefiner(
        tempDirConfig().contractsToWrite(List.of(ContractToWrite.MAIN)).build());
    runConcatenate(original);
    original.endRecord();

    // Default changedContracts (FAIL), with an interaction that differs from the one on disk
    var contract = new ContractDefiner(baseConfig()
        .contractDir(tempDir.toString())
        .contractsToWrite(List.of(ContractToWrite.MAIN))
        .adviceOverrides(Map.of("OVERWRITE_CONTRACTS_NEEDED", "custom advice"))
        .build());
    runZeroArgs(contract);

    assertThatThrownBy(contract::endRecord)
        .isInstanceOf(ContractCaseConfigurationError.class)
        .hasMessageContaining("custom advice")
        .satisfies((e) -> assertThat(((ContractCaseConfigurationError) e).getErrorCode())
            .isEqualTo("OVERWRITE_CONTRACTS_NEEDED"));
  }
}
