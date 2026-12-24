package io.contract_testing.contractcase.test.httpserver.implementation;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * A user, as the example server stores it.
 *
 * @param userId the user's ID
 * @param name   the user's name
 * @param tags   the user's tags, served by {@code GET /users/:id/tags}
 * @param active whether the user is active, or null to leave it out of responses
 * @param score  the user's score, or null to leave it out of responses
 */
@JsonInclude(Include.NON_NULL)
public record ServerUser(
    @JsonProperty("userId") String userId,
    @JsonProperty("name") String name,
    @JsonIgnore List<String> tags,
    @JsonProperty("active") Boolean active,
    @JsonProperty("score") Double score) {

  public ServerUser {
    tags = List.copyOf(tags);
  }

  public ServerUser(String userId, String name, List<String> tags) {
    this(userId, name, tags, null, null);
  }
}
