package io.contract_testing.contractcase.test.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractToWrite;
import io.contract_testing.contractcase.configuration.PublishType;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Choosing which contract files to write.
 */
public class ContractsToWriteTest {

  @TempDir
  Path contractDir;

  private Path writeOnly(ContractToWrite contractToWrite, String consumerName) {
    var contract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName(consumerName)
            .providerName("No Provider")
            .contractDir(contractDir.toString())
            .changedContracts(ChangedContractsBehaviour.OVERWRITE)
            .contractsToWrite(List.of(contractToWrite))
            .publish(PublishType.NEVER)
            .build());
    ConfigTestInteractions.runZeroArgs(contract);

    var paths = contract.endRecord().contractPaths();
    assertThat(paths).hasSize(1);
    return Path.of(paths.get(0));
  }

  @Test
  @DisplayName("[CORE-FILE-02] contractsToWrite: ['main']")
  void writesOnlyTheMainContract() {
    var path = writeOnly(ContractToWrite.MAIN, "Write Main Only");

    assertThat(path).exists();
    assertThat(path.getFileName().toString()).endsWith("-main.case.json");
  }

  @Test
  @DisplayName("[CORE-FILE-03] contractsToWrite: ['hash']")
  void writesOnlyTheHashContract() {
    var path = writeOnly(ContractToWrite.HASH, "Write Hash Only");

    assertThat(path).exists();
    assertThat(path.getFileName().toString())
        .endsWith(".case.json")
        .doesNotEndWith("-main.case.json");
  }
}
