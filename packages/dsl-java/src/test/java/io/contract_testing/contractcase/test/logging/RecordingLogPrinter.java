package io.contract_testing.contractcase.test.logging;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.logs.LogPrinter;
import io.contract_testing.contractcase.logs.PrintableMatchError;
import io.contract_testing.contractcase.logs.PrintableMessageError;
import io.contract_testing.contractcase.logs.PrintableTestTitle;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import org.jetbrains.annotations.NotNull;

/**
 * A {@link LogPrinter} that records every call, so that tests can assert on what ContractCase
 * logged and printed. It prints nothing.
 */
public class RecordingLogPrinter implements LogPrinter {

  /**
   * One call to {@link LogPrinter#log}
   *
   * @param level   the log level
   * @param message the log message
   */
  public record LogCall(String level, String message) {

  }

  private static final Duration AWAIT_TIMEOUT = Duration.ofSeconds(10);
  private static final Duration SETTLE_TIME = Duration.ofMillis(500);

  private final List<LogCall> logs = new CopyOnWriteArrayList<>();
  private final List<PrintableMatchError> matchErrors = new CopyOnWriteArrayList<>();
  private final List<PrintableMessageError> messageErrors = new CopyOnWriteArrayList<>();
  private final List<PrintableTestTitle> testTitles = new CopyOnWriteArrayList<>();

  @Override
  public void log(@NotNull String level, @NotNull String timestamp, @NotNull String version,
      @NotNull String typeString, @NotNull String location, @NotNull String message,
      @NotNull String additional) {
    logs.add(new LogCall(level, message));
  }

  @Override
  public void printMatchError(@NotNull PrintableMatchError description) {
    matchErrors.add(description);
  }

  @Override
  public void printMessageError(@NotNull PrintableMessageError description) {
    messageErrors.add(description);
  }

  @Override
  public void printTestTitle(@NotNull PrintableTestTitle titleDetails) {
    testTitles.add(titleDetails);
  }

  public List<LogCall> logs() {
    return List.copyOf(logs);
  }

  public List<String> logLevels() {
    return logs.stream().map(LogCall::level).toList();
  }

  public List<PrintableMatchError> matchErrors() {
    return List.copyOf(matchErrors);
  }

  public List<PrintableMessageError> messageErrors() {
    return List.copyOf(messageErrors);
  }

  public List<PrintableTestTitle> testTitles() {
    return List.copyOf(testTitles);
  }

  /**
   * The printer is called asynchronously, so a call may arrive shortly after the operation that
   * caused it has returned. This waits until the condition holds, or fails after a timeout.
   *
   * @param description what is being waited for, for the failure message
   * @param condition   the condition to wait for
   */
  public void awaitUntil(String description, BooleanSupplier condition) {
    var deadline = System.nanoTime() + AWAIT_TIMEOUT.toNanos();
    while (!condition.getAsBoolean()) {
      if (System.nanoTime() > deadline) {
        throw new AssertionError(
            "Timed out waiting for the printer to receive " + description + ". It received: "
                + this);
      }
      pause(Duration.ofMillis(20));
    }
  }

  /**
   * Waits long enough for any asynchronous printer calls that are in flight to arrive. Call this
   * before asserting that the printer received nothing.
   */
  public void settle() {
    pause(SETTLE_TIME);
  }

  private static void pause(Duration duration) {
    try {
      Thread.sleep(duration.toMillis());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while waiting for the printer", e);
    }
  }

  @Override
  public String toString() {
    return "RecordingLogPrinter{logs=" + logs
        + ", matchErrors=" + matchErrors.stream().map(PrintableMatchError::getMessage).toList()
        + ", messageErrors=" + messageErrors.stream().map(PrintableMessageError::getMessage).toList()
        + ", testTitles=" + testTitles.stream().map(PrintableTestTitle::getTitle).toList()
        + "}";
  }

  /**
   * Fails if the printer received a test title or an error. Call {@link #settle} first.
   */
  public void assertNoResultsPrinted() {
    assertThat(testTitles).isEmpty();
    assertThat(messageErrors).isEmpty();
    assertThat(matchErrors).isEmpty();
  }
}
