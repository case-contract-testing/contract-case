package io.contract_testing.contractcase.test.httpclient.implementation;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.apache.http.client.fluent.Request;

/**
 * The example HTTP API client: the code under test for the HC cases, and the trigger target when
 * verifying HS contracts.
 */
public class YourApiClient {

  private static final String SERVER_NOT_READY = "The server is not ready";

  private final ObjectMapper mapper = new ObjectMapper();
  private final String baseUrl;
  private final String bearerToken;

  /**
   * Creates a client that sends no authorization header.
   *
   * @param baseUrl the base URL of the API
   */
  public YourApiClient(String baseUrl) {
    this(baseUrl, null);
  }

  /**
   * Creates a client that sends {@code authorization: Bearer <token>} on every request.
   *
   * @param baseUrl     the base URL of the API
   * @param bearerToken the bearer token, or null to send no authorization header
   */
  public YourApiClient(String baseUrl, String bearerToken) {
    this.baseUrl = baseUrl;
    this.bearerToken = bearerToken;
  }

  private Request get(String path) {
    var request = Request.Get(this.baseUrl + path).addHeader("Accept", "application/json");
    if (bearerToken != null) {
      request.addHeader("Authorization", "Bearer " + bearerToken);
    }
    return request;
  }

  public String getHealth() throws IOException {
    return get("/health")
        .execute().handleResponse(httpResponse -> {
          try {
            if (httpResponse.getStatusLine().getStatusCode() >= 400) {
              throw new RuntimeException(SERVER_NOT_READY);
            }

            return mapper.readValue(httpResponse.getEntity().getContent(), Health.class)
                .getStatus();
          } catch (JsonMappingException e) {
            throw new IOException(e);
          }
        });
  }

  public String getHealthIfNoneMatch(String etag) throws IOException {
    return get("/health")
        .addHeader("If-None-Match", etag)
        .execute().handleResponse(httpResponse -> {
          try {
            if (httpResponse.getStatusLine().getStatusCode() == 304) {
              return "not-modified";
            }
            if (httpResponse.getStatusLine().getStatusCode() >= 400) {
              throw new RuntimeException(SERVER_NOT_READY);
            }
            return mapper.readValue(httpResponse.getEntity().getContent(), Health.class)
                .getStatus();
          } catch (JsonMappingException e) {
            throw new IOException(e);
          }
        });
  }

  public User getUser(String id) throws IOException {
    return get("/users/" + id)
        .execute().handleResponse(httpResponse -> {
          try {
            if (httpResponse.getStatusLine().getStatusCode() == 404) {
              throw new UserNotFoundException();
            }
            if (httpResponse.getStatusLine().getStatusCode() >= 400) {
              throw new RuntimeException(SERVER_NOT_READY);
            }

            return mapper.readValue(httpResponse.getEntity().getContent(), User.class);
          } catch (JsonMappingException e) {
            throw new IOException(e);
          }
        });
  }

  public List<String> getUserTags(String id) throws IOException {
    return get("/users/" + id + "/tags")
        .execute().handleResponse(httpResponse -> {
          try {
            if (httpResponse.getStatusLine().getStatusCode() == 404) {
              throw new UserNotFoundException();
            }
            if (httpResponse.getStatusLine().getStatusCode() >= 400) {
              throw new RuntimeException(SERVER_NOT_READY);
            }

            Map<String, List<String>> body = mapper.readValue(
                httpResponse.getEntity().getContent(),
                new TypeReference<>() {
                }
            );
            return body.get("tags");
          } catch (JsonMappingException e) {
            throw new IOException(e);
          }
        });
  }

  public User getUserQuery(String id) throws IOException {
    return get("/users?id=" + id)
        .execute().handleResponse(httpResponse -> {
          try {
            if (httpResponse.getStatusLine().getStatusCode() == 404) {
              throw new UserNotFoundException();
            }
            if (httpResponse.getStatusLine().getStatusCode() >= 400) {
              throw new RuntimeException(SERVER_NOT_READY);
            }

            return mapper.readValue(httpResponse.getEntity().getContent(), User.class);
          } catch (JsonMappingException e) {
            throw new IOException(e);
          }
        });
  }
}
