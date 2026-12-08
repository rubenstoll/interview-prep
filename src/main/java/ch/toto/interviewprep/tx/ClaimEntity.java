package ch.toto.interviewprep.tx;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import lombok.Getter;

@Getter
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

}
