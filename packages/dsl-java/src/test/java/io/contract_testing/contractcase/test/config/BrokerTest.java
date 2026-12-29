package io.contract_testing.contractcase.test.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.ContractToWrite;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.http.WillSendHttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpResponse;
import io.contract_testing.contractcase.dsl.matchers.strings.AnyString;
import io.contract_testing.contractcase.dsl.matchers.strings.Base64Encoded;
import io.contract_testing.contractcase.dsl.matchers.strings.StringifiedJson;
import io.contract_testing.contractcase.test.verifierfixture.VerifierFixtureContractsDefineTest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests publishing to a contract broker, and verifying a contract that was downloaded from one.
 * <p>
 * These are contract tests: ContractCase plays the broker, and each trigger runs a definer or
 * verifier that publishes to the mock. The contract is in <code>broker-contracts/</code>, and is
 * the same for every language wrapper. To regenerate it after changing an interaction here, run
 * this test once with the environment variable <code>CASE_changedContracts=OVERWRITE</code>, and
 * commit the result.
 * <p>
 * These tests publish, so they must never be able to reach a real broker, even when CI's
 * <code>CASE_BROKER_*</code> variables are set. So the code that publishes is in
 * {@link BrokerChild}, which runs in a separate JVM where the environment's broker is replaced with
 * one that can't be reached. This also proves that configuration takes precedence over the
 * environment.
 * <p>
 * The separate JVM also lets them run in a git repository that has a known version. The published
 * version comes from the git repository in the current directory, and CI's checkout might have no
 * tags.
 */
// The examples in the contract are in the order that the tests run, which must be the same in every
// language wrapper
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class BrokerTest {

  private static final Path BROKER_CONTRACTS_DIR = Path.of("broker-contracts").toAbsolutePath();

  private static final Path FUNCTION_CALLER_CONTRACT_PATH = Path.of(
      VerifierFixtureContractsDefineTest.CONTRACT_DIR,
      slug(VerifierFixtureContractsDefineTest.FC_PROVIDER),
      slug(VerifierFixtureContractsDefineTest.FC_CONSUMER) + "-main.case.json"
  ).toAbsolutePath();

  /**
   * The default <code>contractDir</code>, relative to the current directory
   */
  private static final String DEFAULT_CONTRACT_DIR = "case-contracts";

  private static final String UNREACHABLE_BROKER_URL = "http://127.0.0.1:1";

  private static final String FAKE_ENVIRONMENT_TOKEN = "made-up-token-from-environment";

  private static final Map<String, String> ENVIRONMENT_WITH_TOKEN = Map.of(
      "CASE_BROKER_BASEURL", UNREACHABLE_BROKER_URL,
      "CASE_BROKER_CI_TOKEN", FAKE_ENVIRONMENT_TOKEN);

  private static final Map<String, String> ENVIRONMENT_WITHOUT_TOKEN = Map.of(
      "CASE_BROKER_BASEURL", UNREACHABLE_BROKER_URL);

  private static final String BEARER_AUTHORIZATION = "Bearer " + BrokerChild.FAKE_CONFIG_TOKEN;

  private static final String GIT_BRANCH = "test-branch";
  private static final String TAG_VERSION = "1.2.3";
  private static final String COMMIT_DATE = "2024-01-01T00:00:00Z";

  /**
   * This is always the same, because everything that goes into the commit is fixed
   */
  private static final String COMMIT_SHA = "9a6b6f0f7cbdce3a65b89290149623c664755ca3";

  private static final ObjectMapper mapper = new ObjectMapper();

  private static ContractDefiner contract;

  @TempDir
  Path tempDir;

  private Path repositoryDir;

  @BeforeAll
  static void before() {
    contract = new ContractDefiner(
        ContractCaseConfigBuilder.aContractCaseConfig()
            .consumerName("ContractCase wrapper")
            .providerName("Pact Broker")
            .contractDir(BROKER_CONTRACTS_DIR.toString())
            .contractsToWrite(List.of(ContractToWrite.MAIN))
            .publish(PublishType.NEVER)
            .adviceOverrides(Map.of(
                "OVERWRITE_CONTRACTS_NEEDED",
                "Please re-run this test with the environment variable CASE_changedContracts=OVERWRITE"))
            .build());
  }

  @AfterAll
  static void after() {
    contract.endRecord();
  }

  @BeforeEach
  void createRepository() throws IOException {
    repositoryDir = Files.createDirectory(tempDir.resolve("repository"));
    git("init", "--quiet", "--initial-branch=" + GIT_BRANCH);
    git("commit", "--quiet", "--allow-empty", "-m", "test commit");
    git("tag", "v" + TAG_VERSION);
    assertThat(git("rev-parse", "HEAD").trim()).isEqualTo(COMMIT_SHA);
  }

  @Test
  @Order(1)
  @DisplayName("[BRK-01] publishes the contract, with brokerCiAccessToken as a bearer token")
  void publishesWithToken() {
    runPublishInteraction(
        BEARER_AUTHORIZATION, TAG_VERSION, ENVIRONMENT_WITH_TOKEN, "token", "TAG");
  }

  @Test
  @Order(2)
  @DisplayName("[BRK-02] publishes the contract, with brokerBasicAuth as basic auth")
  void publishesWithBasicAuth() {
    var credentials = BrokerChild.FAKE_USERNAME + ":" + BrokerChild.FAKE_PASSWORD;
    // A token takes precedence over basic auth, wherever the token comes from
    runPublishInteraction(
        "Basic " + Base64.getEncoder().encodeToString(
            credentials.getBytes(StandardCharsets.UTF_8)),
        TAG_VERSION, ENVIRONMENT_WITHOUT_TOKEN, "basic", "TAG");
  }

  @Test
  @Order(3)
  @DisplayName("[BRK-03] publishes the git SHA as the version with GIT_SHA")
  void publishesVersionFromSha() {
    runPublishInteraction(
        BEARER_AUTHORIZATION, COMMIT_SHA, ENVIRONMENT_WITH_TOKEN, "token", "GIT_SHA");
  }

  // This is the same interaction as BRK-01, but each spec case has its own test result
  @Test
  @Order(4)
  @DisplayName("[BRK-03] publishes the version from the git tag with TAG")
  void publishesVersionFromTag() {
    runPublishInteraction(
        BEARER_AUTHORIZATION, TAG_VERSION, ENVIRONMENT_WITH_TOKEN, "token", "TAG");
  }

  @Test
  @Order(5)
  @DisplayName("[BRK-04] verifies a contract downloaded from the broker")
  void verifiesDownloadedContract() throws IOException {
    writeDownloadedContract(UNREACHABLE_BROKER_URL);

    // This fails if it contacts a broker, because there isn't one
    assertVerified(runChild(ENVIRONMENT_WITH_TOKEN, "verify", UNREACHABLE_BROKER_URL, "NEVER"));
  }

  @Test
  @Order(6)
  @DisplayName("[BRK-05] publishes the verification result")
  void publishesVerificationResult() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillSendHttpRequest.builder()
                .request(HttpRequest.builder()
                    .method("POST")
                    .path("/verification-results")
                    .headers(Map.of("authorization", BEARER_AUTHORIZATION))
                    .body(Map.of(
                        "branch", GIT_BRANCH,
                        "executionDate", new AnyString("2024-01-01T00:00:00.000Z"),
                        "providerApplicationVersion", TAG_VERSION,
                        "success", true,
                        "tags", List.of(),
                        "verifiedByImplementation", "ContractCase",
                        "verifiedByVersion", new AnyString("1.0.0")))
                    .build())
                .response(HttpResponse.builder().status(201).body(Map.of()).build())
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> {
              var brokerUrl = setupInfo.getMockSetup("baseUrl");
              writeDownloadedContract(brokerUrl);
              return runChild(ENVIRONMENT_WITH_TOKEN, "verify", brokerUrl, "ALWAYS");
            })
            .withTestResponse((output, setupInfo) -> assertVerified(output)));
  }

  /**
   * Expects {@link BrokerChild} to publish the contract that it defines
   */
  private void runPublishInteraction(
      String expectedAuthorization,
      String expectedVersion,
      Map<String, String> environment,
      String credentialsType,
      String autoVersionFrom) {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(),
            WillSendHttpRequest.builder()
                .request(HttpRequest.builder()
                    .method("POST")
                    .path("/contracts/publish")
                    .headers(Map.of("authorization", expectedAuthorization))
                    .body(Map.of(
                        "branch", GIT_BRANCH,
                        "contracts", List.of(Map.of(
                            "consumerName", BrokerChild.PUBLISHING_CONSUMER_NAME,
                            "content", new Base64Encoded(new StringifiedJson(Map.of(
                                "contractType", "case::contract",
                                "description", Map.of(
                                    "consumerName", BrokerChild.PUBLISHING_CONSUMER_NAME,
                                    "providerName", BrokerChild.PUBLISHING_PROVIDER_NAME)))),
                            "contentType", "application/json",
                            "providerName", BrokerChild.PUBLISHING_PROVIDER_NAME,
                            "specification", "pact")),
                        "pacticipantName", BrokerChild.PUBLISHING_CONSUMER_NAME,
                        "pacticipantVersionNumber", expectedVersion,
                        "tags", List.of()))
                    .build())
                .response(HttpResponse.builder()
                    .status(200)
                    .body(Map.of("notices", List.of()))
                    .build())
                .build()),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> runChild(
                environment,
                "define",
                setupInfo.getMockSetup("baseUrl"),
                tempDir.resolve("defined-contracts").toString(),
                credentialsType,
                autoVersionFrom))
            .withTestResponse((output, setupInfo) -> {
              // The mock has already checked the request, and runChild has checked the exit code
            }));
  }

  /**
   * Writes the function caller contract to the default contract directory, as it looks after it's
   * downloaded: the broker adds the URL for publishing verification results.
   */
  private void writeDownloadedContract(String brokerUrl) {
    try {
      var downloadedContract = (ObjectNode) mapper.readTree(FUNCTION_CALLER_CONTRACT_PATH.toFile());
      downloadedContract.putObject("_links")
          .putObject("pb:publish-verification-results")
          .put("href", brokerUrl + "/verification-results");
      var downloadDir = Files.createDirectory(repositoryDir.resolve(DEFAULT_CONTRACT_DIR));
      mapper.writeValue(downloadDir.resolve("downloaded.case.json").toFile(), downloadedContract);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  private static void assertVerified(String output) {
    assertThat(output.lines().filter((line) -> line.startsWith(BrokerChild.VERIFIED_LINE_PREFIX)))
        .containsExactly(BrokerChild.VERIFIED_LINE_PREFIX
            + VerifierFixtureContractsDefineTest.FC_CONSUMER + "|"
            + VerifierFixtureContractsDefineTest.FC_INTERACTION_COUNT + "|COMPATIBLE");
  }

  private String runChild(Map<String, String> environment, String... args) {
    var command = new ArrayList<>(List.of(
        Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        BrokerChild.class.getName()));
    command.addAll(List.of(args));
    // The classpath is in the environment so that it isn't in the message when the command fails
    var childEnvironment = new HashMap<>(environment);
    childEnvironment.put("CLASSPATH", System.getProperty("java.class.path"));
    return run(command, childEnvironment);
  }

  private String git(String... args) {
    var command = new ArrayList<>(List.of("git"));
    command.addAll(List.of(args));
    return run(command, Map.of(
        "GIT_AUTHOR_NAME", "test",
        "GIT_AUTHOR_EMAIL", "test@example.com",
        "GIT_AUTHOR_DATE", COMMIT_DATE,
        "GIT_COMMITTER_NAME", "test",
        "GIT_COMMITTER_EMAIL", "test@example.com",
        "GIT_COMMITTER_DATE", COMMIT_DATE));
  }

  /**
   * Runs a command in the temporary repository, and returns its output. Throws if the command fails.
   */
  private String run(List<String> command, Map<String, String> extraEnvironment) {
    var processBuilder = new ProcessBuilder(command)
        .directory(repositoryDir.toFile())
        .redirectErrorStream(true);
    // Removes the real broker and any other ContractCase config, and also git's own variables. When
    // this runs in a git hook, those would point git at this repository, not the temporary one.
    var environment = processBuilder.environment();
    environment.keySet().removeIf((name) ->
        name.startsWith("GIT_")
            || (name.startsWith("CASE_")
            && !name.startsWith("CASE_CONNECTOR_")
            && !name.startsWith("CASE_MAINTAINER_")));
    // Ignores the developer's git config, which might sign commits
    environment.put("GIT_CONFIG_GLOBAL", "/dev/null");
    environment.put("GIT_CONFIG_NOSYSTEM", "1");
    environment.putAll(extraEnvironment);

    try {
      var process = processBuilder.start();
      String output;
      try (var stdout = process.getInputStream()) {
        output = new String(stdout.readAllBytes(), StandardCharsets.UTF_8);
      }
      if (!process.waitFor(1, TimeUnit.MINUTES)) {
        process.destroyForcibly();
        throw new IllegalStateException(command + " didn't exit. Its output was:\n" + output);
      }
      if (process.exitValue() != 0) {
        throw new IllegalStateException(command + " failed. Its output was:\n" + output);
      }
      return output;
    } catch (IOException e) {
      throw new RuntimeException(e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new RuntimeException(e);
    }
  }

  private static String slug(String name) {
    return name.toLowerCase(Locale.ROOT).replace(' ', '-');
  }
}
