package co.jinear.core.repository;

import co.jinear.core.model.entity.topic.Topic;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TopicRepository extends JpaRepository<Topic, String> {

    Long countAllByWorkspaceIdAndTagIgnoreCaseAndPassiveIdIsNull(String workspaceId, String tag);

    long countAllByProjectIdAndPassiveIdIsNull(String projectId);

    Optional<Topic> findByTopicIdAndPassiveIdIsNull(String topicId);

    Optional<Topic> findByProjectIdAndWorkspaceIdAndTagAndPassiveIdIsNull(String projectId, String workspaceId, String tag);

    Page<Topic> findAllByNameContainingAndOwnerIdAndPassiveIdIsNullOrderByCreatedDateAsc(String name, String ownerId, Pageable pageable);

    Page<Topic> findAllByNameContainingAndProjectIdAndPassiveIdIsNullOrderByCreatedDateAsc(String name, String projectId, Pageable pageable);

    Page<Topic> findAllByProjectIdAndPassiveIdIsNullOrderByCreatedDateDesc(String projectId, Pageable pageable);

    List<Topic> findAllByProjectIdAndPassiveIdIsNullOrderByCreatedDateAsc(String projectId);

    List<Topic> findAllByProjectIdAndTopicIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(String projectId, List<String> topicId);

    List<Topic> findAllByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(String workspaceId, List<String> projectIds);
}
