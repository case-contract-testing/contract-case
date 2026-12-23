package io.contract_testing.contractcase.dsl.interactions.functions;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.contract_testing.contractcase.dsl.ContractCaseDsl;
import io.contract_testing.contractcase.dsl.DslInteraction;
import io.contract_testing.contractcase.dsl.matchers.functions.FunctionNamedArguments;
import io.contract_testing.contractcase.dsl.matchers.functions.FunctionReturnValue;
import jakarta.annotation.Generated;
import java.lang.Object;
import java.lang.String;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import lombok.Builder;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/**
 * Defines an example that executes a registered function with specific arguments
 */
@Generated("@contract-case/case-definition-generator")
@ContractCaseDsl
public class WillCallFunctionWithNamedArguments implements DslInteraction {

  /**
   * ContractCase's internal type for this element
   */
  @Getter
  @JsonProperty("_case:mock:type")
  private final String type;

  /**
   * Internal boilerplate that determines behaviour during definition (write) and verification (read)
   */
  @Getter
  @JsonProperty("_case:run:context:setup")
  private final Object setup = Map.ofEntries(
    Map.entry(
      "write",
      Map.ofEntries(
        Map.entry("type", "_case:MockFunctionExecution"),
        Map.entry("stateVariables", "default"),
        Map.entry("triggers", "provided")
      )
    ),
    Map.entry(
      "read",
      Map.ofEntries(
        Map.entry("type", "_case:MockFunctionCaller"),
        Map.entry("stateVariables", "state"),
        Map.entry("triggers", "generated")
      )
    )
  );

  /**
   * The name of the function that will be called
   */
  @Getter
  @JsonProperty("functionName")
  private final String functionName;

  /**
   * The arguments expected by this function.
   */
  @Getter
  @JsonProperty("request")
  private final FunctionNamedArguments arguments;

  /**
   * The return value of this function.
   */
  @Getter
  @JsonProperty("response")
  private final FunctionReturnValue returnValue;

  /**
     * Defines an example that executes a registered function with specific arguments
     * @param functionName The name of the function that will be called
     * @param invocationName The name for invocation (ie, this combination of arguments). Must be unique to this specific combination of arguments
     * @param arguments The arguments expected by this function. This should be an array containing the expectations for each parameter
     * @param returnValue The return value of this function.
     * @param responseName A human-readable name for this specific return value, if any.
        
        Useful for identifying this response in verification trigger groups. 
        
        If you provide a responseName, it must only be used by return values that have exactly the same definition. If you don't provide a responseName, it will be generated from the shape of the return value
     */
  @Builder
  public WillCallFunctionWithNamedArguments(
    @NotNull final String functionName,
    @NotNull final String invocationName,
    @NotNull final List<Object> arguments,
    @Nullable final Object returnValue,
    @Nullable final String responseName
  ) {
    this.type = "_case:MockFunctionExecution";
    this.functionName = functionName;
    this.arguments = new FunctionNamedArguments(invocationName, arguments);
    this.returnValue = new FunctionReturnValue(returnValue, responseName);
  }

  /**
   * Defines an example that executes a registered function with specific arguments
   * @param functionName The name of the function that will be called
   * @param invocationName The name for invocation (ie, this combination of arguments). Must be unique to this specific combination of arguments
   * @param arguments The arguments expected by this function. This should be an array containing the expectations for each parameter
   * @param returnValue The return value of this function.
   */
  public WillCallFunctionWithNamedArguments(
    @NotNull final String functionName,
    @NotNull final String invocationName,
    @NotNull final List<Object> arguments,
    @Nullable final Object returnValue
  ) {
    this(functionName, invocationName, arguments, returnValue, null);
  }
}
