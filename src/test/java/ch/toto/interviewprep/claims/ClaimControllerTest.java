package ch.toto.interviewprep.claims;

import ch.toto.interviewprep.claims.ClaimController;
import ch.toto.interviewprep.claims.ClaimIntakeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web layer only: routing, validation, status codes. */
class
ClaimControllerTest {

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        var service = new ClaimIntakeService(policy -> false);
        mvc = MockMvcBuilders.standaloneSetup(new ClaimController(service)).build();
    }

    @Test
    void createsClaim() throws Exception {
        mvc.perform(post("/claims").header("Idempotency-Key", "k1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"policyNumber":"P-1","amount":50}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AUTO_APPROVED"));
    }

    @Test
    void rejectsNegativeAmount() throws Exception {
        mvc.perform(post("/claims").header("Idempotency-Key", "k2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"policyNumber":"P-1","amount":-1}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownClaimIs404() throws Exception {
        mvc.perform(get("/claims/nope")).andExpect(status().isNotFound());
    }
}
