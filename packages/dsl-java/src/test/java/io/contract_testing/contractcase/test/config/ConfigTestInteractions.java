package io.contract_testing.contractcase.test.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.NullNode;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallFunction;
import java.util.List;

/**
 * The FC-01 and FC-02 interactions, for the configuration tests to define.
 */
final class ConfigTestInteractions {

  private static final ObjectMapper mapper = new ObjectMapper();

  private ConfigTestInteractions() {
  }

  /**
   * FC-01: <code>zeroArgs</code>, args <code>[]</code>, returns <code>null</code>
   */
  static void runZeroArgs(ContractDefiner contract) {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("zeroArgs")
                .arguments(List.of())
                // The builder rejects a Java null, so use a JSON null literal
                .returnValue(NullNode.getInstance())
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(
                setupInfo.getFunction(setupInfo.getMockSetup("functionHandle"))
                    .apply(List.of())))
            .withTestResponse((result, setupInfo) -> assertThat(result).isNull()));
  }

  /**
   * FC-02: <code>concatenate</code>, args <code>['example', 2]</code>, returns
   * <code>'example2'</code>
   */
  static void runConcatenate(ContractDefiner contract) {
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

  private static String parse(String json) {
    try {
      return mapper.readValue(json, String.class);
    } catch (JsonProcessingException e) {
      throw new RuntimeException(e);
    }
  }
}
