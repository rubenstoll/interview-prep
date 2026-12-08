package ch.toto.interviewprep.claims;

import org.springframework.stereotype.Component;

@Component
public class StubPartnerClient implements PartnerClient {
    @Override
    public boolean isSuspicious(String policyNumber) {
        return policyNumber.startsWith("X");
    }
}
