package dev.skillpath.gap;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

interface GapAdjustmentRepository extends JpaRepository<GapAdjustmentEntity, GapAdjustmentEntity.Key> {

	List<GapAdjustmentEntity> findByIdProfileId(long profileId);

	@Transactional
	void deleteByIdProfileId(long profileId);
}
