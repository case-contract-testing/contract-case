package io.contract_testing.contractcase.dsl.matchers.convenience;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.contract_testing.contractcase.dsl.ContractCaseDsl;
import io.contract_testing.contractcase.dsl.DslMatcher;
import jakarta.annotation.Generated;
import java.lang.String;
import lombok.Builder;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/**
 * Matches the content of a string variable that comes from a state. This is the same as StateVariable, but it also tells ContractCase that the variable is a string, for use inside matchers that need one. See <a href="https://case.contract-testing.io/docs/defining-contracts/http-client/state-definitions">state definitions</a> and <a href="https://case.contract-testing.io/docs/verifying-contracts/http-server/state-handlers">state handlers</a> for more details.
 */
@Generated("@contract-case/case-definition-generator")
@ContractCaseDsl
public class StringStateVariable implements DslMatcher {

  /**
   * ContractCase's internal type for this element
   */
  @Getter
  @JsonProperty("_case:matcher:type")
  private final String type;

  /**
   * Constant parameter resolvesTo
   */
  @Getter
  @JsonProperty("_case:matcher:resolvesTo")
  private final String resolvesTo = "string";

  /**
   * The name of the variable
   */
  @Getter
  @JsonProperty("_case:matcher:variableName")
  private final String variableName;

  /**
   * Matches the content of a string variable that comes from a state. This is the same as StateVariable, but it also tells ContractCase that the variable is a string, for use inside matchers that need one. See <a href="https://case.contract-testing.io/docs/defining-contracts/http-client/state-definitions">state definitions</a> and <a href="https://case.contract-testing.io/docs/verifying-contracts/http-server/state-handlers">state handlers</a> for more details.
   * @param variableName The name of the variable
   */
  @Builder
  public StringStateVariable(@NotNull final String variableName) {
    this.type = "_case:ContextVariable";
    this.variableName = variableName;
  }
}
