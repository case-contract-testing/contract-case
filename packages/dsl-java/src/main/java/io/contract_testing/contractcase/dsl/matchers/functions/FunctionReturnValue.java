package io.contract_testing.contractcase.dsl.matchers.functions;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.contract_testing.contractcase.dsl.ContractCaseDsl;
import io.contract_testing.contractcase.dsl.DslMatcher;
import jakarta.annotation.Generated;
import java.lang.Object;
import java.lang.String;
import javax.annotation.Nullable;
import lombok.Builder;
import lombok.Getter;

/**
 * Matches function return values, for use with a MockFunctionCall / MockFunctionExecution.
 */
@Generated("@contract-case/case-definition-generator")
@ContractCaseDsl
public class FunctionReturnValue implements DslMatcher {

  /**
   * ContractCase's internal type for this element
   */
  @Getter
  @JsonProperty("_case:matcher:type")
  private final String type;

  /**
   * The return value of this function
   */
  @Getter
  @JsonProperty("success")
  private final Object returnValue;

  /**
   * A unique name for this return value, if any. Useful for identifying this response in verification trigger groups
   */
  @Nullable
  @JsonInclude(Include.NON_NULL)
  @Getter
  @JsonProperty("_case:matcher:uniqueName")
  private final String uniqueName;

  /**
   * Matches function return values, for use with a MockFunctionCall / MockFunctionExecution.
   * @param returnValue The return value of this function
   * @param uniqueName A unique name for this return value, if any. Useful for identifying this response in verification trigger groups
   */
  @Builder
  public FunctionReturnValue(
    @Nullable final Object returnValue,
    @Nullable final String uniqueName
  ) {
    this.type = "_case:FunctionResultMatcher";
    this.returnValue = returnValue;
    this.uniqueName = uniqueName;
  }

  /**
   * Matches function return values, for use with a MockFunctionCall / MockFunctionExecution.
   * @param returnValue The return value of this function
   */
  public FunctionReturnValue(@Nullable final Object returnValue) {
    this(returnValue, null);
  }
}
