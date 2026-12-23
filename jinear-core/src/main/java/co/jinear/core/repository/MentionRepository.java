package co.jinear.core.repository;

import co.jinear.core.model.entity.mention.Mention;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MentionRepository extends JpaRepository<Mention, String> {
}
