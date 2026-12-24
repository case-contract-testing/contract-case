package io.contract_testing.contractcase.test.httpclient;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractDefiner;
import io.contract_testing.contractcase.InteractionDefinition;
import io.contract_testing.contractcase.configuration.ChangedContractsBehaviour;
import io.contract_testing.contractcase.configuration.ContractCaseConfig;
import io.contract_testing.contractcase.configuration.IndividualFailedTestConfig.IndividualFailedTestConfigBuilder;
import io.contract_testing.contractcase.configuration.IndividualSuccessTestConfig.IndividualSuccessTestConfigBuilder;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.Trigger;
import io.contract_testing.contractcase.dsl.interactions.http.WillSendHttpRequest;
import io.contract_testing.contractcase.dsl.matchers.arrays.ArrayEachEntryMatches;
import io.contract_testing.contractcase.dsl.matchers.convenience.NamedMatch;
import io.contract_testing.contractcase.dsl.matchers.convenience.ReferenceMatch;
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
import io.contract_testing.contractcase.test.httpclient.implementation.User;
import io.contract_testing.contractcase.test.httpclient.implementation.UserNotFoundException;
import io.contract_testing.contractcase.test.httpclient.implementation.YourApiClient;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

// HC-02 refers to the named request from HC-01, so the order matters
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class HttpApiExampleTest {

  private static final ContractDefiner contract = new ContractDefiner(ContractCaseConfig.ContractCaseConfigBuilder.aContractCaseConfig()
      .consumerName("Java Example HTTP Client")
      .providerName("Java Example HTTP Server")
      .changedContracts(ChangedContractsBehaviour.OVERWRITE)
      .publish(PublishType.NEVER)
      .build());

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

  private static final HttpRequest GET_USER_VIA_PATH = HttpRequest.builder()
      .method("GET")
      .path(new StringPrefix("/users/", new StateVariable("userId")))
      .build();

  private static final Trigger<String> getHealth = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl")).getHealth();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  private static final Trigger<User> getUserByQuery = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
          .getUserQuery(setupInfo.getStateVariable("userId"));
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  private static final Trigger<User> getUserByPath = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
          .getUser(setupInfo.getStateVariable("userId"));
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  @Test
  @Order(1)
  @DisplayName("[HC-01] health check (named request)")
  public void testHealthUp() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP),
            WillSendHttpRequest.builder()
                .request(new NamedMatch(
                    "Get health",
                    HttpRequest.builder()
                        .method("GET")
                        .path("/health")
                        .headers(Map.of("accept", "application/json"))
                        .build()
                ))
                .response(HttpResponse.builder()
                    .status(200)
                    .body(Map.of("status", "up"))
                    .build())
                .build()
        ),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger(getHealth)
            .withTestResponse((status, setupInfo) -> {
              assertThat(status).isEqualTo("up");
            })
    );
  }

  @Test
  @Order(2)
  @DisplayName("[HC-02] any status (reference to named request)")
  public void testHealthAnyStatus() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP),
            WillSendHttpRequest.builder()
                .request(new ReferenceMatch("Get health"))
                .response(HttpResponse.builder()
                    .status(200)
                    .body(new ShapedLike(Map.of("status", "whatever")))
                    .build())
                .build()
        ),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger(getHealth)
            .withTestResponse((status, setupInfo) -> {
              assertThat(status).isEqualTo("whatever");
            })
    );
  }

  @Test
  @Order(3)
  @DisplayName("[HC-03] not modified (two ordered states)")
  public void testHealthNotModified() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP, new InState("With an active etag of abc123")),
            WillSendHttpRequest.builder()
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
        ),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> {
              try {
                return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
                    .getHealthIfNoneMatch("\"abc123\"");
              } catch (IOException e) {
                throw new RuntimeException(e);
              }
            })
            .withTestResponse((result, setupInfo) -> {
              assertThat(result).isEqualTo("not-modified");
            })
    );
  }

  @Test
  @Order(4)
  @DisplayName("[HC-04] down, any error status")
  public void testHealthDownAnyErrorStatus() {
    contract.runThrowingInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_DOWN),
            WillSendHttpRequest.builder()
                .request(GET_HEALTH)
                .response(HttpResponse.builder()
                    .status(new HttpStatusCodes(List.of("4XX", "5XX")))
                    .build())
                .build()
        ),
        IndividualFailedTestConfigBuilder.<String>builder()
            .withTrigger(getHealth)
            .withTestErrorResponse((exception, setupInfo) -> {
              assertThat(exception.getMessage()).isEqualTo("The server is not ready");
            })
    );
  }

  @Test
  @Order(5)
  @DisplayName("[HC-05] down, specific response")
  public void testHealthDownSpecificResponse() {
    contract.runThrowingInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_DOWN),
            WillSendHttpRequest.builder()
                .request(GET_HEALTH)
                .response(HttpResponse.builder()
                    .status(503)
                    .body(Map.of("status", "down"))
                    .build())
                .build()
        ),
        IndividualFailedTestConfigBuilder.<String>builder()
            .withTrigger(getHealth)
            .withTestErrorResponse((exception, setupInfo) -> {
              assertThat(exception.getMessage()).isEqualTo("The server is not ready");
            })
    );
  }

  @Test
  @Order(6)
  @DisplayName("[HC-06] array in a response")
  public void testGetUserTags() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP, A_USER_EXISTS),
            WillSendHttpRequest.builder()
                .request(HttpRequest.builder()
                    .method("GET")
                    .path(new StringPrefix(
                        "/users/",
                        new StringSuffix(new StateVariable("userId"), "/tags")
                    ))
                    .build())
                .response(HttpResponse.builder()
                    .status(200)
                    .body(Map.of(
                        "tags",
                        new ArrayEachEntryMatches(new AnyString("someTag"))
                    ))
                    .build())
                .build()
        ),
        IndividualSuccessTestConfigBuilder.<List<String>>builder()
            .withTrigger((setupInfo) -> {
              try {
                return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
                    .getUserTags(setupInfo.getStateVariable("userId"));
              } catch (IOException e) {
                throw new RuntimeException(e);
              }
            })
            .withTestResponse((tags, setupInfo) -> {
              assertThat(tags).isEqualTo(List.of("someTag"));
            })
    );
  }

  @Test
  @Order(7)
  @DisplayName("[HC-07] user by query: exists")
  public void testGetUserWithQueryVariable() {
    final var responseBody = Map.of("userId", new StateVariable("userId"));

    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP, A_USER_EXISTS),
            WillSendHttpRequest.builder()
                .request(GET_USER_VIA_QUERY)
                .response(HttpResponse.builder().status(200).body(responseBody).build())
                .build()
        ),
        IndividualSuccessTestConfigBuilder.<User>builder()
            .withTrigger(getUserByQuery)
            .withTestResponse((user, setupInfo) -> {
              assertThat(contract.stripMatchers(responseBody, Map.class))
                  .isEqualTo(Map.of("userId", "123"));
              assertThat(user).isEqualTo(contract.stripMatchers(responseBody, User.class));
            })
    );
  }

  @Test
  @Order(8)
  @DisplayName("[HC-08] user by query: not found")
  public void testGetUserWithQueryVariableWhenUserNotExist() {
    contract.runThrowingInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP, NO_USERS_EXIST),
            WillSendHttpRequest.builder()
                .request(GET_USER_VIA_QUERY)
                .response(HttpResponse.builder().status(404).build())
                .build()
        ),
        IndividualFailedTestConfigBuilder.<User>builder()
            .withTrigger(getUserByQuery)
            .withTestErrorResponse((exception, setupInfo) -> {
              assertThat(exception.getClass()).isEqualTo(UserNotFoundException.class);
              assertThat(exception.getMessage()).isEqualTo("User not found");
            })
    );
  }

  @Test
  @Order(9)
  @DisplayName("[HC-09] user by path: exists")
  public void testGetUserWithPathVariable() {
    final var responseBody = Map.of(
        "userId", new StateVariable("userId"),
        "name", new AnyString("john smith")
    );

    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP, A_USER_EXISTS),
            WillSendHttpRequest.builder()
                .request(GET_USER_VIA_PATH)
                .response(HttpResponse.builder().status(200).body(responseBody).build())
                .build()
        ),
        IndividualSuccessTestConfigBuilder.<User>builder()
            .withTrigger(getUserByPath)
            .withTestResponse((user, setupInfo) -> {
              assertThat(contract.stripMatchers(responseBody, Map.class))
                  .isEqualTo(Map.of("userId", "123", "name", "john smith"));
              assertThat(user).isEqualTo(contract.stripMatchers(responseBody, User.class));
            })
    );
  }

  @Test
  @Order(10)
  @DisplayName("[HC-10] user by path: not found")
  public void testGetUserWithPathVariableWhenUserNotExist() {
    contract.runThrowingInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP, NO_USERS_EXIST),
            WillSendHttpRequest.builder()
                .request(GET_USER_VIA_PATH)
                .response(HttpResponse.builder().status(404).build())
                .build()
        ),
        IndividualFailedTestConfigBuilder.<User>builder()
            .withTrigger(getUserByPath)
            .withTestErrorResponse((exception, setupInfo) -> {
              assertThat(exception.getClass()).isEqualTo(UserNotFoundException.class);
              assertThat(exception.getMessage()).isEqualTo("User not found");
            })
    );
  }

  @Test
  @Order(12)
  @DisplayName("[HC-12] auth header matchers")
  public void testHealthWithBearerToken() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP),
            WillSendHttpRequest.builder()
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
        ),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> {
              try {
                return new YourApiClient(setupInfo.getMockSetup("baseUrl"), "token")
                    .getHealth();
              } catch (IOException e) {
                throw new RuntimeException(e);
              }
            })
            .withTestResponse((status, setupInfo) -> {
              assertThat(status).isEqualTo("up");
            })
    );
  }

  // [HC-11] contract-written result
  @AfterAll
  static void after() {
    var description = contract.endRecord();
    assertThat(description.consumerSlug()).isEqualTo("java-example-http-client");
    assertThat(description.providerSlug()).isEqualTo("java-example-http-server");
    assertThat(description.contractPaths()).hasSize(2);
    assertThat(description.contractPaths()).allSatisfy(
        (path) -> assertThat(path).endsWith(".case.json")
    );
  }

}
