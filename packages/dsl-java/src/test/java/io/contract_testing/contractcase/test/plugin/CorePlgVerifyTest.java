package io.contract_testing.contractcase.test.plugin;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.VerificationResult.Compatibility;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifies a contract that needs a plugin. This uses a {@link FreshConnector}, because another test
 * in this JVM might have loaded the plugin already.
 */
@DisplayName("CORE-PLG: plugins (verifier)")
public class CorePlgVerifyTest {

  @Test
  @DisplayName("[CORE-PLG-02] loadPlugins on the verifier")
  void verifiesAContractThatNeedsAPlugin() throws IOException, InterruptedException {
    FreshConnector.run(VerifyWithPlugin.class);
  }

  static class VerifyWithPlugin implements FreshConnector.Scenario {

    @Override
    public void run(String... args) {
      try (var verifier = new ContractVerifier(
          ContractCaseConfigBuilder.aContractCaseConfig()
              .consumerName("plugin fixture consumer")
              .providerName("plugin fixture provider")
              // Written by CORE-PLG-01. This is one file, because verifying the directory would
              // run the interaction twice: it also holds the contract's hash file
              .contractFilename(Path.of("case-contracts", "plugin-fixture-provider",
                  "plugin-fixture-consumer-main.case.json").toString())
              .publish(PublishType.NEVER)
              .build())) {
        verifier.loadPlugins("@contract-case/test-plugin-fixture");
        // The plugin's matcher accepts any value, so this doesn't need to match the example
        verifier.registerFunction("returnsPluginMatchedValue",
            () -> "\"a different value to the example\"");

        var contracts = verifier.prepareVerifications(
            ContractCaseConfigBuilder.aContractCaseConfig().throwOnFail(true).build());

        assertThat(contracts).hasSize(1);
        assertThat(contracts.get(0).testHandles()).hasSize(1);
        verifier.runPreparedTest(contracts.get(0).testHandles().get(0));
        assertThat(verifier.closePreparedVerification(contracts.get(0)).compatibility())
            .isEqualTo(Compatibility.COMPATIBLE);
      }
    }
  }
}
