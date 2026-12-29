package io.contract_testing.contractcase.test.config;

import static io.contract_testing.contractcase.test.config.ConfigTestInteractions.runConcatenate;
import static io.contract_testing.contractcase.test.config.ConfigTestInteractions.runZeroArgs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.NullNode;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.VerificationResult.Compatibility;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractToWrite;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallFunction;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Which contract files are written, where, and when. Every test writes to a temporary directory, so
 * that committed contracts are never touched.
 */
@DisplayName("CORE-FILE: writing contract files")
public class CoreFileDefineTest {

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

  @Test
  @DisplayName("[CORE-FILE-01] a written contract can be read back and verified")
  void roundTrip() {
    writeContract(overwriteReadBackConfig(), "firstFunction", "secondFunction");

    assertThat(verifyAndListCalledFunctions())
        .containsExactlyInAnyOrder("firstFunction", "secondFunction");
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

  @Test
  @DisplayName("[CORE-FILE-04] changedContracts defaults to FAIL")
  public void failsWhenTryingToOverwrite() {
    var original = new ContractDefiner(
        changedContractConfig().changedContracts(ChangedContractsBehaviour.OVERWRITE).build());
    runConcatenate(original);
    original.endRecord();

    var changed = new ContractDefiner(changedContractConfig().build());
    runZeroArgs(changed);

    assertThatThrownBy(changed::endRecord)
        .isInstanceOf(ContractCaseConfigurationError.class)
        .satisfies((e) -> assertThat(((ContractCaseConfigurationError) e).getErrorCode())
            .isEqualTo("OVERWRITE_CONTRACTS_NEEDED"));
  }

  @Test
  @DisplayName("[CORE-FILE-05] after changedContracts OVERWRITE, the new interaction is verified too")
  void overwrite() {
    writeContract(overwriteReadBackConfig(), "firstFunction");
    assertThat(verifyAndListCalledFunctions()).containsExactly("firstFunction");

    writeContract(overwriteReadBackConfig(), "firstFunction", "secondFunction");

    assertThat(verifyAndListCalledFunctions())
        .containsExactlyInAnyOrder("firstFunction", "secondFunction");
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

  private Path writeOnly(ContractToWrite contractToWrite, String consumerName) {
    var contract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName(consumerName)
            .providerName("No Provider")
            .contractDir(tempDir.toString())
            .changedContracts(ChangedContractsBehaviour.OVERWRITE)
            .contractsToWrite(List.of(contractToWrite))
            .publish(PublishType.NEVER)
            .build());
    runZeroArgs(contract);

    var paths = contract.endRecord().contractPaths();
    assertThat(paths).hasSize(1);
    return Path.of(paths.get(0));
  }

  private ContractCaseConfigBuilder changedContractConfig() {
    return ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("changed contract consumer")
        .providerName("changed contract provider")
        .contractDir(tempDir.toString())
        .publish(PublishType.NEVER)
        // Don't print logs or results, the failure is expected
        .logLevel(LogLevel.NONE)
        .printResults(false);
  }

  private ContractCaseConfigBuilder readBackConfig() {
    return ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("Read Back Consumer")
        .providerName("Read Back Provider")
        .contractDir(tempDir.toString())
        // Only the main file, because the verifier reads every file in the directory, and
        // would run each interaction in the main and hash files
        .contractsToWrite(List.of(ContractToWrite.MAIN))
        .publish(PublishType.NEVER);
  }

  /**
   * The default for changedContracts doesn't allow writing a new contract, or a changed one
   */
  private ContractCaseConfigBuilder overwriteReadBackConfig() {
    return readBackConfig().changedContracts(ChangedContractsBehaviour.OVERWRITE);
  }

  /**
   * Writes a contract with one caller stand-in for each function name
   */
  private static void writeContract(ContractCaseConfigBuilder config, String... functionNames) {
    var contract = new ContractDefiner(config.build());
    for (var functionName : functionNames) {
      contract.runInteraction(
          new InteractionDefinition<>(
              List.of(),
              WillCallFunction.builder()
                  .functionName(functionName)
                  .arguments(List.of())
                  // The builder rejects a Java null, so use a JSON null literal
                  .returnValue(NullNode.getInstance())
                  .build()),
          IndividualSuccessTestConfigBuilder.<String>builder()
              .withTrigger((setupInfo) -> setupInfo
                  .getFunction(setupInfo.getMockSetup("functionHandle"))
                  .apply(List.of()))
              .withTestResponse((result, setupInfo) -> assertThat(result).isEqualTo("null")));
    }
    contract.endRecord();
  }

  /**
   * Verifies the contract in the temporary directory, which must pass.
   *
   * @return the name of the function that each prepared test called. Exactly one per test.
   */
  private List<String> verifyAndListCalledFunctions() {
    var called = new CopyOnWriteArrayList<String>();
    try (var verifier = new ContractVerifier(readBackConfig().build())) {
      for (var functionName : List.of("firstFunction", "secondFunction")) {
        verifier.registerFunction(functionName, () -> {
          called.add(functionName);
          return null;
        });
      }
      var contracts = verifier.prepareVerifications(
          ContractCaseConfigBuilder.aContractCaseConfig().throwOnFail(true).build());
      assertThat(contracts).hasSize(1);
      var contract = contracts.get(0);
      contract.testHandles().forEach(verifier::runPreparedTest);
      assertThat(verifier.closePreparedVerification(contract).compatibility())
          .isEqualTo(Compatibility.COMPATIBLE);
      assertThat(called).hasSameSizeAs(contract.testHandles());
    }
    return List.copyOf(called);
  }
}
