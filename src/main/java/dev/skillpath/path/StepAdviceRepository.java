package dev.skillpath.path;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

interface StepAdviceRepository extends JpaRepository<StepAdviceEntity, StepAdviceEntity.Key> {

	List<StepAdviceEntity> findByIdProfileId(long profileId);

	@Transactional
	void deleteByIdProfileId(long profileId);
}
