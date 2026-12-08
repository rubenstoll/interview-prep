package ch.toto.interviewprep.tx;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimRepository extends JpaRepository<ClaimEntity, Long> {
    boolean existsByReference(String reference);
}
