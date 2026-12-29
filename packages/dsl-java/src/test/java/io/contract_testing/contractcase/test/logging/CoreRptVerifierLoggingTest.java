package io.contract_testing.contractcase.test.logging;

import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.CONTRACT_DIR;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_PROVIDER;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.VerificationResult;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests that the verifier sends its logs and results to a custom {@link
 * io.contract_testing.contractcase.logs.LogPrinter}, and that <code>logLevel</code> and
 * <code>printResults</code> control what it gets.
 * <p>
 * This verifies the function caller fixture contract written by
 * {@link VerifierFixtureContractsDefineTest}.
 */
@DisplayName("CORE-RPT: logging and results (verifier)")
public class CoreRptVerifierLoggingTest {

  private static final ObjectMapper mapper = new ObjectMapper();

  private RecordingLogPrinter printer;

  private ContractVerifier verifier;

  @BeforeEach
  void setUp() {
    printer = new RecordingLogPrinter();
  }

  @AfterEach
  void tearDown() {
    if (verifier != null) {
      verifier.close();
    }
  }

  /**
   * Creates the verifier, with the fixture's functions registered.
   *
   * @param concatenateWorks if false, <code>concatenate</code> returns the wrong value, so the
   *                         verification fails
   */
  private void createVerifier(LogLevel logLevel, boolean printResults, boolean concatenateWorks) {
    verifier = new ContractVerifier(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName(FC_CONSUMER)
            .providerName(FC_PROVIDER)
            .contractDir(CONTRACT_DIR)
            .publish(PublishType.NEVER)
            .logLevel(logLevel)
            .printResults(printResults)
            .build(),
        printer);
    verifier.registerFunction("zeroArgs", () -> null);
    verifier.registerFunction("concatenate", (String s, String n) -> {
      try {
        var result = mapper.readValue(s, String.class) + mapper.readValue(n, Integer.class);
        return mapper.writeValueAsString(concatenateWorks ? result : "the wrong value");
      } catch (JsonProcessingException e) {
        throw new RuntimeException("Unable to parse arguments", e);
      }
    });
  }

  /**
   * FN-IV-01, against the fixture contract
   */
  private void verifyPassing() {
    verifier.runVerification(ContractCaseConfigBuilder.aContractCaseConfig()
        .throwOnFail(true)
        .build());
  }

  /**
   * CORE-CFG-08, against the fixture contract: prepared verification with throwOnFail false, and a
   * wrongly behaving function
   */
  private void verifyFailingWithoutThrowing() {
    var contracts = verifier.prepareVerifications(ContractCaseConfigBuilder.aContractCaseConfig()
        .throwOnFail(false)
        .build());
    assertThat(contracts).isNotEmpty();
    for (var contract : contracts) {
      contract.testHandles().forEach(verifier::runPreparedTest);
      assertThat(verifier.closePreparedVerification(contract).compatibility())
          .isEqualTo(VerificationResult.Compatibility.INCOMPATIBLE);
    }
  }

  @Nested
  class LogLevelSetting {

    @Test
    @DisplayName("[CORE-RPT-02] logLevel 'debug' sends the verifier's debug logs to the printer")
    void debugLogsReachThePrinter() {
      createVerifier(LogLevel.DEBUG, false, true);
      verifyPassing();

      printer.awaitUntil("a debug log", () -> printer.logLevels().contains("debug"));
    }

    @Test
    @DisplayName("[CORE-RPT-02] logLevel 'none' sends none of the verifier's logs to the printer")
    void noLogsReachThePrinter() {
      createVerifier(LogLevel.NONE, false, true);
      verifyPassing();

      printer.settle();
      assertThat(printer.logs()).isEmpty();
    }
  }

  @Nested
  class PrintResultsSetting {

    @Test
    @DisplayName("[CORE-RPT-04] printResults true prints a test title for a pass, and a match error for a failure")
    void printsResults() {
      createVerifier(LogLevel.NONE, true, true);
      // FN-IV-01
      verifyPassing();
      printer.awaitUntil("a test title", () -> !printer.testTitles().isEmpty());
      assertThat(printer.testTitles()).allSatisfy(
          (title) -> assertThat(title.getKind()).isEqualTo("success"));
      verifier.close();

      // CORE-CFG-08
      printer.clear();
      createVerifier(LogLevel.NONE, true, false);
      verifyFailingWithoutThrowing();
      printer.awaitUntil("a match error", () -> !printer.matchErrors().isEmpty());
    }

    @Test
    @DisplayName("[CORE-RPT-04] printResults false prints no test titles or match errors")
    void doesNotPrintResults() {
      createVerifier(LogLevel.NONE, false, true);
      // FN-IV-01
      verifyPassing();
      verifier.close();

      // CORE-CFG-08
      createVerifier(LogLevel.NONE, false, false);
      verifyFailingWithoutThrowing();

      printer.settle();
      assertThat(printer.testTitles()).isEmpty();
      assertThat(printer.matchErrors()).isEmpty();
      assertThat(printer.messageErrors()).isEmpty();
    }
  }
}
