package io.contract_testing.contractcase.test.plugin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallFunction;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Every way of packaging a plugin, using the entry points of
 * case-connector/test-fixtures/contract-case-test-plugin. The default export is CORE-PLG-01, in
 * {@link CorePlgDefineTest}.
 * <p>
 * Each entry point is loaded in a {@link FreshConnector}, so that nothing else can have loaded it
 * first.
 */
@DisplayName("CORE-PLG: ways of packaging a plugin")
public class CorePlgPackagingTest {

  private static final String PLUGIN_PACKAGE = "@contract-case/test-plugin-fixture";

  @TempDir
  Path contractDir;

  @Test
  @DisplayName("[CORE-PLG-04] plugin packaged with module.exports")
  void moduleExports() throws IOException, InterruptedException {
    loadInFreshConnector("module-exports");
  }

  @Test
  @DisplayName("[CORE-PLG-04] plugin packaged as an ESM default export")
  void esmDefault() throws IOException, InterruptedException {
    loadInFreshConnector("esm-default");
  }

  @Test
  @DisplayName("[CORE-PLG-04] plugin packaged as named exports")
  void namedExports() throws IOException, InterruptedException {
    loadInFreshConnector("named-exports");
  }

  @Test
  @DisplayName("[CORE-PLG-05] a package that isn't a plugin")
  void notAPlugin() {
    var contract = new ContractDefiner(config(contractDir.toString())
        // Don't print logs or results, the failure is expected
        .logLevel(LogLevel.NONE)
        .printResults(false)
        .build());

    assertThatThrownBy(() -> contract.loadPlugins(PLUGIN_PACKAGE + "/not-a-plugin"))
        .isInstanceOf(ContractCaseConfigurationError.class)
        .hasMessageContaining(PLUGIN_PACKAGE + "/not-a-plugin")
        .satisfies((e) -> assertThat(((ContractCaseConfigurationError) e).getErrorCode())
            .isEqualTo("INVALID_PLUGIN_MODULE"));
  }

  private void loadInFreshConnector(String entryPoint) throws IOException, InterruptedException {
    FreshConnector.run(LoadAndUsePlugin.class, entryPoint, contractDir.toString());
  }

  /**
   * Loads one entry point of the fixture package, and uses its matcher. The matcher type and the
   * value it strips to both contain the entry point's name.
   */
  static class LoadAndUsePlugin implements FreshConnector.Scenario {

    @Override
    public void run(String... args) {
      var entryPoint = args[0];
      var contractDir = args[1];
      var contract = new ContractDefiner(config(contractDir).build());
      contract.loadPlugins(PLUGIN_PACKAGE + "/" + entryPoint);

      contract.runInteraction(
          new InteractionDefinition<>(
              List.of(),
              WillCallFunction.builder()
                  .functionName("returnsPluginMatchedValue")
                  .arguments(List.of())
                  .returnValue(Map.of(
                      "_case:matcher:type", "test-fixture:" + entryPoint + ":Matcher"))
                  .build()),
          IndividualSuccessTestConfigBuilder.<String>builder()
              .withTrigger((setupInfo) -> setupInfo
                  .getFunction(setupInfo.getMockSetup("functionHandle"))
                  .apply(List.of()))
              .withTestResponse((result, setupInfo) ->
                  assertThat(result).isEqualTo("\"stripped-by-" + entryPoint + "\"")));
      contract.endRecord();
    }
  }

  private static ContractCaseConfigBuilder config(String contractDir) {
    return ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("Plugin Packaging Consumer")
        .providerName("Plugin Packaging Provider")
        .contractDir(contractDir)
        .changedContracts(ChangedContractsBehaviour.OVERWRITE)
        .publish(PublishType.NEVER);
  }
}
