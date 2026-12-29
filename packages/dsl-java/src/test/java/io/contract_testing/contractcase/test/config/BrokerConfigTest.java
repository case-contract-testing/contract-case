package io.contract_testing.contractcase.test.config;

import static io.contract_testing.contractcase.test.config.ConfigTestInteractions.runZeroArgs;
import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests that <code>publish</code> reaches the core, and that the core reads broker configuration
 * from the environment.
 * <p>
 * The connector is a child process that inherits this JVM's environment, and Java can't change
 * its own environment variables. So the cases that need a controlled environment run
 * {@link PublishConfigChild} in a separate JVM, started with exactly the environment the case
 * needs. This also means that the broker variables set in CI never cause these tests to publish
 * to a real broker.
 */
@DisplayName("BRK: broker configuration")
public class BrokerConfigTest {

  /**
   * A fake broker listens here for BRK-07
   */
  private static final int FAKE_BROKER_PORT = 8141;

  private static final List<String> BROKER_ENVIRONMENT_VARIABLES = List.of(
      "CASE_BROKER_BASEURL",
      "CASE_BROKER_CI_TOKEN",
      "CASE_brokerBaseUrl",
      "CASE_brokerCiAccessToken",
      "CASE_publish");

  @TempDir
  Path contractDir;

  private Map<String, String> runChild(Map<String, String> extraEnvironment)
      throws IOException, InterruptedException {
    var javaBinary = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    var processBuilder = new ProcessBuilder(
        javaBinary,
        "-cp",
        System.getProperty("java.class.path"),
        PublishConfigChild.class.getName(),
        contractDir.toString())
        .redirectErrorStream(true);
    BROKER_ENVIRONMENT_VARIABLES.forEach(processBuilder.environment()::remove);
    processBuilder.environment().putAll(extraEnvironment);

    var process = processBuilder.start();
    String output;
    try (var stdout = process.getInputStream()) {
      output = new String(stdout.readAllBytes(), StandardCharsets.UTF_8);
    }
    if (!process.waitFor(3, TimeUnit.MINUTES)) {
      process.destroyForcibly();
      throw new AssertionError("The child JVM didn't exit. Its output was:\n" + output);
    }

    var result = new HashMap<String, String>();
    output.lines()
        .filter((line) -> line.startsWith(PublishConfigChild.RESULT_PREFIX))
        .map((line) -> line.substring(PublishConfigChild.RESULT_PREFIX.length()))
        .forEach((line) -> {
          var parts = line.split("=", 2);
          result.put(parts[0], parts.length > 1 ? parts[1] : "");
        });
    assertThat(result)
        .withFailMessage("The child JVM reported no result. Its output was:%n%s", output)
        .containsKey("outcome");
    return result;
  }

  @Test
  @DisplayName("[BRK-06] publish ALWAYS with no broker URL fails with INVALID_CONFIG")
  void publishAlwaysWithoutBrokerFails() throws IOException, InterruptedException {
    // The environment's broker variables are cleared for the child JVM
    var result = runChild(Map.of());

    assertThat(result.get("outcome")).isEqualTo("configurationError");
    assertThat(result.get("code")).isEqualTo("INVALID_CONFIG");
    assertThat(result.get("message")).contains("base URL");
  }

  @Test
  @DisplayName("[BRK-06] publish NEVER with no broker URL succeeds")
  void publishNeverSucceeds() {
    // NEVER doesn't read any broker configuration, so this can run in this JVM
    var contract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("Java Publish Config Consumer")
            .providerName("Java Publish Config Provider")
            .contractDir(contractDir.toString())
            .changedContracts(ChangedContractsBehaviour.OVERWRITE)
            .publish(PublishType.NEVER)
            .logLevel(LogLevel.NONE)
            .printResults(false)
            .build());
    runZeroArgs(contract);

    assertThat(contract.endRecord().contractPaths()).isNotEmpty();
  }

  @Test
  @DisplayName("[BRK-07] config supplied by environment: CASE_BROKER_BASEURL")
  void brokerUrlFromEnvironment() throws IOException, InterruptedException {
    var requests = new CopyOnWriteArrayList<String>();
    var fakeBroker = HttpServer.create(new InetSocketAddress("127.0.0.1", FAKE_BROKER_PORT), 0);
    fakeBroker.createContext("/", (exchange) -> {
      requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI());
      exchange.sendResponseHeaders(500, -1);
      exchange.close();
    });
    fakeBroker.start();
    try {
      var result = runChild(Map.of(
          "CASE_BROKER_BASEURL", "http://127.0.0.1:" + FAKE_BROKER_PORT,
          "CASE_BROKER_CI_TOKEN", "not-a-real-token"));

      // The base URL from the environment reached the core...
      assertThat(result.getOrDefault("message", "")).doesNotContain(
          "without specifying the base URL");
      // ... and the core used it
      assertThat(requests).isNotEmpty();
    } finally {
      fakeBroker.stop(0);
    }
  }
}
