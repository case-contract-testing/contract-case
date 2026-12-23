package io.contract_testing.contractcase.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.contract_testing.contractcase.exceptions.ContractCaseConfigurationError;
import io.contract_testing.contractcase.internal.edge.ConnectorSetupInfo;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class InteractionSetupTest {

  /**
   * These cases are documented in the javadoc of
   * {@link InteractionSetup#getStringStateVariable(String)}
   */
  @Nested
  class GetStringStateVariable {

    private static InteractionSetup setupWithVariable(String json) {
      return InteractionSetup.from(
          new ConnectorSetupInfo(Map.of("someVariable", json), Map.of(), Map.of()));
    }

    @Test
    void returnsStringsUnchanged() {
      assertThat(setupWithVariable("\"x\"").getStringStateVariable("someVariable"))
          .isEqualTo("x");
    }

    @Test
    void convertsNumbersToStrings() {
      assertThat(setupWithVariable("123").getStringStateVariable("someVariable"))
          .isEqualTo("123");
    }

    @Test
    void convertsBooleansToStrings() {
      assertThat(setupWithVariable("true").getStringStateVariable("someVariable"))
          .isEqualTo("true");
    }

    @Test
    void returnsNullForNull() {
      assertThat(setupWithVariable("null").getStringStateVariable("someVariable")).isNull();
    }

    @Test
    void throwsForObjects() {
      final var setup = setupWithVariable("{\"a\":1}");

      assertThatThrownBy(() -> setup.getStringStateVariable("someVariable"))
          .isInstanceOf(ContractCaseConfigurationError.class)
          .hasMessageContaining("someVariable");
    }

    @Test
    void throwsForArrays() {
      final var setup = setupWithVariable("[\"a\"]");

      assertThatThrownBy(() -> setup.getStringStateVariable("someVariable"))
          .isInstanceOf(ContractCaseConfigurationError.class)
          .hasMessageContaining("someVariable");
    }

    @Test
    void throwsForMissingVariables() {
      final var setup = setupWithVariable("\"x\"");

      assertThatThrownBy(() -> setup.getStringStateVariable("notDefined"))
          .isInstanceOf(ContractCaseConfigurationError.class)
          .hasMessageContaining("notDefined");
    }
  }
}
