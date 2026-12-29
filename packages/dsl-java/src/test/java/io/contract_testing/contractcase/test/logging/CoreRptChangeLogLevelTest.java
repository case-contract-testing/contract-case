package io.contract_testing.contractcase.test.logging;

import static org.assertj.core.api.Assertions.assertThat;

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
import io.contract_testing.contractcase.dsl.matchers.convenience.ChangeLogLevel;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests that the <code>changeLogLevel</code> matcher changes the log level for the matcher that it
 * wraps, and for nothing else.
 */
@DisplayName("CORE-RPT: the changeLogLevel matcher")
public class CoreRptChangeLogLevelTest {

  private static final ObjectMapper mapper = new ObjectMapper();

  /**
   * Also records the location of each log call
   */
  private static class LocationRecordingLogPrinter extends RecordingLogPrinter {

    private final List<String> locations = new CopyOnWriteArrayList<>();

    @Override
    public void log(@NotNull String level, @NotNull String timestamp, @NotNull String version,
        @NotNull String typeString, @NotNull String location, @NotNull String message,
        @NotNull String additional) {
      locations.add(location);
      super.log(level, timestamp, version, typeString, location, message, additional);
    }
  }

  @TempDir
  Path contractDir;

  private final LocationRecordingLogPrinter printer = new LocationRecordingLogPrinter();

  /**
   * FN-CD-02, with the log level changed for the first argument
   */
  private void defineWithLogLevel(String logLevel) {
    var contract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("change log level consumer")
            .providerName("change log level provider")
            .contractDir(contractDir.toString())
            .changedContracts(ChangedContractsBehaviour.OVERWRITE)
            .publish(PublishType.NEVER)
            .logLevel(LogLevel.NONE)
            .printResults(false)
            .build(),
        printer);
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillCallFunction.builder()
                .functionName("concatenate")
                .arguments(List.of(new ChangeLogLevel(logLevel, "example"), 2))
                .returnValue("example2")
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> parse(
                setupInfo.getFunction(setupInfo.getMockSetup("functionHandle"))
                    .apply(List.of("\"example\"", "2"))))
            .withTestResponse((result, setupInfo) -> assertThat(result).isEqualTo("example2")));
    contract.endRecord();
  }

  @Test
  @DisplayName("[CORE-RPT-05] the printer gets log calls only while that matcher runs")
  void logsOnlyTheWrappedMatcher() {
    // Each matcher only logs at deepMaintainerDebug, see MaintainerLogs.md
    defineWithLogLevel("deepMaintainerDebug");

    printer.awaitUntil("a log", () -> !printer.logs().isEmpty());
    printer.settle();
    // The wrapped matcher is the first argument, so its location is the arguments' location, then
    // [0], then the location that changeLogLevel adds. The arguments' own location can end with
    // :and[0], so we need to look at the ] before the [0] too.
    assertThat(printer.locations).allSatisfy(
        (location) -> assertThat(location).endsWith("][0]:cascadingContext"));
  }

  @Test
  @DisplayName("[CORE-RPT-05] the printer gets no log calls if the level is still 'none'")
  void logsNothingWithoutAChange() {
    defineWithLogLevel("none");

    printer.settle();
    assertThat(printer.logs()).isEmpty();
  }

  private static String parse(String json) {
    try {
      return mapper.readValue(json, String.class);
    } catch (JsonProcessingException e) {
      throw new RuntimeException(e);
    }
  }
}
