package io.contract_testing.contractcase.internal;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.configuration.TestErrorResponseFunction;
import io.contract_testing.contractcase.internal.edge.ConnectorFailure;
import io.contract_testing.contractcase.internal.edge.ConnectorFailureKindConstants;
import io.contract_testing.contractcase.internal.edge.ConnectorSetupInfo;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class BoundaryTriggerMapperTest {

  private static final ConnectorSetupInfo SETUP =
      new ConnectorSetupInfo(Map.of(), Map.of(), Map.of());

  private static void assertUnexpectedSuccess(Object triggerResult, String renderedResult) {
    var testErrorResponseCalled = new AtomicBoolean(false);
    TestErrorResponseFunction testErrorResponse =
        (e, setup) -> testErrorResponseCalled.set(true);

    var result = BoundaryTriggerMapper.map(setup -> triggerResult, testErrorResponse)
        .trigger(SETUP);

    assertThat(testErrorResponseCalled).isFalse();
    assertThat(result).isInstanceOfSatisfying(ConnectorFailure.class, failure -> {
      assertThat(failure.getKind()).isEqualTo(ConnectorFailureKindConstants.CASE_TRIGGER_ERROR);
      assertThat(failure.getMessage()).isEqualTo(
          "Expected the trigger to throw an exception, but it returned successfully. Result toString() was: "
              + renderedResult);
      assertThat(failure.getErrorCode()).isEqualTo("UNDOCUMENTED");
      assertThat(failure.getUserFacingStackTrace()).isEmpty();
    });
  }

  @Test
  void failingTriggerThatSucceedsIsATriggerFailure() {
    assertUnexpectedSuccess("some result", "some result");
  }

  @Test
  void failingTriggerThatReturnsNullIsATriggerFailure() {
    assertUnexpectedSuccess(null, "null");
  }
}
