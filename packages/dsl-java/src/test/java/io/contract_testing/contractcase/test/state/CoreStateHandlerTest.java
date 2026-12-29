package io.contract_testing.contractcase.test.state;

import static io.contract_testing.contractcase.test.state.RecordedCalls.INTERACTION;
import static io.contract_testing.contractcase.test.state.RecordedCalls.setup;
import static io.contract_testing.contractcase.test.state.RecordedCalls.teardown;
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
import io.contract_testing.contractcase.configuration.IndividualFailedTestConfig.IndividualFailedTestConfigBuilder;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.SetupFunctionWithoutVariables;
import io.contract_testing.contractcase.configuration.StateHandler;
import io.contract_testing.contractcase.dsl.DslState;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallFunction;
import io.contract_testing.contractcase.dsl.interactions.functions.WillReceiveFunctionCall;
import io.contract_testing.contractcase.dsl.matchers.convenience.StateVariable;
import io.contract_testing.contractcase.dsl.states.InState;
import io.contract_testing.contractcase.dsl.states.InStateWithVariables;
import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Every way of setting a state handler (CORE-STATE). Each test asserts on the calls that the
 * recording state handler saw, and writes any contract to a temporary directory.
 */
@DisplayName("CORE-STATE: state handlers")
public class CoreStateHandlerTest {

  private static final String CONSUMER = "State Handler Consumer";
  private static final String PROVIDER = "State Handler Provider";

  private static final String VALUE_IS_1 = "The value is 1";
  private static final String VALUE_EXISTS = "A value exists";

  private static final DslState VALUE_EXISTS_STATE = new InStateWithVariables(
      VALUE_EXISTS,
      Map.of("value", "default"));

  private static final Map<String, Object> VARIABLES_FROM_HANDLER = Map.of("value", "from-handler");

  /**
   * The variable value above, in the JSON encoding that functions receive
   */
  private static final String VALUE_FROM_HANDLER_JSON = "\"from-handler\"";

  @TempDir
  Path contractDir;

  private final RecordedCalls calls = new RecordedCalls();

  // What a handler looks like

  @Test
  @DisplayName("[CORE-STATE-01] setup only")
  void setupOnly() {
    runImplementer(
        baseConfig().stateHandler(VALUE_IS_1, calls.setupOnly(VALUE_IS_1)),
        new InState(VALUE_IS_1));

    assertThat(calls.list()).containsExactly(setup(VALUE_IS_1), INTERACTION);
  }

  @Test
  @DisplayName("[CORE-STATE-02] setup that returns variables")
  void setupReturningVariables() {
    var seen = runImplementerWithVariable(calls.setupOnly(VALUE_EXISTS, VARIABLES_FROM_HANDLER));

    assertThat(calls.list()).containsExactly(setup(VALUE_EXISTS), INTERACTION);
    assertThat(seen).isEqualTo(VALUE_FROM_HANDLER_JSON);
  }

  @Test
  @DisplayName("[CORE-STATE-03] setup and teardown")
  void setupAndTeardown() {
    runImplementer(
        baseConfig().stateHandler(VALUE_IS_1, calls.setupAndTeardown(VALUE_IS_1)),
        new InState(VALUE_IS_1));

    assertThat(calls.list())
        .containsExactly(setup(VALUE_IS_1), INTERACTION, teardown(VALUE_IS_1));
  }

  @Test
  @DisplayName("[CORE-STATE-04] setup and teardown, returning variables")
  void setupAndTeardownReturningVariables() {
    var seen = runImplementerWithVariable(
        calls.setupAndTeardown(VALUE_EXISTS, () -> VARIABLES_FROM_HANDLER));

    assertThat(calls.list())
        .containsExactly(setup(VALUE_EXISTS), INTERACTION, teardown(VALUE_EXISTS));
    assertThat(seen).isEqualTo(VALUE_FROM_HANDLER_JSON);
  }

  // Java's StateHandler API only has synchronous functions: a setup that returns nothing, a setup
  // that returns variables, and a teardown. An asynchronous setup in Java is one that waits for
  // work on another thread, so CORE-STATE-05 covers that for both forms of setup.
  // CORE-STATE-03 and CORE-STATE-04 cover both forms when they do no waiting.

  @Test
  @DisplayName("[CORE-STATE-05] setup without variables, that waits for work on another thread")
  void setupThatWaits() {
    runImplementer(
        baseConfig().stateHandler(VALUE_IS_1, calls.setupAndTeardown(VALUE_IS_1, () -> {
          CompletableFuture.runAsync(() -> {
          }).join();
        })),
        new InState(VALUE_IS_1));

    // The fixture records the setup when it ends, not when it starts
    assertThat(calls.list())
        .containsExactly(setup(VALUE_IS_1), INTERACTION, teardown(VALUE_IS_1));
  }

  @Test
  @DisplayName("[CORE-STATE-05] setup with variables, that waits for work on another thread")
  void setupReturningVariablesThatWaits() {
    var seen = runImplementerWithVariable(
        calls.setupAndTeardown(VALUE_EXISTS,
            () -> CompletableFuture.supplyAsync(() -> VARIABLES_FROM_HANDLER).join()));

    assertThat(calls.list())
        .containsExactly(setup(VALUE_EXISTS), INTERACTION, teardown(VALUE_EXISTS));
    assertThat(seen).isEqualTo(VALUE_FROM_HANDLER_JSON);
  }

  // Where a handler can be set

  @Test
  @DisplayName("[CORE-STATE-06] in the definer's config")
  void handlerInDefinerConfig() {
    runImplementer(
        baseConfig().stateHandler(VALUE_IS_1, calls.setupAndTeardown(VALUE_IS_1)),
        IndividualSuccessTestConfigBuilder.builder(),
        new InState(VALUE_IS_1));

    assertThat(calls.list())
        .containsExactly(setup(VALUE_IS_1), INTERACTION, teardown(VALUE_IS_1));
  }

  @Test
  @DisplayName("[CORE-STATE-07] in one interaction's config")
  void handlerInInteractionConfig() {
    runImplementer(
        baseConfig(),
        IndividualSuccessTestConfigBuilder.builder()
            .stateHandler(VALUE_IS_1, calls.setupAndTeardown(VALUE_IS_1)),
        new InState(VALUE_IS_1));

    assertThat(calls.list())
        .containsExactly(setup(VALUE_IS_1), INTERACTION, teardown(VALUE_IS_1));
  }

  // The verifier only calls state handlers when the code under test is the providing side. So the
  // verifier cases use a contract from the caller stand-in, not the implementer stand-in.

  @Test
  @DisplayName("[CORE-STATE-08] in the verifier's constructor")
  void handlerInVerifierConstructor() {
    writeCallerContract();

    verifyCallerContract(
        baseConfig().stateHandler(VALUE_IS_1, calls.setupAndTeardown(VALUE_IS_1)),
        perRunConfig());

    assertThat(calls.list())
        .containsExactly(setup(VALUE_IS_1), INTERACTION, teardown(VALUE_IS_1));
  }

  @Test
  @DisplayName("[CORE-STATE-09] per verification run")
  void handlerPerVerificationRun() {
    writeCallerContract();

    verifyCallerContract(
        baseConfig(),
        perRunConfig().stateHandler(VALUE_IS_1, calls.setupAndTeardown(VALUE_IS_1)));

    assertThat(calls.list())
        .containsExactly(setup(VALUE_IS_1), INTERACTION, teardown(VALUE_IS_1));
  }

  @Test
  @DisplayName("[CORE-STATE-10] an interaction's handler wins over the definer's")
  void interactionHandlerWins() {
    var outer = new RecordedCalls();

    runImplementer(
        baseConfig().stateHandler(VALUE_IS_1, outer.setupAndTeardown(VALUE_IS_1)),
        IndividualSuccessTestConfigBuilder.builder()
            .stateHandler(VALUE_IS_1, calls.setupAndTeardown(VALUE_IS_1)),
        new InState(VALUE_IS_1));

    assertThat(outer.list()).isEmpty();
    assertThat(calls.list())
        .containsExactly(setup(VALUE_IS_1), INTERACTION, teardown(VALUE_IS_1));
  }

  @Test
  @DisplayName("[CORE-STATE-10] a verification run's handler wins over the constructor's")
  void verificationRunHandlerWins() {
    var outer = new RecordedCalls();
    writeCallerContract();

    verifyCallerContract(
        baseConfig().stateHandler(VALUE_IS_1, outer.setupAndTeardown(VALUE_IS_1)),
        perRunConfig().stateHandler(VALUE_IS_1, calls.setupAndTeardown(VALUE_IS_1)));

    assertThat(outer.list()).isEmpty();
    assertThat(calls.list())
        .containsExactly(setup(VALUE_IS_1), INTERACTION, teardown(VALUE_IS_1));
  }

  // How handlers behave together

  @Test
  @DisplayName("[CORE-STATE-11] several states on one interaction")
  void severalStates() {
    runImplementer(
        baseConfig()
            // Not in the order that the interaction lists the states
            .stateHandler("Third", calls.setupAndTeardown("Third"))
            .stateHandler("First", calls.setupAndTeardown("First"))
            .stateHandler("Second", calls.setupAndTeardown("Second")),
        new InState("First"), new InState("Second"), new InState("Third"));

    var recorded = calls.list();
    assertThat(recorded).hasSize(7);
    assertThat(recorded.subList(0, 4))
        .containsExactly(setup("First"), setup("Second"), setup("Third"), INTERACTION);
    // The spec doesn't give an order for the teardowns
    assertThat(recorded.subList(4, 7))
        .containsExactlyInAnyOrder(teardown("First"), teardown("Second"), teardown("Third"));
  }

  // When a handler is wrong

  @Test
  @DisplayName("[CORE-STATE-15] a state with no handler, in a provider-driven definition")
  void missingStateHandler() {
    var config = baseConfig()
        // Don't print logs or results, the failure is expected
        .logLevel(LogLevel.NONE)
        .printResults(false);

    assertConfigurationError(
        () -> runImplementer(config, new InState(VALUE_IS_1)),
        "MISSING_STATE_HANDLER");
    assertThat(calls.list()).doesNotContain(INTERACTION);
  }

  @Test
  @DisplayName("[CORE-STATE-17] a setup that throws")
  void setupThatThrows() {
    var config = baseConfig()
        // Don't print logs or results, the failure is expected
        .logLevel(LogLevel.NONE)
        .printResults(false)
        .stateHandler(VALUE_IS_1, calls.setupAndTeardown(VALUE_IS_1,
            (SetupFunctionWithoutVariables) () -> {
              throw new IllegalStateException("setup broke");
            }));

    assertThatThrownBy(() -> runImplementer(config, new InState(VALUE_IS_1)))
        .isInstanceOf(ContractCaseConfigurationError.class)
        .hasMessageContaining(VALUE_IS_1)
        .hasMessageContaining("setup broke")
        .satisfies((e) -> assertThat(((ContractCaseConfigurationError) e).getErrorCode())
            .isEqualTo("UNDOCUMENTED"));
    assertThat(calls.list()).doesNotContain(INTERACTION);
  }

  @Test
  @DisplayName("[CORE-STATE-18] two handlers for one state")
  void twoHandlersForOneState() {
    var handler = StateHandler.setupFunction(() -> {
    });

    assertConfigurationError(
        () -> ContractCaseConfigBuilder.aContractCaseConfig()
            .stateHandler("The value is 1", handler)
            .stateHandler("The value is 1", handler),
        "INVALID_CONFIG");
    assertConfigurationError(
        () -> IndividualSuccessTestConfigBuilder.<String>builder()
            .stateHandler("The value is 1", handler)
            .stateHandler("The value is 1", handler),
        "INVALID_CONFIG");
    assertConfigurationError(
        () -> IndividualFailedTestConfigBuilder.<String>builder()
            .stateHandler("The value is 1", handler)
            .stateHandler("The value is 1", handler),
        "INVALID_CONFIG");
  }

  private static void assertConfigurationError(ThrowingCallable call, String errorCode) {
    assertThatThrownBy(call)
        .isInstanceOf(ContractCaseConfigurationError.class)
        .satisfies((e) -> assertThat(((ContractCaseConfigurationError) e).getErrorCode())
            .isEqualTo(errorCode));
  }

  private ContractCaseConfigBuilder baseConfig() {
    return ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName(CONSUMER)
        .providerName(PROVIDER)
        .contractDir(contractDir.toString())
        // Only the main file, because the verifier reads every file in the directory, and
        // would run each interaction in the main and hash files
        .contractsToWrite(List.of(ContractToWrite.MAIN))
        .changedContracts(ChangedContractsBehaviour.OVERWRITE)
        .publish(PublishType.NEVER);
  }

  private static ContractCaseConfigBuilder perRunConfig() {
    return ContractCaseConfigBuilder.aContractCaseConfig().throwOnFail(true);
  }

  private void runImplementer(ContractCaseConfigBuilder definerConfig, DslState... states) {
    runImplementer(definerConfig, IndividualSuccessTestConfigBuilder.builder(), states);
  }

  /**
   * Defines the implementer stand-in with the given states. The function records
   * <code>interaction</code>.
   */
  private void runImplementer(ContractCaseConfigBuilder definerConfig,
      IndividualSuccessTestConfigBuilder<Object> interactionConfig, DslState... states) {
    var contract = new ContractDefiner(definerConfig.build());
    contract.registerFunction("noArgFunction", () -> {
      calls.interaction();
      return null;
    });
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(states),
            WillReceiveFunctionCall.builder()
                .functionName("noArgFunction")
                .arguments(List.of())
                // The builder rejects a Java null, so use a JSON null literal
                .returnValue(NullNode.getInstance())
                .build()),
        interactionConfig);
    contract.endRecord();
  }

  /**
   * Defines an implementer stand-in that takes the state variable <code>value</code> as its
   * argument, and expects it back as the return value.
   *
   * @return the JSON argument that the function received
   */
  private String runImplementerWithVariable(StateHandler handler) {
    var seen = new AtomicReference<String>();
    var contract = new ContractDefiner(
        baseConfig().stateHandler(VALUE_EXISTS, handler).build());
    contract.registerFunction("echo", (String value) -> {
      calls.interaction();
      seen.set(value);
      return value;
    });
    contract.runInteraction(new InteractionDefinition<>(
        List.of(VALUE_EXISTS_STATE),
        WillReceiveFunctionCall.builder()
            .functionName("echo")
            .arguments(List.of(new StateVariable("value")))
            .returnValue(new StateVariable("value"))
            .build()));
    contract.endRecord();
    return seen.get();
  }

  /**
   * Writes a contract that holds one caller stand-in, with the state {@link #VALUE_IS_1}
   */
  private void writeCallerContract() {
    var contract = new ContractDefiner(baseConfig().build());
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(new InState(VALUE_IS_1)),
            WillCallFunction.builder()
                .functionName("zeroArgs")
                .arguments(List.of())
                // The builder rejects a Java null, so use a JSON null literal
                .returnValue(NullNode.getInstance())
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> setupInfo
                .getFunction(setupInfo.getMockSetup("functionHandle"))
                .apply(List.of()))
            .withTestResponse((result, setupInfo) -> assertThat(result).isEqualTo("null")));
    contract.endRecord();
  }

  private void verifyCallerContract(ContractCaseConfigBuilder constructorConfig,
      ContractCaseConfigBuilder runConfig) {
    try (var verifier = new ContractVerifier(constructorConfig.build())) {
      verifier.registerFunction("zeroArgs", () -> {
        calls.interaction();
        return null;
      });
      var contracts = verifier.prepareVerifications(runConfig.build());
      assertThat(contracts).hasSize(1);
      assertThat(contracts.get(0).testHandles()).hasSize(1);
      verifier.runPreparedTest(contracts.get(0).testHandles().get(0));
      assertThat(verifier.closePreparedVerification(contracts.get(0)).compatibility())
          .isEqualTo(Compatibility.COMPATIBLE);
    }
  }
}
