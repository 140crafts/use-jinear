package co.jinear.core.controller.topic;

import co.jinear.core.manager.topic.TopicListingManager;
import co.jinear.core.model.request.topic.RetrieveTopicListRequest;
import co.jinear.core.model.response.topic.TopicListingResponse;
import co.jinear.core.model.response.topic.TopicSearchResponse;
import co.jinear.core.model.response.topic.TopicsGroupedByProjectIdResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/topic/list")
public class TopicListingController {

    private final TopicListingManager topicListingManager;

    @GetMapping("/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public TopicListingResponse retrieveProjectTopics(@PathVariable String projectId, @RequestParam(required = false, defaultValue = "0") Integer page) {
        return topicListingManager.retrieveProjectTopics(projectId, page);
    }

    @PostMapping("/{projectId}/retrieve-exact")
    @ResponseStatus(HttpStatus.OK)
    public TopicSearchResponse retrieveExactProjectTopics(@PathVariable String projectId, @RequestBody RetrieveTopicListRequest retrieveTopicListRequest) {
        return topicListingManager.retrieveProjectExactTopics(projectId, retrieveTopicListRequest);
    }

    @GetMapping("/{projectId}/search")
    @ResponseStatus(HttpStatus.OK)
    public TopicSearchResponse searchProjectTopics(@PathVariable String projectId, @RequestParam(required = false, defaultValue = "") String nameOrTag) {
        return topicListingManager.searchProjectTopics(projectId, nameOrTag);
    }

    @GetMapping("/project-memberships/{workspaceId}")
    @ResponseStatus(HttpStatus.OK)
    public TopicsGroupedByProjectIdResponse retrieveTopicsOfAccountActiveProjectsInWorkspaceGroupedByProjectId(@PathVariable String workspaceId) {
        return topicListingManager.retrieveTopicsOfAccountActiveProjectsInWorkspaceGroupedByProjectId(workspaceId);
    }
}
