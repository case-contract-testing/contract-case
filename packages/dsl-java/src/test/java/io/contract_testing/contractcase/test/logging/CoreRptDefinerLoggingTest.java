package io.contract_testing.contractcase.test.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.functions.WillCallFunction;
import io.contract_testing.contractcase.exceptions.ContractCaseExpectationsNotMet;
import io.contract_testing.contractcase.logs.PrintableTestTitle;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests that the definer sends its logs and results to a custom {@link
 * io.contract_testing.contractcase.logs.LogPrinter}, and that <code>logLevel</code> and
 * <code>printResults</code> control what it gets.
 */
@DisplayName("CORE-RPT: logging and results (definer)")
public class CoreRptDefinerLoggingTest {

  private static final ObjectMapper mapper = new ObjectMapper();

  @TempDir
  Path contractDir;

  private RecordingLogPrinter printer;

  @BeforeEach
  void setUp() {
    printer = new RecordingLogPrinter();
  }

  private ContractDefiner definer(LogLevel logLevel, boolean printResults) {
    return new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("Java Logging Consumer")
            .providerName("Java Logging Provider")
            .contractDir(contractDir.toString())
            .changedContracts(ChangedContractsBehaviour.OVERWRITE)
            .publish(PublishType.NEVER)
            .logLevel(logLevel)
            .printResults(printResults)
            .build(),
        printer);
  }

  /**
   * The caller stand-in (FN-CD-01), with a test response that expects the given result
   */
  private static void runCallerStandIn(ContractDefiner contract, String expectedResult) {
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
            .withTestResponse((result, setupInfo) -> assertThat(result).isEqualTo(
                expectedResult)));
  }

  private static void runPassingInteraction(ContractDefiner contract) {
    runCallerStandIn(contract, null);
  }

  /**
   * A test response that fails an assertion, like CORE-RPT-09
   */
  private static void runFailingInteraction(ContractDefiner contract) {
    assertThatThrownBy(() -> runCallerStandIn(contract, "This is meant to fail"))
        .isInstanceOf(ContractCaseExpectationsNotMet.class);
  }

  @Nested
  class LogLevelSetting {

    @Test
    @DisplayName("[CORE-RPT-01] logLevel 'debug' sends debug logs to the printer")
    void debugLogsReachThePrinter() {
      var contract = definer(LogLevel.DEBUG, false);
      runPassingInteraction(contract);
      contract.endRecord();

      printer.awaitUntil("a debug log", () -> printer.logLevels().contains("debug"));
    }

    @Test
    @DisplayName("[CORE-RPT-01] logLevel 'none' sends no logs to the printer")
    void noLogsReachThePrinter() {
      var contract = definer(LogLevel.NONE, false);
      runPassingInteraction(contract);
      contract.endRecord();

      printer.settle();
      assertThat(printer.logs()).isEmpty();
    }
  }

  @Nested
  class PrintResultsSetting {

    @Test
    @DisplayName("[CORE-RPT-03] printResults true prints a success test title for a pass")
    void printsTitleForPass() {
      runPassingInteraction(definer(LogLevel.NONE, true));

      printer.awaitUntil("a test title", () -> !printer.testTitles().isEmpty());
      printer.settle();
      assertThat(printer.testTitles()).extracting(PrintableTestTitle::getKind)
          .containsExactly("success");
      assertThat(printer.messageErrors()).isEmpty();
      assertThat(printer.matchErrors()).isEmpty();
    }

    @Test
    @DisplayName("[CORE-RPT-03] printResults true prints a message error for a failing testResponse")
    void printsMessageErrorForFailure() {
      runFailingInteraction(definer(LogLevel.NONE, true));

      printer.awaitUntil("a message error", () -> !printer.messageErrors().isEmpty());
      printer.settle();
      assertThat(printer.messageErrors()).hasSize(1);
      assertThat(printer.matchErrors()).isEmpty();
    }

    @Test
    @DisplayName("[CORE-RPT-03] printResults false prints no test titles or errors for a pass")
    void printsNothingForPass() {
      runPassingInteraction(definer(LogLevel.NONE, false));

      printer.settle();
      printer.assertNoResultsPrinted();
    }

    @Test
    @DisplayName("[CORE-RPT-03] printResults false prints no test titles or errors for a failing testResponse")
    void printsNothingForFailure() {
      runFailingInteraction(definer(LogLevel.NONE, false));

      printer.settle();
      printer.assertNoResultsPrinted();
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
