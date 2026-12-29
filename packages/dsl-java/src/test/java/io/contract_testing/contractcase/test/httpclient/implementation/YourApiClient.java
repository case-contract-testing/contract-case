package io.contract_testing.contractcase.test.httpclient.implementation;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.http.HttpResponse;
import org.apache.http.client.fluent.Request;
import org.apache.http.entity.ContentType;

/**
 * The example HTTP API client: the code under test for the HTTP-CD cases, and the trigger target when
 * verifying HTTP server contracts.
 */
public class YourApiClient {

  private static final String SERVER_NOT_READY = "The server is not ready";

  private final ObjectMapper mapper = new ObjectMapper();
  private final String baseUrl;
  private final String authorization;

  private YourApiClient(String baseUrl, AuthorizationHeader authorization) {
    this.baseUrl = baseUrl;
    this.authorization = authorization.value();
  }

  private record AuthorizationHeader(String value) {

  }

  /**
   * Creates a client that sends no authorization header.
   *
   * @param baseUrl the base URL of the API
   */
  public YourApiClient(String baseUrl) {
    this(baseUrl, new AuthorizationHeader(null));
  }

  /**
   * Creates a client that sends {@code authorization: Bearer <token>} on every request.
   *
   * @param baseUrl     the base URL of the API
   * @param bearerToken the bearer token
   */
  public YourApiClient(String baseUrl, String bearerToken) {
    this(baseUrl, new AuthorizationHeader("Bearer " + bearerToken));
  }

  /**
   * Creates a client that sends basic auth credentials on every request.
   *
   * @param baseUrl  the base URL of the API
   * @param username the username
   * @param password the password
   */
  public YourApiClient(String baseUrl, String username, String password) {
    this(baseUrl, new AuthorizationHeader("Basic " + base64(username + ":" + password)));
  }

  private static String base64(String value) {
    return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String uriEncode(String value) {
    // URLEncoder is for form data, where a space becomes a plus
    return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
  }

  private Request withHeaders(Request request) {
    request.addHeader("Accept", "application/json");
    if (authorization != null) {
      request.addHeader("Authorization", authorization);
    }
    return request;
  }

  private Request get(String path) {
    return withHeaders(Request.Get(this.baseUrl + path));
  }

  private static void requireSuccess(HttpResponse httpResponse) {
    var status = httpResponse.getStatusLine().getStatusCode();
    if (status < 200 || status > 299) {
      throw new RuntimeException(SERVER_NOT_READY);
    }
  }

  private static void requireUserFound(HttpResponse httpResponse) {
    if (httpResponse.getStatusLine().getStatusCode() == 404) {
      throw new UserNotFoundException();
    }
    requireSuccess(httpResponse);
  }

  public String getHealth() throws IOException {
    return get("/health").execute().handleResponse(httpResponse -> {
      requireSuccess(httpResponse);
      return mapper.readValue(httpResponse.getEntity().getContent(), Health.class).getStatus();
    });
  }

  public String getHealthIfNoneMatch(String etag) throws IOException {
    return get("/health").addHeader("If-None-Match", etag).execute().handleResponse(httpResponse -> {
      if (httpResponse.getStatusLine().getStatusCode() == 304) {
        return "not-modified";
      }
      requireSuccess(httpResponse);
      return mapper.readValue(httpResponse.getEntity().getContent(), Health.class).getStatus();
    });
  }

  public User getUser(String id) throws IOException {
    return getUserFrom("/users/" + uriEncode(id));
  }

  public User getUserQuery(String id) throws IOException {
    return getUserFrom("/users?id=" + uriEncode(id));
  }

  private User getUserFrom(String path) throws IOException {
    return get(path).execute().handleResponse(httpResponse -> {
      requireUserFound(httpResponse);
      return mapper.readValue(httpResponse.getEntity().getContent(), User.class);
    });
  }

  public List<String> getUserTags(String id) throws IOException {
    return get("/users/" + uriEncode(id) + "/tags").execute().handleResponse(httpResponse -> {
      requireUserFound(httpResponse);
      Map<String, List<String>> body = mapper.readValue(
          httpResponse.getEntity().getContent(),
          new TypeReference<>() {
          }
      );
      return body.get("tags");
    });
  }

  public User createUser(NewUser user) throws IOException {
    var body = new HashMap<String, String>();
    body.put("name", user.name());
    if (user.avatar() != null) {
      body.put("avatar", base64(user.avatar()));
    }
    if (user.preferences() != null) {
      body.put("preferences", mapper.writeValueAsString(user.preferences()));
    }
    return withHeaders(Request.Post(this.baseUrl + "/users"))
        // Not ContentType.APPLICATION_JSON, because that adds a charset to the header
        .bodyString(mapper.writeValueAsString(body), ContentType.create("application/json"))
        .execute().handleResponse(httpResponse -> {
          requireSuccess(httpResponse);
          return mapper.readValue(httpResponse.getEntity().getContent(), User.class);
        });
  }
}
