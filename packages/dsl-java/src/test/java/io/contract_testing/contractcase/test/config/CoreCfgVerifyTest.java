package io.contract_testing.contractcase.test.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.VerificationResult;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.InvokableFunctions.InvokableFunction1;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.StateHandler;
import io.contract_testing.contractcase.exceptions.ContractCaseExpectationsNotMet;
import io.contract_testing.contractcase.test.function.verification.FunctionCallerFunctions;
import java.util.HashMap;
import java.util.function.Function;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CORE-CFG: configuration and lifecycle (verifier)")
public class CoreCfgVerifyTest {

  static final ObjectMapper mapper = new ObjectMapper();

  private ContractVerifier verifier;


  @BeforeEach
  void setup() {
    verifier = new ContractVerifier(ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("Java Function Caller Example")
        .providerName("Java Function Implementer Example")
        .publish(PublishType.NEVER)
        .printResults(false)
        //      .logLevel(LogLevel.DEEP_MAINTAINER_DEBUG)
        .contractDir("verifiable-contracts")
        .build());
    verifier.registerFunction("NoArgFunction", () -> {
      return null;
    });

    verifier.registerFunction(
        "PageNumbers",
        convertJsonIntegerArg((Integer num) -> num + " pages")
    );

    var mockedStore = new HashMap<String, String>();

    verifier.registerFunction(
        "keyValueStore",
        convertJsonStringArgs((String key) -> mockedStore.get(key))
    );

  }

  @Test
  @DisplayName("[CORE-CFG-04] config in the verifier's constructor")
  public void testConfigInConstructor() {
    var functions = new FunctionCallerFunctions();
    try (var verifierWithAllConfig = new ContractVerifier(
        functions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
            .consumerName("function caller")
            .providerName("function execution")
            //   .logLevel(LogLevel.MAINTAINER_DEBUG)
            .publish(PublishType.NEVER)
            .printResults(true)
            .throwOnFail(true)
            .build())) {
      functions.registerAll(verifierWithAllConfig);

      verifierWithAllConfig.runVerification();
    }
  }

  @Test
  @DisplayName("[CORE-CFG-05] per-run config overrides the constructor config")
  public void testPerRunConfigOverridesConstructorConfig() {
    verifier.close();
    // throwOnFail is false in the constructor
    verifier = new ContractVerifier(ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("Java Function Caller Example")
        .providerName("Java Function Implementer Example")
        .publish(PublishType.NEVER)
        .logLevel(LogLevel.NONE)
        .printResults(false)
        .throwOnFail(false)
        .contractDir("verifiable-contracts")
        .stateHandler("The map is null", StateHandler.setupFunction(() -> {}))
        .stateHandler("The map is not null", StateHandler.setupFunction(() -> {}))
        .stateHandler("The key 'foo' is set to 'bar'", StateHandler.setupFunction(() -> {}))
        .build());
    verifier.registerFunction("NoArgFunction", () -> null);
    verifier.registerFunction(
        "PageNumbers",
        convertJsonIntegerArg((Integer num) -> num + " pages")
    );
    // Wrongly behaving: the state handlers don't set 'foo', so this returns null, not 'bar'
    verifier.registerFunction(
        "keyValueStore",
        convertJsonStringArgs((String key) -> new HashMap<String, String>().get(key))
    );

    try {
      // ... and overridden to true for this run
      assertThrows(ContractCaseExpectationsNotMet.class, () -> verifier.runVerification(
          ContractCaseConfigBuilder.aContractCaseConfig().throwOnFail(true).build()));
    } finally {
      verifier.close();
    }
  }

  @Test
  @DisplayName("[CORE-CFG-08] throwOnFail: false")
  public void testVerifyDoesntThrowAnErrorWithThrowOnFailFalse() {

    try {

      // This contract verification should fail, but we'll ignore it, because
      // throwOnFail is set to false
      var contractHandles = verifier.prepareVerifications(ContractCaseConfigBuilder.aContractCaseConfig()
          // Don't print any logs, otherwise CI logs get polluted with expected failures
          .logLevel(LogLevel.NONE)
          // Don't print results, otherwise CI logs get polluted with expected failures
          .printResults(false).stateHandler(
              "The map is null",
              StateHandler.setupFunction(() -> {
              })
          ).stateHandler("The map is not null", StateHandler.setupFunction(() -> {}))
          .stateHandler("The key 'foo' is set to 'bar'", StateHandler.setupFunction(() -> {}))
          .throwOnFail(false).build());

      assertThat(contractHandles).isNotEmpty();
      for (var contract : contractHandles) {
        contract.testHandles().forEach(verifier::runPreparedTest);
        var result = verifier.closePreparedVerification(contract);
        assertThat(result.consumerSlug()).isEqualTo("java-function-caller-example");
        assertThat(result.providerSlug()).isEqualTo("java-function-implementer-example");
        assertThat(result.description().consumerName()).isEqualTo("Java Function Caller Example");
        assertThat(result.description().providerName()).isEqualTo("Java Function Implementer Example");

        assertThat(result.contractPath()).isNotNull();
        assertThat(result.metadata().get("_case.version")).isNotNull();
        assertThat(result.compatibility()).isEqualTo(VerificationResult.Compatibility.INCOMPATIBLE);
      }
    } finally {
      verifier.close();
    }
  }

  @Test
  @DisplayName("[CORE-CFG-09] prepared verification and its result")
  public void testPreparedVerificationResult() {
    try (var functionCallerVerifier = new ContractVerifier(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("function caller")
            .providerName("function execution")
            .publish(PublishType.NEVER)
            .build())) {
      var functions = new FunctionCallerFunctions();
      functions.registerAll(functionCallerVerifier);

      var contractHandles = functionCallerVerifier.prepareVerifications(
          functions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
              //  .logLevel(LogLevel.MAINTAINER_DEBUG)
              .printResults(true)
              .throwOnFail(true)
              .build());

      assertThat(contractHandles).isNotEmpty();
      for (var contract : contractHandles) {
        contract.testHandles().forEach(functionCallerVerifier::runPreparedTest);
        var result = functionCallerVerifier.closePreparedVerification(contract);
        assertThat(result.consumerSlug()).isEqualTo("function-caller");
        assertThat(result.providerSlug()).isEqualTo("function-execution");
        assertThat(result.description().consumerName()).isEqualTo("function caller");
        assertThat(result.description().providerName())
            .isEqualTo("function execution");

        assertThat(result.contractPath()).isNotNull();
        assertThat(result.metadata().get("_case.version")).isNotNull();
        assertThat(result.compatibility()).isEqualTo(VerificationResult.Compatibility.COMPATIBLE);
      }
    }
  }

  private static @NotNull <R> InvokableFunction1<?> convertJsonIntegerArg(Function<Integer, R> functionUnderTest) {
    return (String a) -> {
      try {
        var arg1 = mapper.readValue(a, Integer.class);
        return (mapper.writeValueAsString(functionUnderTest.apply(arg1)));
      } catch (JsonProcessingException e) {
        throw new RuntimeException("Unable to parse argument");
      }
    };
  }

  @NotNull
  private static <R> InvokableFunction1<?> convertJsonStringArgs(Function<String, R> functionUnderTest) {
    return (String a) -> {
      try {
        var arg1 = mapper.readValue(a, String.class);
        return (mapper.writeValueAsString(functionUnderTest.apply(arg1)));
      } catch (JsonProcessingException e) {
        throw new RuntimeException("Unable to parse argument");
      }
    };
  }


}
