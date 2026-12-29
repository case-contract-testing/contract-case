package io.contract_testing.contractcase.test.httpserver;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.LogLevel;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.http.WillReceiveHttpRequest;
import io.contract_testing.contractcase.dsl.matchers.arrays.ArrayEachEntryMatches;
import io.contract_testing.contractcase.dsl.matchers.convenience.StateVariable;
import io.contract_testing.contractcase.dsl.matchers.http.BasicAuthHeader;
import io.contract_testing.contractcase.dsl.matchers.http.BasicAuthUserNamePassword;
import io.contract_testing.contractcase.dsl.matchers.http.BearerTokenHeader;
import io.contract_testing.contractcase.dsl.matchers.http.HttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpResponse;
import io.contract_testing.contractcase.dsl.matchers.http.HttpStatusCodes;
import io.contract_testing.contractcase.dsl.matchers.http.UriEncodedString;
import io.contract_testing.contractcase.dsl.matchers.modifiers.ShapedLike;
import io.contract_testing.contractcase.dsl.matchers.primitives.AnyBoolean;
import io.contract_testing.contractcase.dsl.matchers.primitives.AnyNumber;
import io.contract_testing.contractcase.dsl.matchers.strings.AnyString;
import io.contract_testing.contractcase.dsl.matchers.strings.Base64Encoded;
import io.contract_testing.contractcase.dsl.matchers.strings.StringPrefix;
import io.contract_testing.contractcase.dsl.matchers.strings.StringSuffix;
import io.contract_testing.contractcase.dsl.matchers.strings.StringifiedJson;
import io.contract_testing.contractcase.dsl.states.InState;
import io.contract_testing.contractcase.dsl.states.InStateWithVariables;
import io.contract_testing.contractcase.test.httpserver.implementation.ExampleHttpServer;
import io.contract_testing.contractcase.test.state.RecordingHealthServer;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.io.TempDir;

/**
 * Defines a provider-driven contract: ContractCase sends real requests to the example HTTP
 * server, which the state handlers control. There are no triggers.
 */
@DisplayName("HTTP-SD: defining an HTTP server")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class HttpSdDefineTest {

  private static final int PORT = 8130;

  private static final InState SERVER_IS_UP = new InState("Server is up");
  private static final InState SERVER_IS_DOWN = new InState("Server is down");
  private static final InStateWithVariables A_USER_EXISTS = new InStateWithVariables(
      "A user exists",
      Map.of("userId", "123")
  );
  private static final InStateWithVariables NO_USERS_EXIST = new InStateWithVariables(
      "No users exist",
      Map.of("userId", "123")
  );

  private static final HttpRequest GET_HEALTH = HttpRequest.builder()
      .method("GET")
      .path("/health")
      .build();

  private static final HttpRequest GET_USER_VIA_QUERY = HttpRequest.builder()
      .method("GET")
      .path("/users")
      .query(Map.of("id", new StateVariable("userId")))
      .build();

  private static final Map<String, Object> NEW_USER = Map.of(
      "userId", new AnyString("123"),
      "name", new AnyString("john smith"),
      "active", new AnyBoolean(true),
      "score", new AnyNumber(0.5)
  );

  private static ExampleHttpServer server;
  private static ContractDefiner contract;

  @BeforeAll
  static void startServer() throws IOException {
    var states = new ExampleServerStates();
    server = states.startServer(PORT);
    contract = new ContractDefiner(states.withStateHandlers(
            ContractCaseConfigBuilder.aContractCaseConfig()
                .consumerName("http request consumer")
                .providerName("http request provider")
                .changedContracts(ChangedContractsBehaviour.OVERWRITE)
                .publish(PublishType.NEVER)
                .mockConfig("http", Map.of("baseUrlUnderTest", ExampleServerStates.baseUrl(PORT))))
        .build());
  }

  @AfterAll
  static void after() {
    try {
      var description = contract.endRecord();
      assertThat(description.consumerSlug()).isEqualTo("http-request-consumer");
      assertThat(description.providerSlug()).isEqualTo("http-request-provider");
    } finally {
      server.close();
    }
  }

  @Test
  @Order(1)
  @DisplayName("[HTTP-SD-01] health check")
  public void testHealthUp() {
    contract.runInteraction(new InteractionDefinition<>(
        List.of(SERVER_IS_UP),
        WillReceiveHttpRequest.builder()
            .request(HttpRequest.builder()
                .method("GET")
                .path("/health")
                .headers(Map.of("accept", "application/json"))
                .build())
            .response(HttpResponse.builder()
                .status(200)
                .body(Map.of("status", "up"))
                .build())
            .build()
    ));
  }

  @Test
  @Order(2)
  @DisplayName("[HTTP-SD-02] any status")
  public void testHealthAnyStatus() {
    contract.runInteraction(new InteractionDefinition<>(
        List.of(SERVER_IS_UP),
        WillReceiveHttpRequest.builder()
            .request(GET_HEALTH)
            .response(HttpResponse.builder()
                .status(200)
                .body(new ShapedLike(Map.of("status", "whatever")))
                .build())
            .build()
    ));
  }

  @Test
  @Order(3)
  @DisplayName("[HTTP-SD-03] not modified (two ordered states)")
  public void testHealthNotModified() {
    contract.runInteraction(new InteractionDefinition<>(
        List.of(SERVER_IS_UP, new InState("With an active etag of abc123")),
        WillReceiveHttpRequest.builder()
            .request(HttpRequest.builder()
                .method("GET")
                .path("/health")
                .headers(Map.of(
                    "accept", "application/json",
                    "if-none-match", "\"abc123\""
                ))
                .build())
            .response(HttpResponse.builder().status(304).build())
            .build()
    ));
  }

  @Test
  @Order(4)
  @DisplayName("[HTTP-SD-04] down, any error status")
  public void testHealthDownAnyErrorStatus() {
    contract.runThrowingInteraction(new InteractionDefinition<>(
        List.of(SERVER_IS_DOWN),
        WillReceiveHttpRequest.builder()
            .request(GET_HEALTH)
            .response(HttpResponse.builder()
                .status(new HttpStatusCodes(List.of("4XX", "5XX")))
                .build())
            .build()
    ));
  }

  @Test
  @Order(5)
  @DisplayName("[HTTP-SD-05] down, specific response")
  public void testHealthDownSpecificResponse() {
    contract.runThrowingInteraction(new InteractionDefinition<>(
        List.of(SERVER_IS_DOWN),
        WillReceiveHttpRequest.builder()
            .request(GET_HEALTH)
            .response(HttpResponse.builder()
                .status(503)
                .body(Map.of("status", "down"))
                .build())
            .build()
    ));
  }

  @Test
  @Order(6)
  @DisplayName("[HTTP-SD-06] array in a response")
  public void testGetUserTags() {
    contract.runInteraction(new InteractionDefinition<>(
        List.of(SERVER_IS_UP, A_USER_EXISTS),
        WillReceiveHttpRequest.builder()
            .request(HttpRequest.builder()
                .method("GET")
                .path(new StringPrefix(
                    "/users/",
                    new StringSuffix(new StateVariable("userId"), "/tags")
                ))
                .build())
            .response(HttpResponse.builder()
                .status(200)
                .body(Map.of("tags", new ArrayEachEntryMatches(new AnyString("someTag"))))
                .build())
            .build()
    ));
  }

  @Test
  @Order(7)
  @DisplayName("[HTTP-SD-07] user by query: exists")
  public void testGetUserWithQueryVariable() {
    contract.runInteraction(new InteractionDefinition<>(
        List.of(SERVER_IS_UP, A_USER_EXISTS),
        WillReceiveHttpRequest.builder()
            .request(GET_USER_VIA_QUERY)
            .response(HttpResponse.builder()
                .status(200)
                .body(Map.of("userId", new StateVariable("userId")))
                .build())
            .build()
    ));
  }

  @Test
  @Order(8)
  @DisplayName("[HTTP-SD-08] user by query: not found")
  public void testGetUserWithQueryVariableWhenUserNotExist() {
    contract.runThrowingInteraction(new InteractionDefinition<>(
        List.of(SERVER_IS_UP, NO_USERS_EXIST),
        WillReceiveHttpRequest.builder()
            .request(GET_USER_VIA_QUERY)
            .response(HttpResponse.builder().status(404).build())
            .build()
    ));
  }

  @Test
  @Order(9)
  @DisplayName("[HTTP-SD-09] user by path: exists")
  public void testGetUserWithPathVariable() {
    contract.runInteraction(new InteractionDefinition<>(
        List.of(SERVER_IS_UP, A_USER_EXISTS),
        WillReceiveHttpRequest.builder()
            .request(HttpRequest.builder()
                .method("GET")
                .path(new StringPrefix("/users/", new StateVariable("userId")))
                .build())
            .response(HttpResponse.builder()
                .status(200)
                .body(Map.of("userId", new StateVariable("userId")))
                .build())
            .build()
    ));
  }

  @Test
  @Order(10)
  @DisplayName("[HTTP-SD-10] user by path: not found (literal path)")
  public void testGetUserWithPathVariableWhenUserNotExist() {
    contract.runThrowingInteraction(new InteractionDefinition<>(
        List.of(SERVER_IS_UP, NO_USERS_EXIST),
        WillReceiveHttpRequest.builder()
            .request(HttpRequest.builder()
                .method("GET")
                .path(new StringPrefix("/users/", "123"))
                .build())
            .response(HttpResponse.builder().status(404).build())
            .build()
    ));
  }

  @Test
  @Order(11)
  @DisplayName("[HTTP-SD-11] bearer token header")
  public void testHealthWithBearerToken() {
    contract.runInteraction(new InteractionDefinition<>(
        List.of(SERVER_IS_UP),
        WillReceiveHttpRequest.builder()
            .request(HttpRequest.builder()
                .method("GET")
                .path("/health")
                .headers(Map.of(
                    "authorization",
                    new BearerTokenHeader(new AnyString("token"))
                ))
                .build())
            .response(HttpResponse.builder()
                .status(200)
                .body(Map.of("status", "up"))
                .build())
            .build()
    ));
  }

  @Test
  @Order(12)
  @DisplayName("[HTTP-SD-12] basic auth header")
  public void testHealthWithBasicAuth() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP),
            WillReceiveHttpRequest.builder()
                .request(HttpRequest.builder()
                    .method("GET")
                    .path("/health")
                    .headers(Map.of(
                        "authorization",
                        new BasicAuthHeader(new BasicAuthUserNamePassword(
                            new AnyString("user"),
                            new AnyString("pass")
                        ))
                    ))
                    .build())
                .response(HttpResponse.builder()
                    .status(200)
                    .body(Map.of("status", "up"))
                    .build())
                .build()
        )
    );
  }

  @Test
  @Order(13)
  @DisplayName("[HTTP-SD-13] request with a body")
  public void testCreateUser() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP),
            WillReceiveHttpRequest.builder()
                .request(HttpRequest.builder()
                    .method("POST")
                    .path("/users")
                    .headers(Map.of("content-type", "application/json"))
                    .body(Map.of("name", new AnyString("john smith")))
                    .build())
                .response(HttpResponse.builder().status(201).body(NEW_USER).build())
                .build()
        )
    );
  }

  @Test
  @Order(14)
  @DisplayName("[HTTP-SD-14] encoded values in a body")
  public void testCreateUserWithEncodedValues() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP),
            WillReceiveHttpRequest.builder()
                .request(HttpRequest.builder()
                    .method("POST")
                    .path("/users")
                    .body(Map.of(
                        "name", new AnyString("john smith"),
                        "avatar", new Base64Encoded(new AnyString("picture")),
                        "preferences",
                        new StringifiedJson(Map.of("theme", new AnyString("dark")))
                    ))
                    .build())
                .response(HttpResponse.builder().status(201).body(NEW_USER).build())
                .build()
        )
    );
  }

  @Test
  @Order(15)
  @DisplayName("[HTTP-SD-15] URI-encoded path segment")
  public void testGetUserWithUriEncodedPath() {
    contract.runThrowingInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP, NO_USERS_EXIST),
            WillReceiveHttpRequest.builder()
                .request(HttpRequest.builder()
                    .method("GET")
                    .path(new StringPrefix(
                        "/users/",
                        new UriEncodedString(new AnyString("john smith"))
                    ))
                    .build())
                .response(HttpResponse.builder().status(404).build())
                .build()
        )
    );
  }

  // The tests from here have their own contracts, in a temporary directory

  @Test
  @Order(16)
  @DisplayName("[HTTP-SD-16] top-level baseUrlUnderTest")
  void topLevelBaseUrlUnderTest(@TempDir Path contractDir) throws IOException {
    try (var healthServer = RecordingHealthServer.start()) {
      var ownContract = new ContractDefiner(healthServer.withRecordingHandlers(
              ContractCaseConfigBuilder.aContractCaseConfig()
                  .consumerName("Java Http Config Consumer")
                  .providerName("Java Http Config Provider")
                  .contractDir(contractDir.toString())
                  .changedContracts(ChangedContractsBehaviour.OVERWRITE)
                  .publish(PublishType.NEVER)
                  .logLevel(LogLevel.NONE)
                  .printResults(false)
                  // This is the setting under test, instead of mockConfig
                  .baseUrlUnderTest(healthServer.baseUrl()))
          .build());

      // HTTP-SD-01
      ownContract.runInteraction(new InteractionDefinition<>(
          List.of(SERVER_IS_UP),
          WillReceiveHttpRequest.builder()
              .request(HttpRequest.builder()
                  .method("GET")
                  .path("/health")
                  .headers(Map.of("accept", "application/json"))
                  .build())
              .response(HttpResponse.builder()
                  .status(200)
                  .body(Map.of("status", "up"))
                  .build())
              .build()));
      ownContract.endRecord();
    }
  }

  @Test
  @Order(17)
  @DisplayName("[HTTP-SD-17] state handlers run around the request (definer)")
  void stateHandlersRunAroundTheRequest(@TempDir Path contractDir) throws IOException {
    try (var healthServer = RecordingHealthServer.start()) {
      var ownContract = new ContractDefiner(healthServer.withRecordingHandlers(
              ContractCaseConfigBuilder.aContractCaseConfig()
                  .consumerName("State Handler HTTP Consumer")
                  .providerName("State Handler HTTP Provider")
                  .contractDir(contractDir.toString())
                  .changedContracts(ChangedContractsBehaviour.OVERWRITE)
                  .publish(PublishType.NEVER)
                  .mockConfig("http", Map.of("baseUrlUnderTest", healthServer.baseUrl())))
          .build());

      // HTTP-SD-03
      ownContract.runInteraction(new InteractionDefinition<>(
          List.of(
              new InState(RecordingHealthServer.SERVER_IS_UP),
              new InState(RecordingHealthServer.ACTIVE_ETAG)),
          WillReceiveHttpRequest.builder()
              .request(HttpRequest.builder()
                  .method("GET")
                  .path("/health")
                  .headers(Map.of(
                      "accept", "application/json",
                      "if-none-match", RecordingHealthServer.ETAG))
                  .build())
              .response(HttpResponse.builder().status(304).build())
              .build()));
      ownContract.endRecord();

      healthServer.assertHandlersRanAroundTheRequest();
    }
  }
}
