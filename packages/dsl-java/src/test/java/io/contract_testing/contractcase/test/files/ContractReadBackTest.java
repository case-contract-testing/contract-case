package io.contract_testing.contractcase.test.files;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.NullNode;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.VerificationResult.Compatibility;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractToWrite;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallFunction;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Writes contracts to a temporary directory, then reads them back by verifying them.
 */
public class ContractReadBackTest {

  @TempDir
  Path contractDir;

  @Test
  @DisplayName("[CORE-FILE-01] a written contract can be read back and verified")
  void roundTrip() {
    writeContract(overwriteConfig(), "firstFunction", "secondFunction");

    assertThat(verifyAndListCalledFunctions())
        .containsExactlyInAnyOrder("firstFunction", "secondFunction");
  }

  @Test
  @DisplayName("[CORE-FILE-05] after changedContracts OVERWRITE, the new interaction is verified too")
  void overwrite() {
    writeContract(overwriteConfig(), "firstFunction");
    assertThat(verifyAndListCalledFunctions()).containsExactly("firstFunction");

    writeContract(overwriteConfig(), "firstFunction", "secondFunction");

    assertThat(verifyAndListCalledFunctions())
        .containsExactlyInAnyOrder("firstFunction", "secondFunction");
  }

  private ContractCaseConfigBuilder baseConfig() {
    return ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("Read Back Consumer")
        .providerName("Read Back Provider")
        .contractDir(contractDir.toString())
        // Only the main file, because the verifier reads every file in the directory, and
        // would run each interaction in the main and hash files
        .contractsToWrite(List.of(ContractToWrite.MAIN))
        .publish(PublishType.NEVER);
  }

  /**
   * The default for changedContracts doesn't allow writing a new contract, or a changed one
   */
  private ContractCaseConfigBuilder overwriteConfig() {
    return baseConfig().changedContracts(ChangedContractsBehaviour.OVERWRITE);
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
    try (var verifier = new ContractVerifier(baseConfig().build())) {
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
