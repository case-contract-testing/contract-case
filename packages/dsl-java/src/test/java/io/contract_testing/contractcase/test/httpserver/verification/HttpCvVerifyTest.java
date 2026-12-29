package io.contract_testing.contractcase.test.httpserver.verification;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig.ContractCaseConfigBuilder;
import io.contract_testing.contractcase.configuration.InteractionSetup;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.TestErrorResponseFunction;
import io.contract_testing.contractcase.configuration.TestResponseFunction;
import io.contract_testing.contractcase.configuration.Trigger;
import io.contract_testing.contractcase.configuration.TriggerGroup;
import io.contract_testing.contractcase.configuration.TriggerGroups;
import io.contract_testing.contractcase.test.httpclient.implementation.NewUser;
import io.contract_testing.contractcase.test.httpclient.implementation.User;
import io.contract_testing.contractcase.test.httpclient.implementation.YourApiClient;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifies the HTTP server contract written by {@code HttpSdDefineTest}. It's a contract for
 * the client, so it's verified with triggers that call the example API client.
 * <p>
 * Every response is registered under both its {@code returns …} and its plain description,
 * because contracts written by older ContractCase versions use the plain one.
 */
@DisplayName("HTTP-CV: verifying HTTP clients")
public class HttpCvVerifyTest {

  private static final String SERVER_NOT_READY = "The server is not ready";

  private static final String CREATED_USER_RESPONSE =
      "a (201) response with body an object shaped like {active: <any boolean>,name: <any string>,score: <any number>,userId: <any string>}";

  @FunctionalInterface
  private interface ClientCall<T> {

    T call(YourApiClient client) throws IOException;
  }

  private static <T> Trigger<T> withClient(ClientCall<T> call) {
    return (setupInfo) -> {
      try {
        return call.call(new YourApiClient(setupInfo.getMockSetup("baseUrl")));
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    };
  }

  private static <T> Map<String, TestResponseFunction<T>> successes(String response,
      TestResponseFunction<T> test) {
    return Map.of(response, test, "returns " + response, test);
  }

  private static Map<String, TestErrorResponseFunction> errors(String response,
      TestErrorResponseFunction test) {
    return Map.of(response, test, "returns " + response, test);
  }

  private final Trigger<String> getHealth = withClient(YourApiClient::getHealth);

  private final Trigger<String> getHealthWithBearerToken = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl"), "token").getHealth();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  private final Trigger<String> getHealthWithBasicAuth = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl"), "user", "pass").getHealth();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  private final Trigger<String> getHealthNotModified = withClient(
      (client) -> client.getHealthIfNoneMatch("\"abc123\"")
  );

  private final TestErrorResponseFunction serverNotReady = (e, setupInfo) -> {
    assertThat(e.getMessage()).isEqualTo(SERVER_NOT_READY);
  };

  private final TestErrorResponseFunction userNotFound = (e, setupInfo) -> {
    assertThat(e.getMessage()).isEqualTo("User not found");
  };

  private final TestResponseFunction<User> isTheCreatedUser = (user, setupInfo) -> {
    assertThat(user).isEqualTo(new User("123", "john smith", null, true, 0.5));
  };

  private final TestResponseFunction<User> userMatchesStateVariable = (user, setupInfo) -> {
    assertThat(user.userId()).isEqualTo(setupInfo.getStateVariable("userId"));
  };

  @Test
  @DisplayName("[HTTP-CV-01] trigger groups for HTTP contracts")
  public void testVerifyWithTriggerGroups() {
    try (var verifier = new ContractVerifier(ContractCaseConfigBuilder.aContractCaseConfig()
        .consumerName("http request consumer")
        .providerName("http request provider")
        .publish(PublishType.NEVER)
        .build())) {

      verifier.runVerification(ContractCaseConfigBuilder.aContractCaseConfig()
          .printResults(true)
          .throwOnFail(true)
          .triggers(new TriggerGroups()
              // HTTP-SD-01
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/health\" with the following headers an object shaped like {accept: \"application/json\"} without a body",
                  getHealth,
                  successes(
                      "a (200) response with body an object shaped like {status: \"up\"}",
                      (String result, InteractionSetup setupInfo) -> {
                        assertThat(result).isEqualTo("up");
                      }
                  ),
                  Map.of()
              ))
              // HTTP-SD-02, HTTP-SD-04, HTTP-SD-05
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/health\" without a body",
                  getHealth,
                  successes(
                      "a (200) response with body an object shaped like {status: <any string>}",
                      (String result, InteractionSetup setupInfo) -> {
                        assertThat(result).isInstanceOf(String.class);
                      }
                  ),
                  combine(
                      errors(
                          "a (httpStatus 4XX | 5XX) response without a body",
                          serverNotReady
                      ),
                      errors(
                          "a (503) response with body an object shaped like {status: \"down\"}",
                          serverNotReady
                      )
                  )
              ))
              // HTTP-SD-03
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/health\" with the following headers an object shaped like {accept: \"application/json\",if-none-match: \"\"abc123\"\"} without a body",
                  getHealthNotModified,
                  successes(
                      "a (304) response without a body",
                      (String result, InteractionSetup setupInfo) -> {
                        assertThat(result).isEqualTo("not-modified");
                      }
                  ),
                  Map.of()
              ))
              // HTTP-SD-06
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/users/{{userId}}/tags\" without a body",
                  (setupInfo) -> withClient((client) -> client.getUserTags(
                      setupInfo.getStateVariable("userId"))).call(setupInfo),
                  successes(
                      "a (200) response with body an object shaped like {tags: an array where each entry matches <any string>}",
                      (List<String> tags, InteractionSetup setupInfo) -> {
                        assertThat(tags).isNotEmpty();
                      }
                  ),
                  Map.of()
              ))
              // HTTP-SD-07, HTTP-SD-08
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/users\"?id={{userId}} without a body",
                  (setupInfo) -> withClient((client) -> client.getUserQuery(
                      setupInfo.getStateVariable("userId"))).call(setupInfo),
                  successes(
                      "a (200) response with body an object shaped like {userId: {{userId}}}",
                      userMatchesStateVariable
                  ),
                  errors("a (404) response without a body", userNotFound)
              ))
              // HTTP-SD-09
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/users/{{userId}}\" without a body",
                  (setupInfo) -> withClient((client) -> client.getUser(
                      setupInfo.getStateVariable("userId"))).call(setupInfo),
                  successes(
                      "a (200) response with body an object shaped like {userId: {{userId}}}",
                      userMatchesStateVariable
                  ),
                  Map.of()
              ))
              // HTTP-SD-10
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/users/123\" without a body",
                  withClient((client) -> client.getUser("123")),
                  Map.of(),
                  errors("a (404) response without a body", userNotFound)
              ))
              // HTTP-SD-11
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/health\" with the following headers an object shaped like {authorization: \"Bearer <any string>\"} without a body",
                  getHealthWithBearerToken,
                  successes(
                      "a (200) response with body an object shaped like {status: \"up\"}",
                      (String result, InteractionSetup setupInfo) -> {
                        assertThat(result).isEqualTo("up");
                      }
                  ),
                  Map.of()
              ))
              // HTTP-SD-12
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/health\" with the following headers an object shaped like {authorization: \"Basic http basic auth with username='<any string>' and password=<any string>\"} without a body",
                  getHealthWithBasicAuth,
                  successes(
                      "a (200) response with body an object shaped like {status: \"up\"}",
                      (String result, InteractionSetup setupInfo) -> {
                        assertThat(result).isEqualTo("up");
                      }
                  ),
                  Map.of()
              ))
              // HTTP-SD-13
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"POST\" request to \"/users\" with the following headers an object shaped like {content-type: \"application/json\"} and body an object shaped like {name: <any string>}",
                  withClient((client) -> client.createUser(new NewUser("john smith"))),
                  successes(CREATED_USER_RESPONSE, isTheCreatedUser),
                  Map.of()
              ))
              // HTTP-SD-14
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"POST\" request to \"/users\" and body an object shaped like {avatar: base64 encoded string '<any string>',name: <any string>,preferences: json stringified 'an object shaped like {theme: <any string>}'}",
                  withClient((client) -> client.createUser(
                      new NewUser("john smith", "picture", Map.of("theme", "dark")))),
                  successes(CREATED_USER_RESPONSE, isTheCreatedUser),
                  Map.of()
              ))
              // HTTP-SD-15
              .addTriggerGroup(new TriggerGroup<>(
                  "an http \"GET\" request to \"/users/uriEncoded string '<any string>'\" without a body",
                  withClient((client) -> client.getUser("john smith")),
                  Map.of(),
                  errors("a (404) response without a body", userNotFound)
              )))
          .build());
    }
  }

  private static Map<String, TestErrorResponseFunction> combine(
      Map<String, TestErrorResponseFunction> first,
      Map<String, TestErrorResponseFunction> second) {
    var combined = new HashMap<>(first);
    combined.putAll(second);
    return combined;
  }
}
