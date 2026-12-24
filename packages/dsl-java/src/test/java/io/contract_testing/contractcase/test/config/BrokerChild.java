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
 *   <li><code>define &lt;brokerUrl&gt; &lt;contractDir&gt; token|basic [autoVersionFrom]</code></li>
 *   <li><code>verify &lt;brokerUrl&gt; &lt;publish&gt;</code></li>
 * </ul>
 */
public final class BrokerChild {

  static final String VERIFIED_PREFIX = "BROKER_CHILD_VERIFIED ";

  static final String CONSUMER_NAME = "publishing consumer";
  static final String PROVIDER_NAME = "publishing provider";

  static final String TOKEN = "made-up-token-from-config";
  static final String USERNAME = "some-user";
  static final String PASSWORD = "some:password";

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
        .consumerName(CONSUMER_NAME)
        .providerName(PROVIDER_NAME)
        .contractDir(args[2])
        .changedContracts(ChangedContractsBehaviour.OVERWRITE)
        .printResults(false)
        .publish(PublishType.ALWAYS)
        .brokerBaseUrl(args[1]);
    if (args[3].equals("basic")) {
      config.brokerBasicAuth(new BrokerBasicAuthCredentials(USERNAME, PASSWORD));
    } else {
      config.brokerCiAccessToken(TOKEN);
    }
    if (args.length > 4) {
      config.autoVersionFrom(AutoVersionFrom.valueOf(args[4]));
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
            .brokerCiAccessToken(TOKEN)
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

      var contracts = verifier.prepareVerifications(
          ContractCaseConfigBuilder.aContractCaseConfig().build());
      for (var contract : contracts) {
        contract.testHandles().forEach(verifier::runPreparedTest);
        var result = verifier.closePreparedVerification(contract);
        System.out.println(VERIFIED_PREFIX + result.description().consumerName()
            + "|" + contract.testHandles().size() + "|" + result.compatibility());
      }
    }
  }
}
