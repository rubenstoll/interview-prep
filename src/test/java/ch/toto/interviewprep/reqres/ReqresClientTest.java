package ch.toto.interviewprep.reqres;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ReqresClientTest {

    private final RestTemplate restTemplate = new RestTemplate();
    private final MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
    private final ReqresClient client = new ReqresClient(restTemplate, "test-key");

    @Test
    void getUsersSendsApiKeyAndMapsResponse() {
        server.expect(requestTo("https://reqres.in/api/users?page=2"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("x-api-key", "test-key"))
                .andRespond(withSuccess("""
                        {"page":2,"per_page":6,"total":12,"total_pages":2,
                         "data":[{"id":7,"email":"michael.lawson@reqres.in",
                                  "first_name":"Michael","last_name":"Lawson",
                                  "avatar":"https://reqres.in/img/faces/7-image.jpg"}],
                         "support":{"url":"x","text":"y"}}
                        """, MediaType.APPLICATION_JSON));

        ReqresUserPage result = client.getUsers(2);

        assertThat(result.perPage()).isEqualTo(6);
        assertThat(result.totalPages()).isEqualTo(2);
        assertThat(result.data()).singleElement().satisfies(user -> {
            assertThat(user.id()).isEqualTo(7);
            assertThat(user.firstName()).isEqualTo("Michael");
            assertThat(user.lastName()).isEqualTo("Lawson");
        });
        server.verify();
    }

    @Test
    void getUsersThrowsOnUnauthorized() {
        server.expect(requestTo("https://reqres.in/api/users?page=1"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> client.getUsers(1))
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
        server.verify();
    }
}
