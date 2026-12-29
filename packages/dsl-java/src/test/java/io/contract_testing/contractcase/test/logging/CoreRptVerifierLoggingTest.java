package io.contract_testing.contractcase.test.logging;

import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_CONSUMER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_INTERACTION_COUNT;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.FC_PROVIDER;
import static io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest.VERIFIER_FIXTURE_CONTRACTS_DIR;
import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.VerificationResult;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.logs.PrintableTestTitle;
import io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest;
import io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureFunctions;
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

  private void createVerifier(LogLevel logLevel, boolean printResults) {
    verifier = new ContractVerifier(
        VerifierFixtureFunctions.withStateHandlers(ContractCaseConfigBuilder.aContractCaseConfig())
            .consumerName(FC_CONSUMER)
            .providerName(FC_PROVIDER)
            .contractDir(VERIFIER_FIXTURE_CONTRACTS_DIR)
            .publish(PublishType.NEVER)
            .logLevel(logLevel)
            .printResults(printResults)
            .build(),
        printer);
  }

  /**
   * FN-IV-01, against the fixture contract
   */
  private void verifyPassing() {
    VerifierFixtureFunctions.registerAll(verifier);
    verifier.runVerification(ContractCaseConfigBuilder.aContractCaseConfig()
        .throwOnFail(true)
        .build());
  }

  /**
   * CORE-CFG-08, against the fixture contract: prepared verification with throwOnFail false, and
   * wrongly behaving functions
   */
  private void verifyFailingWithoutThrowing() {
    VerifierFixtureFunctions.registerWronglyBehaving(verifier);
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
      createVerifier(LogLevel.DEBUG, false);
      verifyPassing();

      printer.awaitUntil("a debug log", () -> printer.logLevels().contains("debug"));
    }

    @Test
    @DisplayName("[CORE-RPT-02] logLevel 'none' sends none of the verifier's logs to the printer")
    void noLogsReachThePrinter() {
      createVerifier(LogLevel.NONE, false);
      verifyPassing();

      printer.settle();
      assertThat(printer.logs()).isEmpty();
    }
  }

  @Nested
  class PrintResultsSetting {

    @Test
    @DisplayName("[CORE-RPT-04] printResults true prints a success test title for each pass")
    void printsTitlesForPasses() {
      createVerifier(LogLevel.NONE, true);
      verifyPassing();

      printer.awaitUntil("a test title for each interaction",
          () -> printer.testTitles().size() >= FC_INTERACTION_COUNT);
      printer.settle();
      assertThat(printer.testTitles()).hasSize(FC_INTERACTION_COUNT)
          .extracting(PrintableTestTitle::getKind).containsOnly("success");
      assertThat(printer.messageErrors()).isEmpty();
      assertThat(printer.matchErrors()).isEmpty();
    }

    @Test
    @DisplayName("[CORE-RPT-04] printResults true prints a match error for each wrong return value")
    void printsMatchErrorsForFailures() {
      createVerifier(LogLevel.NONE, true);
      verifyFailingWithoutThrowing();

      printer.awaitUntil("a match error for each interaction",
          () -> printer.matchErrors().size() >= FC_INTERACTION_COUNT);
      printer.settle();
      assertThat(printer.matchErrors()).hasSize(FC_INTERACTION_COUNT);
      assertThat(printer.messageErrors()).isEmpty();
    }

    @Test
    @DisplayName("[CORE-RPT-04] printResults false prints no test titles or errors for a pass")
    void printsNothingForPasses() {
      createVerifier(LogLevel.NONE, false);
      verifyPassing();

      printer.settle();
      printer.assertNoResultsPrinted();
    }

    @Test
    @DisplayName("[CORE-RPT-04] printResults false prints no test titles or errors for a wrong return value")
    void printsNothingForFailures() {
      createVerifier(LogLevel.NONE, false);
      verifyFailingWithoutThrowing();

      printer.settle();
      printer.assertNoResultsPrinted();
    }
  }
}
