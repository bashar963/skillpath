package dev.skillpath.skillgraph;

import org.springframework.data.jpa.repository.JpaRepository;

interface CustomSkillRepository extends JpaRepository<CustomSkillEntity, Integer> {
}
