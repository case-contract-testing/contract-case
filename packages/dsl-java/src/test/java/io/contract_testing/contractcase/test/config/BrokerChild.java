package io.contract_testing.contractcase.test.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.AutoVersionFrom;
import io.contract_testing.contractcase.configuration.BrokerBasicAuthCredentials;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest;

/**
 * Run by {@link BrokerTest} in a separate JVM, so that the test controls the environment variables
 * and the current directory that the ContractCase connector sees.
 * <p>
 * Exits with 0 if everything succeeded. Arguments:
 * <ul>
 *   <li><code>define &lt;brokerUrl&gt; &lt;contractDir&gt; token|basic
 *   &lt;autoVersionFrom&gt;</code></li>
 *   <li><code>verify &lt;brokerUrl&gt; &lt;publish&gt;</code></li>
 * </ul>
 */
public final class BrokerChild {

  static final String VERIFIED_LINE_PREFIX = "BROKER_CHILD_VERIFIED ";

  static final String PUBLISHING_CONSUMER_NAME = "publishing consumer";
  static final String PUBLISHING_PROVIDER_NAME = "publishing provider";

  static final String FAKE_CONFIG_TOKEN = "made-up-token-from-config";
  static final String FAKE_USERNAME = "some-user";
  static final String FAKE_PASSWORD = "some:password";

  private static final ObjectMapper mapper = new ObjectMapper();

  private BrokerChild() {
  }

  public static void main(String[] args) {
    try {
      switch (args[0]) {
        case "define" -> define(args);
        case "verify" -> verify(args[1], PublishType.valueOf(args[2]));
        default -> throw new IllegalArgumentException("Unknown mode: " + args[0]);
      }
    } catch (Throwable e) {
      e.printStackTrace();
      System.exit(1);
    }
    System.exit(0);
  }

  /**
   * Defines the caller stand-in (FN-CD-01) with <code>publish: 'ALWAYS'</code>
   */
  private static void define(String[] args) {
    var config = ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName(PUBLISHING_CONSUMER_NAME)
        .providerName(PUBLISHING_PROVIDER_NAME)
        .contractDir(args[2])
        .changedContracts(ChangedContractsBehaviour.OVERWRITE)
        .printResults(false)
        .publish(PublishType.ALWAYS)
        .brokerBaseUrl(args[1])
        .autoVersionFrom(AutoVersionFrom.valueOf(args[4]));
    if (args[3].equals("basic")) {
      config.brokerBasicAuth(new BrokerBasicAuthCredentials(FAKE_USERNAME, FAKE_PASSWORD));
    } else {
      config.brokerCiAccessToken(FAKE_CONFIG_TOKEN);
    }
    var contract = new ContractDefiner(config.build());
    ConfigTestInteractions.runZeroArgs(contract);
    contract.endRecord();
  }

  /**
   * FN-IV-01, against the fixture contract, with no <code>contractDir</code>
   */
  private static void verify(String brokerUrl, PublishType publish) {
    try (var verifier = new ContractVerifier(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .providerName(VerifierFixtureContractsDefineTest.FC_PROVIDER)
            .throwOnFail(true)
            .printResults(false)
            .publish(publish)
            .brokerBaseUrl(brokerUrl)
            .brokerCiAccessToken(FAKE_CONFIG_TOKEN)
            .build())) {
      verifier.registerFunction("zeroArgs", () -> null);
      verifier.registerFunction("concatenate", (String s, String n) -> {
        try {
          return mapper.writeValueAsString(
              mapper.readValue(s, String.class) + mapper.readValue(n, Integer.class));
        } catch (JsonProcessingException e) {
          throw new RuntimeException("Unable to parse arguments", e);
        }
      });

      var preparedVerifications = verifier.prepareVerifications(
          ContractCaseConfigBuilder.aContractCaseConfig().build());
      for (var preparedVerification : preparedVerifications) {
        preparedVerification.testHandles().forEach(verifier::runPreparedTest);
        var result = verifier.closePreparedVerification(preparedVerification);
        System.out.println(VERIFIED_LINE_PREFIX + result.description().consumerName()
            + "|" + preparedVerification.testHandles().size() + "|" + result.compatibility());
      }
    }
  }
}
