package io.contract_testing.contractcase.test.function.verification;

/**
 * The plain custom error fixture: an exception with a message only.
 */
public class CustomException extends Exception {

  public CustomException(String message) {
    super(message);
  }
}
