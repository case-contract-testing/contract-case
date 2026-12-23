package io.contract_testing.contractcase.test.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Runs the fake broker that is shared by the tests of every language wrapper. Its script (and
 * README) are in <code>packages/case-connector/test-fixtures/fake-broker</code>.
 */
final class FakeBroker implements AutoCloseable {

  private static final Path SCRIPT = Path.of(
      "..", "case-connector", "test-fixtures", "fake-broker", "fake-broker.mjs"
  ).toAbsolutePath().normalize();

  private static final String PORT_PREFIX = "FAKE_BROKER_PORT=";

  private static final ObjectMapper mapper = new ObjectMapper();

  private final Process process;
  private final BufferedReader stdout;
  private final String url;

  private FakeBroker(Process process, BufferedReader stdout, String url) {
    this.process = process;
    this.stdout = stdout;
    this.url = url;
  }

  /**
   * Starts the broker, on a free port.
   *
   * @param contractFiles the contracts that the broker should serve
   */
  static FakeBroker start(Path... contractFiles) throws IOException {
    var command = Stream.concat(
        Stream.of("node", SCRIPT.toString()),
        Stream.of(contractFiles).map(Path::toString)
    ).toList();
    // The broker exits when its stdin closes, so it can't outlive this JVM
    var process = new ProcessBuilder(command)
        .redirectError(ProcessBuilder.Redirect.INHERIT)
        .start();
    var stdout = process.inputReader(StandardCharsets.UTF_8);
    var firstLine = stdout.readLine();
    if (firstLine == null || !firstLine.startsWith(PORT_PREFIX)) {
      process.destroyForcibly();
      throw new IllegalStateException(
          "The fake broker didn't print its port. Its first line was: " + firstLine);
    }
    return new FakeBroker(
        process, stdout, "http://127.0.0.1:" + firstLine.substring(PORT_PREFIX.length()));
  }

  String url() {
    return url;
  }

  /**
   * Everything that the broker has received, in the order it arrived. Each request has
   * <code>method</code>, <code>path</code>, <code>headers</code> (with lowercase names) and
   * <code>body</code>.
   */
  List<JsonNode> requests() throws IOException, InterruptedException {
    var response = HttpClient.newHttpClient().send(
        HttpRequest.newBuilder(URI.create(url + "/__fake-broker__/requests")).build(),
        BodyHandlers.ofString());
    return StreamSupport.stream(mapper.readTree(response.body()).spliterator(), false).toList();
  }

  @Override
  public void close() throws IOException, InterruptedException {
    process.getOutputStream().close();
    if (!process.waitFor(10, TimeUnit.SECONDS)) {
      process.destroyForcibly();
      throw new AssertionError("The fake broker didn't stop when its stdin closed");
    }
    stdout.close();
  }
}
