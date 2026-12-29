package io.contract_testing.contractcase.test.plugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs a scenario against a new connector process.
 * <p>
 * Loaded plugins are global to the connector, and every test in a JVM shares one connector. So a
 * test that needs a plugin to not be loaded yet has to start its own JVM, which starts its own
 * connector.
 */
public final class FreshConnector {

  private static final String COMPLETED = "FRESH_CONNECTOR_SCENARIO_COMPLETED";

  private FreshConnector() {
  }

  /**
   * Code to run in the new JVM. Implementations need a constructor with no arguments. The scenario
   * fails if this throws anything.
   */
  interface Scenario {

    void run(String... args) throws Exception;
  }

  /**
   * Runs the scenario in a new JVM, and fails with the JVM's output if the scenario fails.
   */
  static void run(Class<? extends Scenario> scenario, String... args)
      throws IOException, InterruptedException {
    var command = new ArrayList<>(List.of(
        Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        "-cp",
        System.getProperty("java.class.path"),
        FreshConnector.class.getName(),
        scenario.getName()));
    command.addAll(List.of(args));

    var outputFile = Files.createTempFile("fresh-connector", ".log");
    try {
      var process = new ProcessBuilder(command)
          .redirectErrorStream(true)
          .redirectOutput(outputFile.toFile())
          .start();
      var exited = process.waitFor(3, TimeUnit.MINUTES);
      if (!exited) {
        process.destroyForcibly().waitFor();
      }
      var output = Files.readString(outputFile);
      if (!exited || process.exitValue() != 0 || !output.contains(COMPLETED)) {
        throw new AssertionError(
            (exited ? "The scenario failed" : "The scenario's JVM didn't exit")
                + ". Its output was:\n" + output);
      }
    } finally {
      Files.deleteIfExists(outputFile);
    }
  }

  /**
   * The entry point of the new JVM. Always exits explicitly, because the connector's threads could
   * keep the JVM alive.
   */
  public static void main(String[] args) {
    try {
      var scenario = (Scenario) Class.forName(args[0]).getDeclaredConstructor().newInstance();
      scenario.run(List.of(args).subList(1, args.length).toArray(new String[0]));
      System.out.println(COMPLETED);
      System.exit(0);
    } catch (Throwable e) {
      e.printStackTrace(System.out);
      System.exit(1);
    }
  }
}
