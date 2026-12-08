package ch.toto.interviewprep.tx;

import jakarta.persistence.*;

@Entity
public class ClaimEntity {
    @Id @GeneratedValue
    private Long id;
    private String reference;

    protected ClaimEntity() {}

    public ClaimEntity(String reference) { this.reference = reference; }

    public Long getId() { return id; }
    public String getReference() { return reference; }
}
