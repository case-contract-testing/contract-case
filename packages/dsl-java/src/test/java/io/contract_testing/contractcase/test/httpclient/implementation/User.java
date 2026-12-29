package io.contract_testing.contractcase.test.httpclient.implementation;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
@JsonSerialize
public record User(
    @JsonProperty("userId") String userId,
    @JsonProperty("name") String name,
    @JsonProperty("tags") List<String> tags,
    @JsonProperty("active") Boolean active,
    @JsonProperty("score") Double score) {

  public User(String userId, String name, List<String> tags) {
    this(userId, name, tags, null, null);
  }
}
