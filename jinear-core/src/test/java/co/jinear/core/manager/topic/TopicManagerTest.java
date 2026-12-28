package co.jinear.core.manager.topic;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.topic.TopicInitializeVoConverter;
import co.jinear.core.converter.topic.TopicUpdateVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.request.topic.TopicInitializeRequest;
import co.jinear.core.model.request.topic.TopicUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.topic.TopicResponse;
import co.jinear.core.model.vo.topic.TopicDeleteVo;
import co.jinear.core.model.vo.topic.TopicInitializeVo;
import co.jinear.core.model.vo.topic.TopicUpdateVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.topic.TopicActivityService;
import co.jinear.core.service.topic.TopicInitializeService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.service.topic.TopicUpdateService;
import co.jinear.core.validator.common.ColorValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TopicManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TOPIC_ID = "topic-1";
    private static final String INVALID_COLOR_MESSAGE = "common.error.invalid-color";
    private static final String INVALID_TAG_MESSAGE = "topic.tag-invalid";

    @Mock
    private TopicInitializeService topicInitializeService;
    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private TopicUpdateService topicUpdateService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private ColorValidator colorValidator;
    @Mock
    private TopicInitializeVoConverter topicInitializeVoConverter;
    @Mock
    private TopicUpdateVoConverter topicUpdateVoConverter;
    @Mock
    private TopicActivityService topicActivityService;

    private TopicManager topicManager;

    @BeforeEach
    void setUp() {
        topicManager = new TopicManager(
                topicInitializeService,
                topicRetrieveService,
                topicUpdateService,
                sessionInfoService,
                workspaceValidator,
                projectAccessValidator,
                colorValidator,
                topicInitializeVoConverter,
                topicUpdateVoConverter,
                topicActivityService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_retrieve_topic_after_workspace_and_project_access_checks() {
        TopicDto topicDto = buildTopic();
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);

        TopicResponse response = topicManager.retrieveTopic(TOPIC_ID);

        assertThat(response.getTopicDto()).isSameAs(topicDto);
        InOrder inOrder = Mockito.inOrder(workspaceValidator, projectAccessValidator);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_topic_without_project_access() {
        TopicDto topicDto = buildTopic();
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> topicManager.retrieveTopic(TOPIC_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_retrieve_topic_by_tag_after_access_checks() {
        TopicDto topicDto = buildTopic();
        when(topicRetrieveService.retrieveByTag(PROJECT_ID, WORKSPACE_ID, "be")).thenReturn(topicDto);

        TopicResponse response = topicManager.retrieveTopicByTag(PROJECT_ID, WORKSPACE_ID, "be");

        assertThat(response.getTopicDto()).isSameAs(topicDto);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_topic_by_tag_without_workspace_access() {
        TopicDto topicDto = buildTopic();
        when(topicRetrieveService.retrieveByTag(PROJECT_ID, WORKSPACE_ID, "be")).thenReturn(topicDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> topicManager.retrieveTopicByTag(PROJECT_ID, WORKSPACE_ID, "be"))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectAccessValidator);
    }

    @ParameterizedTest
    @ValueSource(strings = {"QA-1", "qa 1", "ÇAY", "a_b", "abcdefghijklmnopq", ""})
    void should_refuse_initialize_when_tag_is_not_one_to_sixteen_letters_and_digits(String tag) {
        TopicInitializeRequest request = buildInitializeRequest(tag);

        assertThatThrownBy(() -> topicManager.initializeTopic(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_TAG_MESSAGE);

        verifyNoInteractions(colorValidator, topicInitializeVoConverter, topicInitializeService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"QA1", "a", "abcdefghijklmnop"})
    void should_initialize_topic_when_tag_is_letters_and_digits(String tag) {
        TopicInitializeRequest request = buildInitializeRequest(tag);
        request.setColor("FF6600");
        TopicInitializeVo topicInitializeVo = new TopicInitializeVo();
        TopicDto topicDto = buildTopic();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(topicInitializeVoConverter.map(request, ACCOUNT_ID)).thenReturn(topicInitializeVo);
        when(topicInitializeService.initializeTopic(topicInitializeVo)).thenReturn(topicDto);

        TopicResponse response = topicManager.initializeTopic(request);

        assertThat(response.getTopicDto()).isSameAs(topicDto);
        InOrder inOrder = Mockito.inOrder(workspaceValidator, projectAccessValidator, colorValidator, topicInitializeVoConverter, topicInitializeService, topicActivityService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(colorValidator).validateHexColorIfPresent("FF6600");
        inOrder.verify(topicInitializeVoConverter).map(request, ACCOUNT_ID);
        inOrder.verify(topicInitializeService).initializeTopic(topicInitializeVo);
        inOrder.verify(topicActivityService).initializeTopicInitializedActivity(ACCOUNT_ID, SESSION_ID, topicDto);
    }

    @Test
    void should_refuse_initialize_when_color_is_not_hex() {
        TopicInitializeRequest request = buildInitializeRequest("QATWO");
        request.setColor("ZZZZZZ");
        doThrow(new BusinessException(INVALID_COLOR_MESSAGE)).when(colorValidator).validateHexColorIfPresent("ZZZZZZ");

        assertThatThrownBy(() -> topicManager.initializeTopic(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_COLOR_MESSAGE);

        verifyNoInteractions(topicInitializeVoConverter, topicInitializeService);
    }

    @Test
    void should_refuse_initialize_without_project_access() {
        TopicInitializeRequest request = buildInitializeRequest("QA1");
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> topicManager.initializeTopic(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(colorValidator, topicInitializeService);
    }

    @Test
    void should_refuse_update_when_tag_has_a_symbol() {
        TopicDto topicDto = buildTopic();
        TopicUpdateRequest request = buildUpdateRequest("QA-1");
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);

        assertThatThrownBy(() -> topicManager.updateTopic(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_TAG_MESSAGE);

        verifyNoInteractions(colorValidator, topicUpdateVoConverter, topicUpdateService);
    }

    @Test
    void should_skip_tag_check_when_update_has_no_tag() {
        TopicDto topicDto = buildTopic();
        TopicUpdateRequest request = buildUpdateRequest(null);
        request.setName("Renamed");
        TopicUpdateVo topicUpdateVo = new TopicUpdateVo();
        TopicDto updatedTopicDto = buildTopic();
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);
        when(topicUpdateVoConverter.map(request)).thenReturn(topicUpdateVo);
        when(topicUpdateService.updateTopic(topicUpdateVo)).thenReturn(updatedTopicDto);

        TopicResponse response = topicManager.updateTopic(request);

        assertThat(response.getTopicDto()).isSameAs(updatedTopicDto);
        verify(colorValidator).validateHexColorIfPresent(null);
    }

    @Test
    void should_update_topic_with_valid_tag_after_access_checks() {
        TopicDto topicDto = buildTopic();
        TopicUpdateRequest request = buildUpdateRequest("QA1");
        TopicUpdateVo topicUpdateVo = new TopicUpdateVo();
        TopicDto updatedTopicDto = buildTopic();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);
        when(topicUpdateVoConverter.map(request)).thenReturn(topicUpdateVo);
        when(topicUpdateService.updateTopic(topicUpdateVo)).thenReturn(updatedTopicDto);

        TopicResponse response = topicManager.updateTopic(request);

        assertThat(response.getTopicDto()).isSameAs(updatedTopicDto);
        InOrder inOrder = Mockito.inOrder(workspaceValidator, projectAccessValidator, topicUpdateVoConverter, topicUpdateService, topicActivityService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(topicUpdateVoConverter).map(request);
        inOrder.verify(topicUpdateService).updateTopic(topicUpdateVo);
        inOrder.verify(topicActivityService).initializeTopicNameTagAndColorChangedActivities(ACCOUNT_ID, SESSION_ID, topicDto, updatedTopicDto);
    }

    @Test
    void should_refuse_update_when_color_is_not_hex() {
        TopicDto topicDto = buildTopic();
        TopicUpdateRequest request = buildUpdateRequest(null);
        request.setColor("#FF6600");
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);
        doThrow(new BusinessException(INVALID_COLOR_MESSAGE)).when(colorValidator).validateHexColorIfPresent("#FF6600");

        assertThatThrownBy(() -> topicManager.updateTopic(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_COLOR_MESSAGE);

        verifyNoInteractions(topicUpdateVoConverter, topicUpdateService);
    }

    @Test
    void should_refuse_update_without_project_access() {
        TopicDto topicDto = buildTopic();
        TopicUpdateRequest request = buildUpdateRequest("QA1");
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> topicManager.updateTopic(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(topicUpdateVoConverter, topicUpdateService);
    }

    @Test
    void should_delete_topic_with_current_account_as_responsible_and_initialize_activity() {
        TopicDto topicDto = buildTopic();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);

        BaseResponse response = topicManager.deleteTopic(TOPIC_ID);

        assertThat(response).isNotNull();
        ArgumentCaptor<TopicDeleteVo> voCaptor = ArgumentCaptor.forClass(TopicDeleteVo.class);
        verify(topicUpdateService).deleteTopic(voCaptor.capture());
        TopicDeleteVo topicDeleteVo = voCaptor.getValue();
        assertThat(topicDeleteVo.getTopicId()).isEqualTo(TOPIC_ID);
        assertThat(topicDeleteVo.getResponsibleAccountId()).isEqualTo(ACCOUNT_ID);
        verify(topicActivityService).initializeTopicDeletedActivity(ACCOUNT_ID, SESSION_ID, topicDto);
    }

    @Test
    void should_refuse_delete_without_project_access() {
        TopicDto topicDto = buildTopic();
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> topicManager.deleteTopic(TOPIC_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(topicUpdateService);
    }

    private TopicDto buildTopic() {
        TopicDto topicDto = new TopicDto();
        topicDto.setTopicId(TOPIC_ID);
        topicDto.setWorkspaceId(WORKSPACE_ID);
        topicDto.setProjectId(PROJECT_ID);
        return topicDto;
    }

    private TopicInitializeRequest buildInitializeRequest(String tag) {
        TopicInitializeRequest request = new TopicInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(PROJECT_ID);
        request.setName("QA Topic");
        request.setTag(tag);
        return request;
    }

    private TopicUpdateRequest buildUpdateRequest(String tag) {
        TopicUpdateRequest request = new TopicUpdateRequest();
        request.setTopicId(TOPIC_ID);
        request.setTag(tag);
        return request;
    }
}
