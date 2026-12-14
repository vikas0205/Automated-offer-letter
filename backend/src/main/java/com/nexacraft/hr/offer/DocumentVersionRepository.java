package com.nexacraft.hr.offer;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DocumentVersionRepository extends JpaRepository<DocumentVersion, Long> {
    List<DocumentVersion> findByOfferLetterIdOrderByVersionNumberDesc(Long offerLetterId);
    Optional<DocumentVersion> findByOfferLetterIdAndVersionNumber(Long offerLetterId, int versionNumber);
}
