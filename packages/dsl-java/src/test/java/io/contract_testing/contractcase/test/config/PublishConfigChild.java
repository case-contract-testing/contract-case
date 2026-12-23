package io.contract_testing.contractcase.test.config;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;

/**
 * Run by {@link PublishConfigTest} in a separate JVM, so that it can control the environment
 * variables that the ContractCase connector sees.
 * <p>
 * Defines one FN-CD-01 interaction with <code>publish: 'ALWAYS'</code>, and no broker configuration,
 * then calls <code>endRecord()</code>. It prints the outcome on lines starting with
 * {@link #RESULT_PREFIX}.
 * <p>
 * Arguments: the contract directory to write to.
 */
public final class PublishConfigChild {

  static final String RESULT_PREFIX = "PUBLISH_CONFIG_CHILD_RESULT ";

  private PublishConfigChild() {
  }

  public static void main(String[] args) {
    var contract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("Java Publish Config Consumer")
            .providerName("Java Publish Config Provider")
            .contractDir(args[0])
            .changedContracts(ChangedContractsBehaviour.OVERWRITE)
            .publish(PublishType.ALWAYS)
            .logLevel(LogLevel.NONE)
            .printResults(false)
            .build());
    ConfigTestInteractions.runZeroArgs(contract);
    try {
      contract.endRecord();
      System.out.println(RESULT_PREFIX + "outcome=success");
    } catch (ContractCaseConfigurationError e) {
      System.out.println(RESULT_PREFIX + "outcome=configurationError");
      System.out.println(RESULT_PREFIX + "code=" + e.getErrorCode());
      System.out.println(RESULT_PREFIX + "message=" + oneLine(e.getMessage()));
    } catch (RuntimeException e) {
      System.out.println(RESULT_PREFIX + "outcome=" + e.getClass().getSimpleName());
      System.out.println(RESULT_PREFIX + "message=" + oneLine(e.getMessage()));
    }
    System.exit(0);
  }

  private static String oneLine(String message) {
    return message == null ? "" : message.replaceAll("\\s+", " ");
  }
}
