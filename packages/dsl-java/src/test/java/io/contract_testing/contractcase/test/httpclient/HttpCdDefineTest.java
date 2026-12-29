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
import io.contract_testing.contractcase.test.httpclient.implementation.NewUser;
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

// HTTP-CD-02 refers to the named request from HTTP-CD-01, so the order matters
@DisplayName("HTTP-CD: defining an HTTP client")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class HttpCdDefineTest {

  private static final ContractDefiner contract = new ContractDefiner(ContractCaseConfig.ContractCaseConfigBuilder.aContractCaseConfig()
      .consumerName("http response consumer")
      .providerName("http response provider")
      .changedContracts(ChangedContractsBehaviour.OVERWRITE)
      .publish(PublishType.NEVER)
      .build());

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

  private static final HttpRequest GET_USER_VIA_PATH = HttpRequest.builder()
      .method("GET")
      .path(new StringPrefix("/users/", new StateVariable("userId")))
      .build();

  private static final Map<String, Object> NEW_USER = Map.of(
      "userId", new AnyString("123"),
      "name", new AnyString("john smith"),
      "active", new AnyBoolean(true),
      "score", new AnyNumber(0.5)
  );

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
  @DisplayName("[HTTP-CD-01] health check (named request)")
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
  @DisplayName("[HTTP-CD-02] any status (reference to named request)")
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
  @DisplayName("[HTTP-CD-03] not modified (two ordered states)")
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
  @DisplayName("[HTTP-CD-04] down, any error status")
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
  @DisplayName("[HTTP-CD-05] down, specific response")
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
  @DisplayName("[HTTP-CD-06] array in a response")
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
  @DisplayName("[HTTP-CD-07] user by query: exists")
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
  @DisplayName("[HTTP-CD-08] user by query: not found")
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
  @DisplayName("[HTTP-CD-09] user by path: exists")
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
  @DisplayName("[HTTP-CD-10] user by path: not found")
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
  @Order(11)
  @DisplayName("[HTTP-CD-11] bearer token header")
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

  @Test
  @Order(12)
  @DisplayName("[HTTP-CD-12] basic auth header")
  public void testHealthWithBasicAuth() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP),
            WillSendHttpRequest.builder()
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
        ),
        IndividualSuccessTestConfigBuilder.<String>builder()
            .withTrigger((setupInfo) -> {
              try {
                return new YourApiClient(setupInfo.getMockSetup("baseUrl"), "user", "pass")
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

  @Test
  @Order(13)
  @DisplayName("[HTTP-CD-13] request with a body")
  public void testCreateUser() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP),
            WillSendHttpRequest.builder()
                .request(HttpRequest.builder()
                    .method("POST")
                    .path("/users")
                    .headers(Map.of("content-type", "application/json"))
                    .body(Map.of("name", new AnyString("john smith")))
                    .build())
                .response(HttpResponse.builder().status(201).body(NEW_USER).build())
                .build()
        ),
        IndividualSuccessTestConfigBuilder.<User>builder()
            .withTrigger((setupInfo) -> {
              try {
                return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
                    .createUser(new NewUser("john smith"));
              } catch (IOException e) {
                throw new RuntimeException(e);
              }
            })
            .withTestResponse((user, setupInfo) -> {
              assertThat(user).isEqualTo(new User("123", "john smith", null, true, 0.5));
              assertThat(user).isEqualTo(contract.stripMatchers(NEW_USER, User.class));
            })
    );
  }

  @Test
  @Order(14)
  @DisplayName("[HTTP-CD-14] encoded values in a body")
  public void testCreateUserWithEncodedValues() {
    contract.runInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP),
            WillSendHttpRequest.builder()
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
        ),
        IndividualSuccessTestConfigBuilder.<User>builder()
            .withTrigger((setupInfo) -> {
              try {
                return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
                    .createUser(new NewUser(
                        "john smith",
                        "picture",
                        Map.of("theme", "dark")
                    ));
              } catch (IOException e) {
                throw new RuntimeException(e);
              }
            })
            .withTestResponse((user, setupInfo) -> {
              assertThat(user).isEqualTo(new User("123", "john smith", null, true, 0.5));
              assertThat(user).isEqualTo(contract.stripMatchers(NEW_USER, User.class));
            })
    );
  }

  @Test
  @Order(15)
  @DisplayName("[HTTP-CD-15] URI-encoded path segment")
  public void testGetUserWithUriEncodedPath() {
    contract.runThrowingInteraction(
        new InteractionDefinition<>(
            List.of(SERVER_IS_UP, NO_USERS_EXIST),
            WillSendHttpRequest.builder()
                .request(HttpRequest.builder()
                    .method("GET")
                    .path(new StringPrefix(
                        "/users/",
                        new UriEncodedString(new AnyString("john smith"))
                    ))
                    .build())
                .response(HttpResponse.builder().status(404).build())
                .build()
        ),
        IndividualFailedTestConfigBuilder.<User>builder()
            .withTrigger((setupInfo) -> {
              try {
                return new YourApiClient(setupInfo.getMockSetup("baseUrl")).getUser("john smith");
              } catch (IOException e) {
                throw new RuntimeException(e);
              }
            })
            .withTestErrorResponse((exception, setupInfo) -> {
              assertThat(exception.getClass()).isEqualTo(UserNotFoundException.class);
              assertThat(exception.getMessage()).isEqualTo("User not found");
            })
    );
  }

  // [CORE-CFG-02] contract-written result
  @AfterAll
  static void after() {
    var description = contract.endRecord();
    assertThat(description.consumerSlug()).isEqualTo("http-response-consumer");
    assertThat(description.providerSlug()).isEqualTo("http-response-provider");
    assertThat(description.contractPaths()).hasSize(2);
    assertThat(description.contractPaths()).allSatisfy(
        (path) -> assertThat(path).endsWith(".case.json")
    );
  }

}
