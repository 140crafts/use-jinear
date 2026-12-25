package co.jinear.core.controller.topic;

import co.jinear.core.manager.topic.TopicListingManager;
import co.jinear.core.model.request.topic.RetrieveTopicListRequest;
import co.jinear.core.model.response.topic.TopicListingResponse;
import co.jinear.core.model.response.topic.TopicSearchResponse;
import co.jinear.core.model.response.topic.TopicsGroupedByTeamIdResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/topic/list")
public class TopicListingController {

    private final TopicListingManager topicListingManager;

    @GetMapping("/{teamId}")
    @ResponseStatus(HttpStatus.OK)
    public TopicListingResponse retrieveProjectTopics(@PathVariable String teamId, @RequestParam(required = false, defaultValue = "0") Integer page) {
        return topicListingManager.retrieveProjectTopics(teamId, page);
    }

    @PostMapping("/{teamId}/retrieve-exact")
    @ResponseStatus(HttpStatus.OK)
    public TopicSearchResponse retrieveExactTeamTopics(@PathVariable String teamId, @RequestBody RetrieveTopicListRequest retrieveTopicListRequest) {
        return topicListingManager.retrieveProjectExactTopics(teamId, retrieveTopicListRequest);
    }

    @GetMapping("/{teamId}/search")
    @ResponseStatus(HttpStatus.OK)
    public TopicSearchResponse searchProjectTopics(@PathVariable String teamId, @RequestParam(required = false, defaultValue = "") String nameOrTag) {
        return topicListingManager.searchProjectTopics(teamId, nameOrTag);
    }

    @GetMapping("/team-memberships/{workspaceId}")
    @ResponseStatus(HttpStatus.OK)
    public TopicsGroupedByTeamIdResponse retrieveTopicsOfAccountActiveProjectsInWorkspaceGroupedByProjectId(@PathVariable String workspaceId) {
        return topicListingManager.retrieveTopicsOfAccountActiveProjectsInWorkspaceGroupedByProjectId(workspaceId);
    }
}
