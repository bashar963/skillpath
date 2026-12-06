package dev.skillpath.path;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface StepAdviceRepository extends JpaRepository<StepAdviceEntity, StepAdviceEntity.Key> {

	List<StepAdviceEntity> findByIdProfileId(long profileId);

	void deleteByIdProfileId(long profileId);
}
