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

    public TopicDto retrieveByTag(String teamId, String workspaceId, String tag) {
        return topicRepository.findByTeamIdAndWorkspaceIdAndTagAndPassiveIdIsNull(teamId, workspaceId, tag)
                .map(topicDtoConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public Page<TopicDto> retrieveProjectTopics(String teamId, int page) {
        log.info("Retrieve project topic page has started. teamId: {}, page: {}", teamId, page);
        return topicRepository.findAllByTeamIdAndPassiveIdIsNullOrderByCreatedDateDesc(teamId, PageRequest.of(page, PAGE_SIZE))
                .map(topicDtoConverter::map);
    }

    public List<TopicDto> retrieveAllProjectTopics(String teamId) {
        log.info("Retrieve all project topics has started. teamId: {}", teamId);
        return topicRepository.findAllByTeamIdAndPassiveIdIsNullOrderByCreatedDateAsc(teamId)
                .stream()
                .map(topicDtoConverter::map)
                .toList();
    }

    public List<TopicDto> retrieveProjectTopics(String teamId, List<String> topicIds) {
        log.info("Retrieve project topics has started. teamId: {}, topicIds: {}", teamId, NormalizeHelper.listToString(topicIds));
        return topicRepository.findAllByTeamIdAndTopicIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(teamId, topicIds)
                .stream()
                .map(topicDtoConverter::map)
                .toList();
    }

    public Map<String, List<TopicDto>> retrieveTopicsOfProjectsGroupedByProjectId(String workspaceId, List<String> teamIds) {
        log.info("Retrieve topics of projects grouped by project id has started. workspaceId: {}, teamIds: {}", workspaceId, NormalizeHelper.listToString(teamIds));
        Map<String, List<TopicDto>> topicDtoListGroupedByTeamId = topicRepository.findAllByWorkspaceIdAndTeamIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(workspaceId, teamIds)
                .stream()
                .map(topicDtoConverter::map)
                .collect(Collectors.groupingBy(TopicDto::getTeamId, HashMap::new, Collectors.toList()));
        teamIds.forEach(teamId -> topicDtoListGroupedByTeamId.putIfAbsent(teamId, List.of()));
        return topicDtoListGroupedByTeamId;
    }

    public List<TopicDto> searchProjectTopics(String workspaceId, String teamId, String nameOrTag) {
        log.info("Search project topics has started. workspaceId: {}, teamId: {}, nameOrTag: {}", workspaceId, teamId, nameOrTag);
        return topicSearchRepository.filterBy(workspaceId, teamId, nameOrTag)
                .stream()
                .map(topicDtoConverter::map)
                .toList();
    }

    public long countActiveTopicsOfProject(String teamId) {
        return topicRepository.countAllByTeamIdAndPassiveIdIsNull(teamId);
    }

    public void validateTagNotExists(String workspaceId, String tag) {
        boolean exists = topicRepository.countAllByWorkspaceIdAndTagIgnoreCaseAndPassiveIdIsNull(
                workspaceId, tag) > 0L;
        if (exists) {
            throw new BusinessException("topic.init.tag-exists");
        }
    }
}
