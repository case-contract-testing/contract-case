package io.contract_testing.contractcase.test.httpserver.implementation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The example HTTP server: the code under test for the HTTP-SD cases, and for verifying HTTP client contracts.
 * <p>
 * Its dependencies are injected, so that state handlers can control it.
 * <ul>
 *   <li>{@code GET /health}: 503 {@code {"status":"down"}} when not ready; 304 when the
 *   {@code if-none-match} header equals the current etag; otherwise 200 {@code {"status":"up"}}.
 *   An {@code authorization} header that isn't a bearer token or basic auth credentials gives
 *   401.</li>
 *   <li>{@code GET /users?id=<id>} and {@code GET /users/<id>}: the user, or 404.</li>
 *   <li>{@code POST /users}: creates a user, and gives 201 and the new user.</li>
 *   <li>{@code GET /users/<id>/tags}: {@code {"tags": [...]}}, or 404.</li>
 * </ul>
 */
public final class ExampleHttpServer implements AutoCloseable {

  private static final Pattern USER_PATH = Pattern.compile("^/users/([^/]+)$");
  private static final Pattern USER_TAGS_PATH = Pattern.compile("^/users/([^/]+)/tags$");

  private final ObjectMapper mapper = new ObjectMapper();
  private final HttpServer server;
  private final ExecutorService executor;
  private final HealthService healthService;
  private final UserRepository userRepository;

  private ExampleHttpServer(int port, HealthService healthService,
      UserRepository userRepository) throws IOException {
    this.healthService = healthService;
    this.userRepository = userRepository;
    this.server = HttpServer.create(new InetSocketAddress(port), 0);
    this.executor = Executors.newFixedThreadPool(4);
    this.server.setExecutor(executor);
    this.server.createContext("/", this::handle);
  }

  /**
   * Starts the server, listening on all interfaces.
   *
   * @param port           the port to listen on
   * @param healthService  the health dependency
   * @param userRepository the user repository dependency
   * @return the running server. Close it to stop it.
   * @throws IOException if the server can't listen on the port
   */
  public static ExampleHttpServer start(int port, HealthService healthService,
      UserRepository userRepository) throws IOException {
    var exampleServer = new ExampleHttpServer(port, healthService, userRepository);
    exampleServer.server.start();
    return exampleServer;
  }

  @Override
  public void close() {
    server.stop(0);
    executor.shutdownNow();
  }

  private void handle(HttpExchange exchange) throws IOException {
    try (exchange) {
      var path = exchange.getRequestURI().getPath();
      if ("POST".equals(exchange.getRequestMethod()) && "/users".equals(path)) {
        createUser(exchange);
        return;
      }
      if (!"GET".equals(exchange.getRequestMethod())) {
        sendEmpty(exchange, 405);
        return;
      }
      if ("/health".equals(path)) {
        health(exchange);
        return;
      }
      if ("/users".equals(path)) {
        var id = queryParameter(exchange, "id");
        if (id == null) {
          sendEmpty(exchange, 400);
          return;
        }
        user(exchange, id);
        return;
      }
      Matcher userMatch = USER_PATH.matcher(path);
      if (userMatch.matches()) {
        user(exchange, userMatch.group(1));
        return;
      }
      Matcher tagsMatch = USER_TAGS_PATH.matcher(path);
      if (tagsMatch.matches()) {
        userTags(exchange, tagsMatch.group(1));
        return;
      }
      sendEmpty(exchange, 404);
    } catch (RuntimeException e) {
      sendEmpty(exchange, 500);
    }
  }

  private void health(HttpExchange exchange) throws IOException {
    var authorization = exchange.getRequestHeaders().getFirst("authorization");
    if (authorization != null
        && !authorization.startsWith("Bearer ")
        && !isBasicAuth(authorization)) {
      sendEmpty(exchange, 401);
      return;
    }
    if (!healthService.ready()) {
      sendJson(exchange, 503, Map.of("status", "down"));
      return;
    }
    var etag = healthService.etag();
    if (etag != null) {
      // Conditional GET: if the client already has the current etag,
      // tell them it hasn't changed rather than re-sending the body.
      if (etag.equals(exchange.getRequestHeaders().getFirst("if-none-match"))) {
        sendEmpty(exchange, 304);
        return;
      }
      exchange.getResponseHeaders().set("ETag", etag);
    }
    sendJson(exchange, 200, Map.of("status", "up"));
  }

  private void user(HttpExchange exchange, String id) throws IOException {
    var user = userRepository.get(id);
    if (user == null) {
      sendEmpty(exchange, 404);
      return;
    }
    sendJson(exchange, 200, user);
  }

  private void createUser(HttpExchange exchange) throws IOException {
    var body = mapper.readTree(exchange.getRequestBody());
    if (!body.path("name").isTextual()) {
      sendEmpty(exchange, 400);
      return;
    }
    try {
      if (body.has("avatar")) {
        Base64.getDecoder().decode(body.get("avatar").asText());
      }
      if (body.has("preferences")) {
        mapper.readTree(body.get("preferences").asText());
      }
    } catch (IllegalArgumentException | JsonProcessingException e) {
      // They must be a base64 string and a JSON string
      sendEmpty(exchange, 400);
      return;
    }
    sendJson(exchange, 201, userRepository.create(body.get("name").asText()));
  }

  private static boolean isBasicAuth(String authorization) {
    if (!authorization.startsWith("Basic ")) {
      return false;
    }
    try {
      var credentials = Base64.getDecoder().decode(authorization.substring("Basic ".length()));
      return new String(credentials, StandardCharsets.UTF_8).contains(":");
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  private void userTags(HttpExchange exchange, String id) throws IOException {
    var user = userRepository.get(id);
    if (user == null) {
      sendEmpty(exchange, 404);
      return;
    }
    sendJson(exchange, 200, Map.of("tags", user.tags()));
  }

  private static String queryParameter(HttpExchange exchange, String name) {
    var query = exchange.getRequestURI().getRawQuery();
    if (query == null) {
      return null;
    }
    for (var pair : query.split("&")) {
      var parts = pair.split("=", 2);
      if (URLDecoder.decode(parts[0], StandardCharsets.UTF_8).equals(name)) {
        return parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
      }
    }
    return null;
  }

  private void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
    var bytes = mapper.writeValueAsBytes(body);
    exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
    exchange.sendResponseHeaders(status, bytes.length);
    try (OutputStream out = exchange.getResponseBody()) {
      out.write(bytes);
    }
  }

  private static void sendEmpty(HttpExchange exchange, int status) throws IOException {
    // -1 means no response body
    exchange.sendResponseHeaders(status, -1);
  }
}
