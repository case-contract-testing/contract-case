package io.contract_testing.contractcase.test.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class ChangedContractsFailTest {

  @TempDir
  Path contractDir;

  private ContractCaseConfigBuilder baseConfig() {
    return ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("changed contract consumer")
        .providerName("changed contract provider")
        .contractDir(contractDir.toString())
        .publish(PublishType.NEVER)
        // Don't print logs or results, the failure is expected
        .logLevel(LogLevel.NONE)
        .printResults(false);
  }

  @Test
  @DisplayName("[CORE-FILE-04] changedContracts defaults to FAIL")
  public void failsWhenTryingToOverwrite() {
    var original = new ContractDefiner(
        baseConfig().changedContracts(ChangedContractsBehaviour.OVERWRITE).build());
    ConfigTestInteractions.runConcatenate(original);
    original.endRecord();

    var changed = new ContractDefiner(baseConfig().build());
    ConfigTestInteractions.runZeroArgs(changed);

    assertThatThrownBy(changed::endRecord)
        .isInstanceOf(ContractCaseConfigurationError.class)
        .satisfies((e) -> assertThat(((ContractCaseConfigurationError) e).getErrorCode())
            .isEqualTo("OVERWRITE_CONTRACTS_NEEDED"));
  }
}
