package io.contract_testing.contractcase.test.config;

import static io.contract_testing.contractcase.test.config.ConfigTestInteractions.runConcatenate;
import static io.contract_testing.contractcase.test.config.ConfigTestInteractions.runZeroArgs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractToWrite;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Configuration that controls where and when contracts are written. Every test writes to a
 * temporary directory, so that committed contracts are never touched.
 */
public class ContractLocationConfigTest {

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

  private static Path writeFirstContract(ContractCaseConfig config) {
    var contract = new ContractDefiner(config);
    runConcatenate(contract);
    var paths = contract.endRecord().contractPaths();
    assertThat(paths).hasSize(1);
    return Path.of(paths.get(0));
  }

  @Test
  @DisplayName("[CORE-FILE-06] contractDir (definer) writes every contract inside it")
  void contractDirIsUsed() {
    var contract = new ContractDefiner(baseConfig()
        .contractDir(tempDir.toString())
        .changedContracts(ChangedContractsBehaviour.OVERWRITE)
        .build());
    runZeroArgs(contract);
    var paths = contract.endRecord().contractPaths();

    assertThat(paths).isNotEmpty();
    assertThat(paths).allSatisfy((path) -> {
      assertThat(Path.of(path).toAbsolutePath().normalize())
          .startsWith(tempDir.toAbsolutePath().normalize());
      assertThat(Path.of(path)).exists();
    });
  }

  @Test
  @DisplayName("[CORE-FILE-07] contractFilename writes the main contract to exactly that path")
  void contractFilenameIsUsed() {
    var filename = tempDir.resolve("exactly-here.case.json").toAbsolutePath();
    var contract = new ContractDefiner(baseConfig()
        .contractFilename(filename.toString())
        .changedContracts(ChangedContractsBehaviour.OVERWRITE)
        .build());
    runZeroArgs(contract);
    var paths = contract.endRecord().contractPaths();

    assertThat(paths).contains(filename.toString());
    assertThat(filename).exists();
  }

  @Test
  @DisplayName("[CORE-CFG-07] adviceOverrides replaces the advice in an error")
  void adviceOverridesAreUsed() {
    writeFirstContract(baseConfig()
        .contractDir(tempDir.toString())
        .contractsToWrite(List.of(ContractToWrite.MAIN))
        .changedContracts(ChangedContractsBehaviour.OVERWRITE)
        .build());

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
