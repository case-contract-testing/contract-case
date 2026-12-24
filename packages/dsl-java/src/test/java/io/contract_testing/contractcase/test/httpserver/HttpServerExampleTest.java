package io.contract_testing.contractcase.test.httpserver;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.dsl.interactions.http.WillReceiveHttpRequest;
import io.contract_testing.contractcase.dsl.matchers.arrays.ArrayEachEntryMatches;
import io.contract_testing.contractcase.dsl.matchers.convenience.StateVariable;
import io.contract_testing.contractcase.dsl.matchers.http.BearerTokenHeader;
import io.contract_testing.contractcase.dsl.matchers.http.HttpRequest;
import io.contract_testing.contractcase.dsl.matchers.http.HttpResponse;
import io.contract_testing.contractcase.dsl.matchers.http.HttpStatusCodes;
import io.contract_testing.contractcase.dsl.matchers.modifiers.ShapedLike;
import io.contract_testing.contractcase.dsl.matchers.strings.AnyString;
import io.contract_testing.contractcase.dsl.matchers.strings.StringPrefix;
import io.contract_testing.contractcase.dsl.matchers.strings.StringSuffix;
import io.contract_testing.contractcase.dsl.states.InState;
import io.contract_testing.contractcase.dsl.states.InStateWithVariables;
import io.contract_testing.contractcase.test.httpserver.implementation.ExampleHttpServer;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

/**
 * Defines a provider-driven contract: ContractCase sends real requests to the example HTTP
 * server, which the state handlers control. There are no triggers.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class HttpServerExampleTest {

  private static final int PORT = 8130;

  private static final InState SERVER_IS_UP = new InState("Server is up");
  private static final InState SERVER_IS_DOWN = new InState("Server is down");
  // The JS inState() wraps each variable in shapedLike, so that the
  // state handler may return a different value of the same type. Java's
  // InStateWithVariables doesn't, so we wrap them here to get the same contract.
  private static final InStateWithVariables A_USER_EXISTS = new InStateWithVariables(
      "A user exists",
      Map.of("userId", new ShapedLike("123"))
  );
  private static final InStateWithVariables NO_USERS_EXIST = new InStateWithVariables(
      "No users exist",
      Map.of("userId", new ShapedLike("123"))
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

  private static ExampleHttpServer server;
  private static ContractDefiner contract;

  @BeforeAll
  static void startServer() throws IOException {
    var states = new ExampleServerStates();
    server = states.startServer(PORT);
    contract = new ContractDefiner(states.withStateHandlers(
            ContractCaseConfigBuilder.aContractCaseConfig()
                .consumerName("Java Example HTTP Request Consumer")
                .providerName("Java Example HTTP Request Provider")
                .changedContracts(ChangedContractsBehaviour.OVERWRITE)
                .publish(PublishType.NEVER)
                .mockConfig("http", Map.of("baseUrlUnderTest", ExampleServerStates.baseUrl(PORT))))
        .build());
  }

  @AfterAll
  static void after() {
    try {
      var description = contract.endRecord();
      assertThat(description.consumerSlug()).isEqualTo("java-example-http-request-consumer");
      assertThat(description.providerSlug()).isEqualTo("java-example-http-request-provider");
    } finally {
      server.close();
    }
  }

  @Test
  @Order(1)
  @DisplayName("[HS-01] health check")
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
  @DisplayName("[HS-02] any status")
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
  @DisplayName("[HS-03] not modified (two ordered states)")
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
  @DisplayName("[HS-04] down, any error status")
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
  @DisplayName("[HS-05] down, specific response")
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
  @DisplayName("[HS-06] array in a response")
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
  @DisplayName("[HS-07] user by query: exists")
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
  @DisplayName("[HS-08] user by query: not found")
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
  @DisplayName("[HS-09] user by path: exists")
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
  @DisplayName("[HS-10] user by path: not found (literal path)")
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
  @Order(12)
  @DisplayName("[HS-12] auth header matchers")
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
}
