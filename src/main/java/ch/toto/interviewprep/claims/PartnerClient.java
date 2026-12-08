package ch.toto.interviewprep.claims;

/** The external system. In tests it is mocked. */
public interface PartnerClient {
    boolean isSuspicious(String policyNumber);
}
