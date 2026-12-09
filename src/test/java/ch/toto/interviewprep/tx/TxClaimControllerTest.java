package ch.toto.interviewprep.tx;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Real service and H2, so the rollback is actually verified, not just the HTTP status. */
@SpringBootTest
class TxClaimControllerTest {

    @Autowired TxClaimController controller;
    @Autowired ClaimRepository repository;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
        repository.deleteAll();
    }

    @Test
    void registerReadsBodyAndCommits() throws Exception {
        mvc.perform(post("/tx/claims").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reference":"B1"}"""))
                .andExpect(status().isCreated());
        assertTrue(repository.existsByReference("B1"));
    }

    @Test
    void registerRejectsBlankReference() throws Exception {
        mvc.perform(post("/tx/claims").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reference":""}"""))
                .andExpect(status().isBadRequest());
        assertFalse(repository.existsByReference(""));
    }

    @Test
    void runtimeFailureIs500AndRolledBack() throws Exception {
        mvc.perform(post("/tx/claims/A1/runtime-failure")).andExpect(status().isInternalServerError());
        assertFalse(repository.existsByReference("A1"));
    }

    @Test
    void checkedFailureIs422AndRolledBack() throws Exception {
        mvc.perform(post("/tx/claims/A2/checked-failure")).andExpect(status().isUnprocessableEntity());
        assertFalse(repository.existsByReference("A2"));
    }

    @Test
    void auditRowSurvivesRollback() throws Exception {
        mvc.perform(post("/tx/claims/A3/audit-then-fail")).andExpect(status().isInternalServerError());
        assertFalse(repository.existsByReference("A3"));
        assertTrue(repository.existsByReference("AUDIT-A3"));
    }
}
