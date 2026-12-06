package dev.skillpath.gap;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface GapAdjustmentRepository extends JpaRepository<GapAdjustmentEntity, GapAdjustmentEntity.Key> {

	List<GapAdjustmentEntity> findByIdProfileId(long profileId);

	void deleteByIdProfileId(long profileId);
}
