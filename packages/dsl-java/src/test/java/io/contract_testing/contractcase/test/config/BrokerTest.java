package io.contract_testing.contractcase.test.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests publishing to, and downloading from, a contract broker.
 * <p>
 * These tests publish, so they must never be able to reach a real broker, even when CI's
 * <code>CASE_BROKER_*</code> variables are set. So:
 * <ul>
 *   <li>they always configure the fake broker's URL and made-up credentials, and</li>
 *   <li>they run {@link BrokerChild} in a separate JVM, where the environment's broker is replaced
 *   with a second fake broker, which must never receive anything.</li>
 * </ul>
 * The separate JVM also lets them run in a git repository that has a known version. The published
 * version comes from the git repository in the current directory, and CI's checkout might have no
 * tags.
 */
public class BrokerTest {

  private static final Path FUNCTION_CALLER_CONTRACT = Path.of(
      VerifierFixtureContractsDefineTest.CONTRACT_DIR,
      slug(VerifierFixtureContractsDefineTest.FC_PROVIDER),
      slug(VerifierFixtureContractsDefineTest.FC_CONSUMER) + "-main.case.json"
  ).toAbsolutePath();

  private static final Path CONTRACT_CASE_CLI = Path.of(
      "..", "contract-case-cli", "dist", "bin", "ContractCase.js"
  ).toAbsolutePath().normalize();

  private static final String ENVIRONMENT_TOKEN = "made-up-token-from-environment";

  private static final ObjectMapper mapper = new ObjectMapper();

  @TempDir
  Path tempDir;

  private Path repository;
  private String gitSha;

  private FakeBroker broker;
  private FakeBroker environmentBroker;

  @BeforeEach
  void setUp() throws IOException, InterruptedException {
    repository = Files.createDirectory(tempDir.resolve("repository"));
    git("init", "--quiet", "--initial-branch=test-branch");
    git("commit", "--quiet", "--allow-empty", "-m", "test commit");
    git("tag", "v1.2.3");
    gitSha = git("rev-parse", "HEAD").trim();

    broker = FakeBroker.start(FUNCTION_CALLER_CONTRACT);
    environmentBroker = FakeBroker.start();
  }

  @AfterEach
  void tearDown() throws IOException, InterruptedException {
    if (broker != null) {
      broker.close();
    }
    if (environmentBroker != null) {
      environmentBroker.close();
    }
  }

  @Test
  @DisplayName("[BRK-01] publishes the contract, with brokerCiAccessToken as a bearer token")
  void publishesWithToken() throws IOException, InterruptedException {
    define(environmentWithToken(), "token");

    var request = onlyRequest();
    assertPublishedContract(request);
    assertThat(authorization(request)).isEqualTo("Bearer " + BrokerChild.TOKEN);

    var contract = mapper.readTree(Base64.getDecoder().decode(
        request.at("/body/contracts/0/content").asText()));
    assertThat(contract.path("contractType").asText()).isEqualTo("case::contract");
    assertThat(contract.at("/description/consumerName").asText())
        .isEqualTo(BrokerChild.CONSUMER_NAME);
    assertThat(contract.at("/description/providerName").asText())
        .isEqualTo(BrokerChild.PROVIDER_NAME);
    assertThat(contract.path("examples")).hasSize(1);

    // The configuration takes precedence over the environment
    assertThat(environmentBroker.requests()).isEmpty();
  }

  @Test
  @DisplayName("[BRK-02] publishes the contract, with brokerBasicAuth as basic auth")
  void publishesWithBasicAuth() throws IOException, InterruptedException {
    // A token takes precedence over basic auth, wherever the token comes from
    define(Map.of("CASE_BROKER_BASEURL", environmentBroker.url()), "basic");

    var request = onlyRequest();
    assertPublishedContract(request);
    assertThat(authorization(request)).isEqualTo(
        "Basic " + Base64.getEncoder().encodeToString(
            (BrokerChild.USERNAME + ":" + BrokerChild.PASSWORD)
                .getBytes(StandardCharsets.UTF_8)));
    assertThat(environmentBroker.requests()).isEmpty();
  }

  @Test
  @DisplayName("[BRK-03] publishes the git SHA as the version with GIT_SHA")
  void publishesVersionFromSha() throws IOException, InterruptedException {
    define(environmentWithToken(), "token", "GIT_SHA");

    assertThat(onlyRequest().at("/body/pacticipantVersionNumber").asText()).isEqualTo(gitSha);
    assertThat(environmentBroker.requests()).isEmpty();
  }

  @Test
  @DisplayName("[BRK-03] publishes the version from the git tag with TAG")
  void publishesVersionFromTag() throws IOException, InterruptedException {
    define(environmentWithToken(), "token", "TAG");

    assertThat(onlyRequest().at("/body/pacticipantVersionNumber").asText()).isEqualTo("1.2.3");
    assertThat(environmentBroker.requests()).isEmpty();
  }

  @Test
  @DisplayName("[BRK-04] verifies the contract downloaded from the broker")
  void verifiesDownloadedContract() throws IOException, InterruptedException {
    downloadContracts();
    var output = runChild(environmentWithToken(), "verify", broker.url(), "NEVER");

    assertThat(output.lines().filter((line) -> line.startsWith(BrokerChild.VERIFIED_PREFIX)))
        .containsExactly(BrokerChild.VERIFIED_PREFIX
            + VerifierFixtureContractsDefineTest.FC_CONSUMER + "|"
            + VerifierFixtureContractsDefineTest.FC_INTERACTION_COUNT + "|COMPATIBLE");
    assertThat(broker.requests().stream()
        .map((r) -> r.path("method").asText() + " " + r.path("path").asText()))
        .containsExactly(
            "POST /pacts/provider/"
                + VerifierFixtureContractsDefineTest.FC_PROVIDER.replace(" ", "%20")
                + "/for-verification",
            "GET /contracts/0");
    assertThat(environmentBroker.requests()).isEmpty();
  }

  @Test
  @DisplayName("[BRK-05] publishes the verification result")
  void publishesVerificationResult() throws IOException, InterruptedException {
    downloadContracts();
    runChild(environmentWithToken(), "verify", broker.url(), "ALWAYS");

    var requests = broker.requests();
    // The first two are the download
    assertThat(requests).hasSize(3);
    var request = requests.get(2);
    assertThat(request.path("method").asText()).isEqualTo("POST");
    assertThat(request.path("path").asText()).isEqualTo("/contracts/0/verification-results");
    assertThat(authorization(request)).isEqualTo("Bearer " + BrokerChild.TOKEN);
    assertThat(request.at("/body/success")).isEqualTo(mapper.getNodeFactory().booleanNode(true));
    assertThat(request.at("/body/providerApplicationVersion").asText()).isEqualTo("1.2.3");
    assertThat(request.at("/body/branch").asText()).isEqualTo("test-branch");
    assertThat(environmentBroker.requests()).isEmpty();
  }

  private void define(Map<String, String> environment, String... args)
      throws IOException, InterruptedException {
    runChild(environment, Stream.concat(
        Stream.of("define", broker.url(), tempDir.resolve("defined-contracts").toString()),
        Stream.of(args)
    ).toArray(String[]::new));
  }

  private Map<String, String> environmentWithToken() {
    return Map.of(
        "CASE_BROKER_BASEURL", environmentBroker.url(),
        "CASE_BROKER_CI_TOKEN", ENVIRONMENT_TOKEN);
  }

  /**
   * Downloads contracts with the ContractCase CLI. The CLI and the verifier have the same default
   * contractDir, relative to the current directory. The CLI only takes the URL from the
   * environment.
   */
  private void downloadContracts() throws IOException, InterruptedException {
    run(
        List.of("node", CONTRACT_CASE_CLI.toString(), "download-contracts",
            VerifierFixtureContractsDefineTest.FC_PROVIDER),
        Map.of(
            "CASE_BROKER_BASEURL", broker.url(),
            "CASE_BROKER_CI_TOKEN", BrokerChild.TOKEN));
  }

  private String runChild(Map<String, String> environment, String... args)
      throws IOException, InterruptedException {
    var command = new ArrayList<>(List.of(
        Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        "-cp",
        System.getProperty("java.class.path"),
        BrokerChild.class.getName()));
    command.addAll(List.of(args));
    return run(command, environment);
  }

  private String git(String... args) throws IOException, InterruptedException {
    var command = new ArrayList<>(List.of(
        "git",
        "-c", "user.name=test",
        "-c", "user.email=test@example.com",
        "-c", "commit.gpgsign=false",
        "-c", "tag.gpgsign=false"));
    command.addAll(List.of(args));
    return run(command, Map.of());
  }

  /**
   * Runs a command in the temporary repository, and returns its output.
   */
  private String run(List<String> command, Map<String, String> extraEnvironment)
      throws IOException, InterruptedException {
    var processBuilder = new ProcessBuilder(command)
        .directory(repository.toFile())
        .redirectErrorStream(true);
    // Removes the real broker and any other ContractCase config, and also git's own variables. When
    // this runs in a git hook, those would point git at this repository, not the temporary one.
    processBuilder.environment().keySet().removeIf((name) ->
        name.startsWith("GIT_")
            || (name.startsWith("CASE_") && !name.startsWith("CASE_CONNECTOR_")));
    processBuilder.environment().putAll(extraEnvironment);

    var process = processBuilder.start();
    String output;
    try (var stdout = process.getInputStream()) {
      output = new String(stdout.readAllBytes(), StandardCharsets.UTF_8);
    }
    if (!process.waitFor(1, TimeUnit.MINUTES)) {
      process.destroyForcibly();
      throw new AssertionError(command + " didn't exit. Its output was:\n" + output);
    }
    assertThat(process.exitValue())
        .withFailMessage("%s failed. Its output was:%n%s", command, output)
        .isZero();
    return output;
  }

  private JsonNode onlyRequest() throws IOException, InterruptedException {
    var requests = broker.requests();
    assertThat(requests).hasSize(1);
    return requests.get(0);
  }

  private static void assertPublishedContract(JsonNode request) {
    assertThat(request.path("method").asText()).isEqualTo("POST");
    assertThat(request.path("path").asText()).isEqualTo("/contracts/publish");
    assertThat(request.at("/body/pacticipantName").asText()).isEqualTo(BrokerChild.CONSUMER_NAME);
    assertThat(request.at("/body/branch").asText()).isEqualTo("test-branch");
    assertThat(request.at("/body/contracts")).hasSize(1);
    assertThat(request.at("/body/contracts/0/consumerName").asText())
        .isEqualTo(BrokerChild.CONSUMER_NAME);
    assertThat(request.at("/body/contracts/0/providerName").asText())
        .isEqualTo(BrokerChild.PROVIDER_NAME);
  }

  private static String authorization(JsonNode request) {
    return request.at("/headers/authorization").asText();
  }

  private static String slug(String name) {
    return name.toLowerCase(Locale.ROOT).replace(' ', '-');
  }
}
