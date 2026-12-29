package io.contract_testing.contractcase.test.httpserver.implementation;

/**
 * The health dependency of the {@link ExampleHttpServer}. State handlers replace this to control
 * the server.
 */
public interface HealthService {

  /**
   * @return true if the server is ready. When false, {@code GET /health} gives 503.
   */
  boolean ready();

  /**
   * @return the current etag, or null if there isn't one. When it equals the request's
   *     {@code if-none-match} header, {@code GET /health} gives 304.
   */
  String etag();
}
