package dev.skillpath.progress;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface CompletionRepository extends JpaRepository<CompletionEntity, CompletionEntity.Key> {

	List<CompletionEntity> findByIdProfileId(long profileId);
}
