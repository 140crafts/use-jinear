package co.jinear.core.service.topic;

import co.jinear.core.converter.topic.TopicDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.entity.topic.Topic;
import co.jinear.core.repository.TopicRepository;
import co.jinear.core.repository.TopicSearchRepository;
import co.jinear.core.system.NormalizeHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TopicRetrieveService {

    private final int PAGE_SIZE = 250;

    private final TopicRepository topicRepository;
    private final TopicDtoConverter topicDtoConverter;
    private final TopicSearchRepository topicSearchRepository;

    public Topic retrieveEntity(String topicId) {
        return topicRepository.findByTopicIdAndPassiveIdIsNull(topicId)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<TopicDto> retrieveOptional(String topicId) {
        return topicRepository.findByTopicIdAndPassiveIdIsNull(topicId)
                .map(topicDtoConverter::map);
    }

    public TopicDto retrieve(String topicId) {
        return retrieveOptional(topicId).orElseThrow(NotFoundException::new);
    }

    public TopicDto retrieveByTag(String projectId, String workspaceId, String tag) {
        return topicRepository.findByProjectIdAndWorkspaceIdAndTagAndPassiveIdIsNull(projectId, workspaceId, tag)
                .map(topicDtoConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public Page<TopicDto> retrieveProjectTopics(String projectId, int page) {
        log.info("Retrieve project topic page has started. projectId: {}, page: {}", projectId, page);
        return topicRepository.findAllByProjectIdAndPassiveIdIsNullOrderByCreatedDateDesc(projectId, PageRequest.of(page, PAGE_SIZE))
                .map(topicDtoConverter::map);
    }

    public List<TopicDto> retrieveAllProjectTopics(String projectId) {
        log.info("Retrieve all project topics has started. projectId: {}", projectId);
        return topicRepository.findAllByProjectIdAndPassiveIdIsNullOrderByCreatedDateAsc(projectId)
                .stream()
                .map(topicDtoConverter::map)
                .toList();
    }

    public List<TopicDto> retrieveProjectTopics(String projectId, List<String> topicIds) {
        log.info("Retrieve project topics has started. projectId: {}, topicIds: {}", projectId, NormalizeHelper.listToString(topicIds));
        return topicRepository.findAllByProjectIdAndTopicIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(projectId, topicIds)
                .stream()
                .map(topicDtoConverter::map)
                .toList();
    }

    public Map<String, List<TopicDto>> retrieveTopicsOfProjectsGroupedByProjectId(String workspaceId, List<String> projectIds) {
        log.info("Retrieve topics of projects grouped by project id has started. workspaceId: {}, projectIds: {}", workspaceId, NormalizeHelper.listToString(projectIds));
        Map<String, List<TopicDto>> topicDtoListGroupedByProjectId = topicRepository.findAllByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(workspaceId, projectIds)
                .stream()
                .map(topicDtoConverter::map)
                .collect(Collectors.groupingBy(TopicDto::getProjectId, HashMap::new, Collectors.toList()));
        projectIds.forEach(projectId -> topicDtoListGroupedByProjectId.putIfAbsent(projectId, List.of()));
        return topicDtoListGroupedByProjectId;
    }

    public List<TopicDto> searchProjectTopics(String workspaceId, String projectId, String nameOrTag) {
        log.info("Search project topics has started. workspaceId: {}, projectId: {}, nameOrTag: {}", workspaceId, projectId, nameOrTag);
        return topicSearchRepository.filterBy(workspaceId, projectId, nameOrTag)
                .stream()
                .map(topicDtoConverter::map)
                .toList();
    }

    public long countActiveTopicsOfProject(String projectId) {
        return topicRepository.countAllByProjectIdAndPassiveIdIsNull(projectId);
    }

    public void validateTagNotExists(String workspaceId, String tag) {
        boolean exists = topicRepository.countAllByWorkspaceIdAndTagIgnoreCaseAndPassiveIdIsNull(
                workspaceId, tag) > 0L;
        if (exists) {
            throw new BusinessException("topic.init.tag-exists");
        }
    }
}
