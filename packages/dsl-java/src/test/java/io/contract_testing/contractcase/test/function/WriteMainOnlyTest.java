package io.contract_testing.contractcase.test.function;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.NullNode;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractToWrite;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallFunction;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class WriteMainOnlyTest {

  private static ContractDefiner contract;

  @BeforeAll
  static void before() {
    contract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("Write Main Only")
            .providerName("No Provider")
            .publish(PublishType.NEVER)
            // .changedContracts(ChangedContractsBehaviour.OVERWRITE)
            .contractsToWrite(List.of(ContractToWrite.MAIN))
            .adviceOverrides(Map.of(
                "OVERWRITE_CONTRACTS_NEEDED",
                "Please re-run this test, but:\nFirst uncomment the changedContracts line in this unit test"))
            .build());
  }

  @AfterAll
  static void after() {
    // [CFG-04] contractsToWrite: ['main'] writes exactly one contract
    var result = contract.endRecord();
    assertThat(result.contractPaths()).hasSize(1);
    assertThat(result.contractPaths().get(0)).endsWith("-main.case.json");
  }

  @Test
  @DisplayName("[CFG-04] contractsToWrite: ['main']")
  public void testZeroArgs() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .arguments(List.of())
                // The builder rejects a Java null, so use a JSON null literal
                .returnValue(NullNode.getInstance())
                .functionName("zeroArgs")
                .build()
        ),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(setupInfo.getFunction(setupInfo.getMockSetup(
                    "functionHandle"))
                .apply(List.of())))
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isNull();
            })
    );
  }

  private String parse(String json) {
    try {
      return new ObjectMapper().readValue(json, String.class);
    } catch (JsonProcessingException e) {
      throw new RuntimeException(e);
    }
  }

}
