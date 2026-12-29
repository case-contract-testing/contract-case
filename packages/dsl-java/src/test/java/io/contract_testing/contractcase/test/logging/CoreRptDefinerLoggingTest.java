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
   * FN-CD-02, with the given return value matcher
   */
  private static void runConcatenate(ContractDefiner contract, Object returnValue,
      String expectedResult) {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("concatenate")
                .arguments(List.of("example", 2))
                .returnValue(returnValue)
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(
                setupInfo.getFunction(setupInfo.getMockSetup("functionHandle"))
                    .apply(List.of("\"example\"", "2"))))
            .withTestResponse((result, setupInfo) -> assertThat(result).isEqualTo(
                expectedResult)));
  }

  @Nested
  class LogLevelSetting {

    @Test
    @DisplayName("[CORE-RPT-01] logLevel 'debug' sends debug logs to the printer")
    void debugLogsReachThePrinter() {
      var contract = definer(LogLevel.DEBUG, false);
      runConcatenate(contract, "example2", "example2");
      contract.endRecord();

      printer.awaitUntil("a debug log", () -> printer.logLevels().contains("debug"));
    }

    @Test
    @DisplayName("[CORE-RPT-01] logLevel 'none' sends no logs to the printer")
    void noLogsReachThePrinter() {
      var contract = definer(LogLevel.NONE, false);
      runConcatenate(contract, "example2", "example2");
      contract.endRecord();

      printer.settle();
      assertThat(printer.logs()).isEmpty();
    }
  }

  @Nested
  class PrintResultsSetting {

    @Test
    @DisplayName("[CORE-RPT-03] printResults true prints a test title for a pass, and a match error for a failure")
    void printsResults() {
      var contract = definer(LogLevel.NONE, true);
      // FN-CD-02
      runConcatenate(contract, "example2", "example2");
      printer.awaitUntil("a test title", () -> !printer.testTitles().isEmpty());
      assertThat(printer.testTitles()).allSatisfy(
          (title) -> assertThat(title.getKind()).isEqualTo("success"));
      assertThat(printer.matchErrors()).isEmpty();

      // CORE-RPT-09
      assertThatThrownBy(() -> runConcatenate(contract, "example2", "not the result"))
          .isInstanceOf(ContractCaseExpectationsNotMet.class);
      // A failing testResponse is reported as a message error (not a match error)
      printer.awaitUntil("an error print", () -> !printer.messageErrors().isEmpty());
    }

    @Test
    @DisplayName("[CORE-RPT-03] printResults false prints no test titles or match errors")
    void doesNotPrintResults() {
      var contract = definer(LogLevel.NONE, false);
      // FN-CD-02
      runConcatenate(contract, "example2", "example2");

      // CORE-RPT-09
      assertThatThrownBy(() -> runConcatenate(contract, "example2", "not the result"))
          .isInstanceOf(ContractCaseExpectationsNotMet.class);

      printer.settle();
      assertThat(printer.testTitles()).isEmpty();
      assertThat(printer.matchErrors()).isEmpty();
      assertThat(printer.messageErrors()).isEmpty();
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
