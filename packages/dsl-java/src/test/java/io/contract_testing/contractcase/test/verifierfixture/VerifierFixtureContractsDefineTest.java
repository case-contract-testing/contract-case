package io.contract_testing.contractcase.test.verifierfixture;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractToWrite;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallFunction;
import io.contract_testing.contractcase.dsl.interactions.functions.WillReceiveFunctionCall;
import io.contract_testing.contractcase.dsl.interactions.http.WillSendHttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpResponse;
import io.contract_testing.contractcase.dsl.states.InState;
import io.contract_testing.contractcase.test.httpclient.implementation.YourApiClient;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Writes the small fixture contracts in <code>verifier-fixture-contracts/</code>, which the
 * verifier feature tests (CORE-FILE-08, CORE-FILE-09, FN-IV-02, CORE-RPT-02 and CORE-RPT-04) verify.
 * <p>
 * These fixtures are kept separate from the main function contracts, so that those can change
 * without breaking the verifier feature tests. The directory holds one function caller contract
 * (FN-CD-01 and FN-CD-02), a second function caller contract for the same provider with a different
 * consumer (FN-CD-01 only), and one function implementer contract (FN-ID-01 and FN-ID-02). Only the main
 * contract files are written, so each contract appears in the directory exactly once.
 * <p>
 * It also writes the contracts in <code>single-case-contracts/</code>, which each have the one
 * interaction that one spec case verifies.
 * <p>
 * To regenerate the fixtures after changing an interaction here, run this test once with the
 * environment variable <code>CASE_changedContracts=OVERWRITE</code>, and commit the result.
 */
public class VerifierFixtureContractsDefineTest {

  public static final String CONTRACT_DIR = "verifier-fixture-contracts";

  /**
   * Each of these directories has one contract, for the spec case that the directory is named
   * after. That case verifies the whole contract.
   */
  public static final String FN_IV_03_CONTRACT_DIR = "single-case-contracts/FN-IV-03";
  public static final String HTTP_SV_02_CONTRACT_DIR = "single-case-contracts/HTTP-SV-02";

  public static final String FC_CONSUMER = "function caller";
  public static final String FC_PROVIDER = "function execution";

  /**
   * A second consumer of the function caller fixture's provider, so that filtering by consumer
   * name can be tested
   */
  public static final String OTHER_FC_CONSUMER = "other function caller";

  public static final String FI_CONSUMER = "function execution";
  public static final String FI_PROVIDER = "function definer";

  public static final String HTTP_CLIENT_CONSUMER = "http response consumer";
  public static final String HTTP_CLIENT_PROVIDER = "http response provider";

  /**
   * The number of interactions in the function caller fixture contract
   */
  public static final int FC_INTERACTION_COUNT = 2;

  private static final ObjectMapper mapper = new ObjectMapper();

  private static final Map<String, String> ADVICE = Map.of(
      "OVERWRITE_CONTRACTS_NEEDED",
      "Please re-run this test with the environment variable CASE_changedContracts=OVERWRITE");

  @Nested
  class FunctionCallerFixture {

    private static ContractDefiner contract;

    @BeforeAll
    static void before() {
      contract = new ContractDefiner(
          ContractCaseConfigBuilder.aContractCaseConfig()
              .consumerName(FC_CONSUMER)
              .providerName(FC_PROVIDER)
              .contractDir(CONTRACT_DIR)
              .contractsToWrite(List.of(ContractToWrite.MAIN))
              .publish(PublishType.NEVER)
              .adviceOverrides(ADVICE)
              .build());
    }

    @AfterAll
    static void after() {
      contract.endRecord();
    }

    @Test
    @DisplayName("[FIX-01] function with no arguments")
    public void zeroArgs() {
      contract.runInteraction(
          new InteractionDefinition<>(
              List.of(),
              WillCallFunction.builder()
                  .functionName("zeroArgs")
                  .arguments(List.of())
                  .returnValue(null)
                  .build()),
          IndividualSuccessTestConfigBuilder.<String>builder()
              .withTrigger((setupInfo) -> parse(
                  setupInfo.getFunction(setupInfo.getMockSetup("functionHandle"))
                      .apply(List.of())))
              .withTestResponse((result, setupInfo) -> assertThat(result).isNull()));
    }

    @Test
    @DisplayName("[FIX-01] function with literal arguments")
    public void concatenate() {
      contract.runInteraction(
          new InteractionDefinition<>(
              List.of(),
              WillCallFunction.builder()
                  .functionName("concatenate")
                  .arguments(List.of("example", 2))
                  .returnValue("example2")
                  .build()),
          IndividualSuccessTestConfigBuilder.<String>builder()
              .withTrigger((setupInfo) -> parse(
                  setupInfo.getFunction(setupInfo.getMockSetup("functionHandle"))
                      .apply(List.of("\"example\"", "2"))))
              .withTestResponse((result, setupInfo) -> assertThat(result).isEqualTo("example2")));
    }
  }

  @Nested
  class OtherFunctionCallerFixture {

    private static ContractDefiner contract;

    @BeforeAll
    static void before() {
      contract = new ContractDefiner(
          ContractCaseConfigBuilder.aContractCaseConfig()
              .consumerName(OTHER_FC_CONSUMER)
              .providerName(FC_PROVIDER)
              .contractDir(CONTRACT_DIR)
              .contractsToWrite(List.of(ContractToWrite.MAIN))
              .publish(PublishType.NEVER)
              .adviceOverrides(ADVICE)
              .build());
    }

    @AfterAll
    static void after() {
      contract.endRecord();
    }

    @Test
    @DisplayName("[FIX-02] function with no arguments, from another consumer")
    public void zeroArgs() {
      contract.runInteraction(
          new InteractionDefinition<>(
              List.of(),
              WillCallFunction.builder()
                  .functionName("zeroArgs")
                  .arguments(List.of())
                  .returnValue(null)
                  .build()),
          IndividualSuccessTestConfigBuilder.<String>builder()
              .withTrigger((setupInfo) -> parse(
                  setupInfo.getFunction(setupInfo.getMockSetup("functionHandle"))
                      .apply(List.of())))
              .withTestResponse((result, setupInfo) -> assertThat(result).isNull()));
    }
  }

  @Nested
  class FunctionImplementerFixture {

    private static ContractDefiner contract;

    @BeforeAll
    static void before() {
      contract = new ContractDefiner(
          ContractCaseConfigBuilder.aContractCaseConfig()
              .consumerName(FI_CONSUMER)
              .providerName(FI_PROVIDER)
              .contractDir(CONTRACT_DIR)
              .contractsToWrite(List.of(ContractToWrite.MAIN))
              .publish(PublishType.NEVER)
              .adviceOverrides(ADVICE)
              .build());
    }

    @AfterAll
    static void after() {
      contract.endRecord();
    }

    @Test
    @DisplayName("[FIX-03] function with no arguments, as the implementer")
    public void noArgFunction() {
      contract.registerFunction("NO ARG FUNCTION", () -> null);
      contract.runInteraction(new InteractionDefinition<>(
          List.of(),
          WillReceiveFunctionCall.builder()
              .functionName("NO ARG FUNCTION")
              .arguments(List.of())
              .returnValue(null)
              .build()));
    }

    @Test
    @DisplayName("[FIX-03] function with literal arguments, as the implementer")
    public void hasArgsFunction() {
      contract.registerFunction("HAS ARGS FUNCTION", (String s, String n) -> {
        try {
          return mapper.writeValueAsString(
              mapper.readValue(s, String.class) + mapper.readValue(n, Integer.class));
        } catch (JsonProcessingException e) {
          throw new RuntimeException("Unable to parse arguments", e);
        }
      });
      contract.runInteraction(new InteractionDefinition<>(
          List.of(),
          WillReceiveFunctionCall.builder()
              .functionName("HAS ARGS FUNCTION")
              .arguments(List.of("example", 2))
              .returnValue("example2")
              .build()));
    }
  }

  @Nested
  class FnIv03Fixture {

    private static ContractDefiner contract;

    @BeforeAll
    static void before() {
      contract = new ContractDefiner(
          ContractCaseConfigBuilder.aContractCaseConfig()
              .consumerName(FC_CONSUMER)
              .providerName(FC_PROVIDER)
              .contractDir(FN_IV_03_CONTRACT_DIR)
              .contractsToWrite(List.of(ContractToWrite.MAIN))
              .publish(PublishType.NEVER)
              .adviceOverrides(ADVICE)
              .build());
    }

    @AfterAll
    static void after() {
      contract.endRecord();
    }

    @Test
    @DisplayName("[FIX-04] function with states, alone in its contract")
    public void keyValueStore() {
      // FN-CD-06
      contract.runInteraction(
          new InteractionDefinition<>(
              List.of(
                  new InState("The map is not null"),
                  new InState("The key 'foo' is set to 'bar'")),
              WillCallFunction.builder()
                  .functionName("keyValueStore")
                  .arguments(List.of("foo"))
                  .returnValue("bar")
                  .build()),
          IndividualSuccessTestConfigBuilder.<String>builder()
              .withTrigger((setupInfo) -> parse(
                  setupInfo.getFunction(setupInfo.getMockSetup("functionHandle"))
                      .apply(List.of("\"foo\""))))
              .withTestResponse((result, setupInfo) -> assertThat(result).isEqualTo("bar")));
    }
  }

  @Nested
  class HttpSv02Fixture {

    private static ContractDefiner contract;

    @BeforeAll
    static void before() {
      contract = new ContractDefiner(
          ContractCaseConfigBuilder.aContractCaseConfig()
              .consumerName(HTTP_CLIENT_CONSUMER)
              .providerName(HTTP_CLIENT_PROVIDER)
              .contractDir(HTTP_SV_02_CONTRACT_DIR)
              .contractsToWrite(List.of(ContractToWrite.MAIN))
              .publish(PublishType.NEVER)
              .adviceOverrides(ADVICE)
              .build());
    }

    @AfterAll
    static void after() {
      contract.endRecord();
    }

    @Test
    @DisplayName("[FIX-05] request with two states, alone in its contract")
    public void healthNotModified() {
      // HTTP-CD-03
      contract.runInteraction(
          new InteractionDefinition<>(
              List.of(
                  new InState("Server is up"),
                  new InState("With an active etag of abc123")),
              WillSendHttpRequest.builder()
                  .request(HttpRequest.builder()
                      .method("GET")
                      .path("/health")
                      .headers(Map.of(
                          "accept", "application/json",
                          "if-none-match", "\"abc123\""))
                      .build())
                  .response(HttpResponse.builder().status(304).build())
                  .build()),
          IndividualSuccessTestConfigBuilder.<String>builder()
              .withTrigger((setupInfo) -> {
                try {
                  return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
                      .getHealthIfNoneMatch("\"abc123\"");
                } catch (IOException e) {
                  throw new RuntimeException(e);
                }
              })
              .withTestResponse(
                  (result, setupInfo) -> assertThat(result).isEqualTo("not-modified")));
    }
  }

  private static String parse(String json) {
    try {
      return mapper.readValue(json, String.class);
    } catch (JsonProcessingException e) {
      throw new RuntimeException(e);
    }
  }
}
