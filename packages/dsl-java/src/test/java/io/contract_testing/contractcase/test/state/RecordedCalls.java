package io.contract_testing.contractcase.test.state;

import io.contract_testing.contractcase.configuration.SetupFunction;
import io.contract_testing.contractcase.configuration.SetupFunctionWithoutVariables;
import io.contract_testing.contractcase.configuration.StateHandler;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The spec's recording state handler. It makes state handlers that record their calls, in order,
 * as <code>setup:&lt;state name&gt;</code> and <code>teardown:&lt;state name&gt;</code>. The
 * trigger, registered function or server under test calls {@link #interaction()} to add
 * <code>interaction</code> to the same list.
 * <p>
 * This is thread safe, because ContractCase calls handlers and functions on its own threads.
 */
public final class RecordedCalls {

  public static final String INTERACTION = "interaction";

  private final List<String> calls = new CopyOnWriteArrayList<>();

  public static String setup(String stateName) {
    return "setup:" + stateName;
  }

  public static String teardown(String stateName) {
    return "teardown:" + stateName;
  }

  /**
   * Records that the interaction ran
   */
  public void interaction() {
    calls.add(INTERACTION);
  }

  /**
   * @return the calls so far, in order
   */
  public List<String> list() {
    return List.copyOf(calls);
  }

  /**
   * @return a handler that only has a setup function, which returns nothing
   */
  public StateHandler setupOnly(String stateName) {
    return StateHandler.setupFunction(() -> {
      calls.add(setup(stateName));
    });
  }

  /**
   * @return a handler that only has a setup function, which returns state variables
   */
  public StateHandler setupOnly(String stateName, Map<String, Object> variables) {
    return StateHandler.setupFunction(() -> {
      calls.add(setup(stateName));
      return variables;
    });
  }

  /**
   * @return a handler with a setup that returns nothing, and a teardown
   */
  public StateHandler setupAndTeardown(String stateName) {
    return setupAndTeardown(stateName, () -> {
    });
  }

  /**
   * @param setupWork runs before the setup is recorded, so <code>setup</code> in the list means
   *                  that the setup ended
   * @return a handler with a setup that returns nothing, and a teardown
   */
  public StateHandler setupAndTeardown(String stateName, SetupFunctionWithoutVariables setupWork) {
    return StateHandler.setupAndTeardown(
        () -> {
          setupWork.setup();
          calls.add(setup(stateName));
        },
        () -> {
          calls.add(teardown(stateName));
        });
  }

  /**
   * @param setupWork runs before the setup is recorded, and returns the state variables
   * @return a handler with a setup that returns state variables, and a teardown
   */
  public StateHandler setupAndTeardown(String stateName, SetupFunction setupWork) {
    return StateHandler.setupAndTeardown(
        () -> {
          var variables = setupWork.setup();
          calls.add(setup(stateName));
          return variables;
        },
        () -> {
          calls.add(teardown(stateName));
        });
  }
}
