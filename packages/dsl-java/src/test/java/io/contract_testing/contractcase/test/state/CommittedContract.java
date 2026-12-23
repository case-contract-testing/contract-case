package io.contract_testing.contractcase.test.state;

import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import java.nio.file.Path;

/**
 * A committed contract that the tests in this package and the plugin tests verify. The constants
 * below are the only place that names one, so a renamed contract needs one change here.
 *
 * @param consumerName the consumer name in the contract
 * @param providerName the provider name in the contract
 * @param mainFile     the path to the contract's main file. Verifying a directory would run every
 *                     interaction twice, because it also holds the contract's hash file.
 */
public record CommittedContract(String consumerName, String providerName, Path mainFile) {

  /**
   * Written by the FN-CD cases
   */
  public static final CommittedContract FUNCTION_CALLER = new CommittedContract(
      "function caller", "function execution",
      Path.of("case-contracts", "function-execution",
          "function-caller-main.case.json"));

  /**
   * Written by the HTTP-CD cases
   */
  public static final CommittedContract HTTP_CLIENT = new CommittedContract(
      "http response consumer", "http response provider",
      Path.of("case-contracts", "http-response-provider",
          "http-response-consumer-main.case.json"));

  /**
   * Written by CORE-PLG-01
   */
  public static final CommittedContract PLUGIN_FIXTURE = new CommittedContract(
      "plugin fixture consumer", "plugin fixture provider",
      Path.of("case-contracts", "plugin-fixture-provider",
          "plugin-fixture-consumer-main.case.json"));

  /**
   * @return a verifier config that reads only this contract, and never publishes
   */
  public ContractCaseConfigBuilder verifierConfig() {
    return ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName(consumerName)
        .providerName(providerName)
        .contractFilename(mainFile.toString())
        .publish(PublishType.NEVER);
  }
}
