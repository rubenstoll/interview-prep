package ch.toto.interviewprep.tx;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class ClaimEntity {
    @Id
    @GeneratedValue
    private Long id;
    private String reference;

    protected ClaimEntity() {
    }

    public ClaimEntity(String reference) {
        this.reference = reference;
    }

    // Explicit getters: Lombok's annotation processor does not run with the current Maven setup (Java 25).
    public Long getId() { return id; }

    public String getReference() { return reference; }

}
