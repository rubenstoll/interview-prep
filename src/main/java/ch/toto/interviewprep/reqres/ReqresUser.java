package ch.toto.interviewprep.reqres;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ReqresUser(
        long id,
        String email,
        @JsonProperty("first_name") String firstName,
        @JsonProperty("last_name") String lastName,
        String avatar) {
}
