package ch.toto.interviewprep.reqres;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * <a href="https://reqres.in/blog/free-apis-to-practice-api-testing">10 Free Public APIs to Practice API Testing (with Projects)</a>
 */
@Component
public class ReqresClient {

    private static final String USERS_URL = "https://reqres.in/api/users?page={page}";

    private final RestTemplate restTemplate;
    private final String apiKey;

    @Autowired
    public ReqresClient(@Value("${reqres.api-key:}") String apiKey) {
        this(new RestTemplate(), apiKey);
    }

    ReqresClient(RestTemplate restTemplate, String apiKey) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
    }

    /** Non-2xx responses surface as {@link org.springframework.web.client.RestClientResponseException}. */
    public ReqresUserPage getUsers(int page) {
        HttpHeaders headers = new HttpHeaders();
        if (!apiKey.isBlank()) {
            headers.set("x-api-key", apiKey);
        }
        return restTemplate
                .exchange(USERS_URL, HttpMethod.GET, new HttpEntity<>(headers), ReqresUserPage.class, page)
                .getBody();
    }
}
