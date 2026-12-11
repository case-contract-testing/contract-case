package io.contract_testing.contractcase.test.httpclient;

import static org.assertj.core.api.Assertions.assertThat;

import io.contract_testing.contractcase.ContractVerifier;
import io.contract_testing.contractcase.configuration.ContractCaseConfig;
import io.contract_testing.contractcase.configuration.InteractionSetup;
import io.contract_testing.contractcase.configuration.PublishType;
import io.contract_testing.contractcase.configuration.TestErrorResponseFunction;
import io.contract_testing.contractcase.configuration.TestResponseFunction;
import io.contract_testing.contractcase.configuration.Trigger;
import io.contract_testing.contractcase.configuration.TriggerGroup;
import io.contract_testing.contractcase.configuration.TriggerGroups;
import io.contract_testing.contractcase.test.httpclient.implementation.User;
import io.contract_testing.contractcase.test.httpclient.implementation.YourApiClient;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

public class JestHttpApiExampleVerifyTest {

  /**
   * This test verifies the contract defined by the Jest integration
   * It's a contract for the client, so it's verified by triggers
   */
  private static final ContractVerifier contract = new ContractVerifier(ContractCaseConfig.ContractCaseConfigBuilder.aContractCaseConfig()
      // TODO: This contract must have the wrong name? Confirm and correct this
      .providerName("http request provider")
      .publish(PublishType.NEVER)
      .contractDir("../contract-case-dsl-js-jest/case-contracts/http-request-provider/")
      .build());

  Trigger<String> getHealth = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl")).getHealth();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  Trigger<String> getHealthNotModified = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
          .getHealthIfNoneMatch("\"abc123\"");
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  Trigger<String> getHealthWithBearerToken = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl"), "some-token").getHealth();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  Trigger<List<String>> getUserTags = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
          .getUserTags(setupInfo.getStateVariable("userId"));
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  Trigger<User> getUserFromConfig = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
          .getUser(setupInfo.getStateVariable("userId"));
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  Trigger<User> getUserByQuery = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
          .getUserQuery(setupInfo.getStateVariable("userId"));
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };

  Trigger<User> getUser123 = (setupInfo) -> {
    try {
      return new YourApiClient(setupInfo.getMockSetup("baseUrl"))
          .getUser("123");
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  };
  private final Map<String, TestResponseFunction<User>> userSuccessTests = Map.of(
      "a (200) response with body an object shaped like {userId: {{userId}}}",
      (s, setupInfo) -> {
        assertThat(s.userId()).isEqualTo(setupInfo.getStateVariable("userId"));
      },
      "returns a (200) response with body an object shaped like {userId: {{userId}}}",
      (s, setupInfo) -> {
        assertThat(s.userId()).isEqualTo(setupInfo.getStateVariable("userId"));
      }
  );
  ;
  private final Map<String, TestErrorResponseFunction> userErrorTests = Map.of(
      "a (404) response without a body",
      (e, setupInfo) -> {
        assertThat(e.getMessage()).isEqualTo("User not found");
      },
      "returns a (404) response without a body",
      (e, setupInfo) -> {
        assertThat(e.getMessage()).isEqualTo("User not found");
      }
  );
  ;

  @Test
  public void testVerify() throws InterruptedException {
    contract.runVerification(ContractCaseConfig.ContractCaseConfigBuilder.aContractCaseConfig()
        //  .logLevel(LogLevel.MAINTAINER_DEBUG)
        .printResults(true)
        .throwOnFail(true)
        .triggers(new TriggerGroups().addTriggerGroup(
                new TriggerGroup<>(
                    "an http \"GET\" request to \"/health\" with the following headers an object shaped like {accept: \"application/json\"} without a body",
                    getHealth
                    ,
                    Map.of(
                        "a (200) response with body an object shaped like {status: \"up\"}",
                        (String result, InteractionSetup interactionSetup) -> {
                          assertThat(result).isEqualTo("up");
                        },
                        "returns a (200) response with body an object shaped like {status: \"up\"}",
                        (String result, InteractionSetup interactionSetup) -> {
                          assertThat(result).isEqualTo("up");
                        }
                    ),
                    new HashMap<>()
                ))
            .addTriggerGroup(
                new TriggerGroup<>(
                    "an http \"GET\" request to \"/health\" with the following headers an object shaped like {accept: \"application/json\",if-none-match: \"\"abc123\"\"} without a body",
                    getHealthNotModified,
                    Map.of(
                        "a (304) response without a body",
                        (String result, InteractionSetup interactionSetup) -> {
                          assertThat(result).isEqualTo("not-modified");
                        },
                        "returns a (304) response without a body",
                        (String result, InteractionSetup interactionSetup) -> {
                          assertThat(result).isEqualTo("not-modified");
                        }
                    ),
                    new HashMap<>()
                ))
            .addTriggerGroup(
                new TriggerGroup<>(
                    "an http \"GET\" request to \"/health\" without a body",
                    getHealth,
                    Map.of(
                        "a (200) response with body an object shaped like {status: <any string>}",
                        (result, setupInfo) -> {
                          assertThat(result).isInstanceOf(String.class);
                        },
                        "returns a (200) response with body an object shaped like {status: <any string>}",
                        (result, setupInfo) -> {
                          assertThat(result).isInstanceOf(String.class);
                        }
                    ),
                    Map.of(
                        "a (httpStatus 4XX | 5XX) response without a body",
                        (e, setupInfo) -> {
                          assertThat(e.getMessage()).isEqualTo("The server is not ready");
                        },
                        "a (503) response with body an object shaped like {status: \"down\"}",
                        (e, setupInfo) -> {
                          assertThat(e.getMessage()).isEqualTo("The server is not ready");
                        },
                        "returns a (httpStatus 4XX | 5XX) response without a body",
                        (e, setupInfo) -> {
                          assertThat(e.getMessage()).isEqualTo("The server is not ready");
                        },
                        "returns a (503) response with body an object shaped like {status: \"down\"}",
                        (e, setupInfo) -> {
                          assertThat(e.getMessage()).isEqualTo("The server is not ready");
                        }
                    )
                )
            )
            // HS-12 in jest
            .addTriggerGroup(
                new TriggerGroup<>(
                    "an http \"GET\" request to \"/health\" with the following headers an object shaped like {authorization: \"Bearer <any string>\"} without a body",
                    getHealthWithBearerToken,
                    Map.of(
                        "a (200) response with body an object shaped like {status: \"up\"}",
                        (String result, InteractionSetup interactionSetup) -> {
                          assertThat(result).isEqualTo("up");
                        },
                        "returns a (200) response with body an object shaped like {status: \"up\"}",
                        (String result, InteractionSetup interactionSetup) -> {
                          assertThat(result).isEqualTo("up");
                        }
                    ),
                    new HashMap<>()
                ))
            // HS-06 in jest
            .addTriggerGroup(
                new TriggerGroup<>(
                    "an http \"GET\" request to \"/users/{{userId}}/tags\" without a body",
                    getUserTags,
                    Map.of(
                        "a (200) response with body an object shaped like {tags: an array where each entry matches <any string>}",
                        (List<String> result, InteractionSetup interactionSetup) -> {
                          assertThat(result).isNotEmpty();
                        },
                        "returns a (200) response with body an object shaped like {tags: an array where each entry matches <any string>}",
                        (List<String> result, InteractionSetup interactionSetup) -> {
                          assertThat(result).isNotEmpty();
                        }
                    ),
                    new HashMap<>()
                ))
            .addTriggerGroup(
                new TriggerGroup<>("an http \"GET\" request to \"/users/{{userId}}\" without a body",
                    getUserFromConfig,
                    userSuccessTests, Map.of()
                ))
            .addTriggerGroup(
                new TriggerGroup<>("an http \"GET\" request to \"/users/123\" without a body",
                    getUser123, Map.of(), userErrorTests
                )
            )
            .addTriggerGroup(new TriggerGroup<>(
                "an http \"GET\" request to \"/users\"?id={{userId}} without a body",
                getUserByQuery,
                userSuccessTests,
                userErrorTests
            )))
        .build());

  }

  @AfterAll
  static void after() {
    contract.close();
  }
}
