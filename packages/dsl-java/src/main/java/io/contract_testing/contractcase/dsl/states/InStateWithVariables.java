package io.contract_testing.contractcase.dsl.states;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.contract_testing.contractcase.dsl.ContractCaseDsl;
import io.contract_testing.contractcase.dsl.DslState;
import jakarta.annotation.Generated;
import java.lang.Object;
import java.lang.String;
import lombok.Builder;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/**
 * A state descriptor for configuring an example
 * that needs to run in a particular named state.
 */
@Generated("@contract-case/case-definition-generator")
@ContractCaseDsl
public class InStateWithVariables implements DslState {

  /**
   * ContractCase's internal type for this element
   */
  @Getter
  @JsonProperty("_case:state:type")
  private final String type;

  /**
   * The name of the state used by this example.
   * This must match one of the state handlers provided in the configuration during the
   * example run.
   */
  @Getter
  @JsonProperty("stateName")
  private final String stateName;

  /**
   * A object where the keys are variable names, mapped to any data or matcher objects. Any value that isn't a matcher is matched by type, so a state handler may return a different value of the same type.
   */
  @Getter
  @JsonProperty("variables")
  private final Object variables;

  /**
     * A state descriptor for configuring an example
     * that needs to run in a particular named state.
     * @param stateName The name of the state used by this example. 
This must match one of the state handlers provided in the configuration during the
example run.
     * @param variables A object where the keys are variable names, mapped to any data or matcher objects. Any value that isn't a matcher is matched by type, so a state handler may return a different value of the same type.
     */
  @Builder
  public InStateWithVariables(
    @NotNull final String stateName,
    @NotNull final Object variables
  ) {
    this.type = "_case:StateWithVariables";
    this.stateName = stateName;
    this.variables = StateVariables.matchedByType(variables);
  }
}
