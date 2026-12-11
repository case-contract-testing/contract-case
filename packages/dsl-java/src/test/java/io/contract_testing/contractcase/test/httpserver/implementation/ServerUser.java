package io.contract_testing.contractcase.test.httpserver.implementation;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * A user, as the example server stores it.
 *
 * @param userId the user's ID
 * @param name   the user's name
 * @param tags   the user's tags, served by {@code GET /users/:id/tags}
 */
public record ServerUser(
    @JsonProperty("userId") String userId,
    @JsonProperty("name") String name,
    @JsonIgnore List<String> tags) {

  public ServerUser(String userId, String name, List<String> tags) {
    this.userId = userId;
    this.name = name;
    this.tags = List.copyOf(tags);
  }
}
