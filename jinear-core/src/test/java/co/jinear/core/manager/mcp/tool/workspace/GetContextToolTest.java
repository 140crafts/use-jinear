package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.controller.advice.McpApiAdvice;
import co.jinear.core.controller.mcp.McpController;
import co.jinear.core.converter.mcp.McpContextViewConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.manager.account.AccountContextManager;
import co.jinear.core.manager.mcp.McpManager;
import co.jinear.core.manager.mcp.McpProtocolManager;
import co.jinear.core.manager.mcp.tool.McpTestTools;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.mcp.tool.McpToolRegistry;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDisplayPreferenceDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.schema.McpSchemaNode;
import co.jinear.core.model.mcp.view.McpContextCustomFieldView;
import co.jinear.core.model.mcp.view.McpContextProjectView;
import co.jinear.core.model.mcp.view.McpContextView;
import co.jinear.core.model.mcp.view.McpContextWorkflowStatusView;
import co.jinear.core.model.mcp.view.McpContextWorkspaceView;
import co.jinear.core.model.vo.oauth.OauthAccessTokenVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.agent.AgentRetrieveService;
import co.jinear.core.system.agent.AgentTokenHelper;
import co.jinear.core.service.mcp.McpDiscoveryService;
import co.jinear.core.service.mcp.McpToolCallLogService;
import co.jinear.core.service.oauth.provider.OauthAccessTokenResolver;
import co.jinear.core.service.oauth.provider.OauthConnectionService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.service.workspace.WorkspaceDisplayPreferenceService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import co.jinear.core.system.oauth.OauthTokenHelper;
import co.jinear.core.system.util.ZonedDateHelper;
import co.jinear.core.validator.mcp.McpEnabledValidator;
import co.jinear.core.validator.mcp.McpToolScopeValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GetContextToolTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final Set<String> GRANTED_SCOPES = Set.of("workspace:read", "tasks:read");

    @Mock
    private SessionInfoService sessionInfoService;

    @Mock
    private WorkspaceValidator workspaceValidator;

    @Mock
    private AccountRetrieveService accountRetrieveService;

    @Mock
    private WorkspaceDisplayPreferenceService workspaceDisplayPreferenceService;

    @Mock
    private WorkspaceMemberListingService workspaceMemberListingService;

    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;

    @Mock
    private TopicRetrieveService topicRetrieveService;

    @Mock
    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;

    @Mock
    private McpToolCallLogService mcpToolCallLogService;

    @Mock
    private OauthTokenHelper oauthTokenHelper;

    @Mock
    private OauthConnectionService oauthConnectionService;

    private GetContextTool getContextTool;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AccountContextManager accountContextManager = new AccountContextManager(sessionInfoService, workspaceValidator,
                accountRetrieveService, workspaceDisplayPreferenceService, workspaceMemberListingService,
                projectMemberRetrieveService, topicRetrieveService, taskCustomFieldRetrieveService);
        getContextTool = new GetContextTool(accountContextManager, new McpContextViewConverter());
        mockMvc = mcpEndpointServing(getContextTool);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_workspace_read_scope() {
        McpToolDefinition definition = getContextTool.definition();

        assertThat(definition.getName()).isEqualTo("get_context");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.WORKSPACE_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_return_the_account_its_defaults_and_every_workspace_with_projects_statuses_and_topics() {
        givenAccount("GMT+03:00", defaultPreference());
        givenEveryWorkspaceIsListed();

        McpContextView view = call("{}");

        assertThat(view.getAccount().getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(view.getAccount().getUsername()).isEqualTo("cagdas");
        assertThat(view.getAccount().getLocale()).isEqualTo("EN");
        assertThat(view.getAccount().getTimeZone()).isEqualTo("Etc/GMT-3");
        assertThat(view.getAccount().getNow()).matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\+03:00");
        assertThat(view.getDefaults().getWorkspaceId()).isEqualTo("ws-1");
        assertThat(view.getDefaults().getProjectId()).isEqualTo("project-eng");
        assertThat(view.getGrantedScopes()).containsExactly("tasks:read", "workspace:read");
        assertThat(view.getWorkspaces()).extracting(McpContextWorkspaceView::getWorkspaceId).containsExactly("ws-1", "ws-2");
        McpContextWorkspaceView acme = view.getWorkspaces().get(0);
        assertThat(acme.getUsername()).isEqualTo("acme");
        assertThat(acme.getTitle()).isEqualTo("Acme");
        assertThat(acme.getRole()).isEqualTo("OWNER");
        assertThat(acme.getTier()).isEqualTo("PRO");
        assertThat(acme.getMemberCount()).isEqualTo(3L);
        assertThat(acme.getMembers()).isNull();
        McpContextProjectView engineering = acme.getProjects().get(0);
        assertThat(engineering.getName()).isEqualTo("Engineering");
        assertThat(engineering.getTag()).isEqualTo("ENG");
        assertThat(engineering.getRole()).isEqualTo("ADMIN");
        assertThat(statusIds(engineering)).containsExactly("backlog", "todo", "doing", "review", "done", "cancelled");
        assertThat(engineering.getTopics()).extracting("topicId").containsExactly("topic-bug");
        McpContextProjectView operations = view.getWorkspaces().get(1).getProjects().get(0);
        assertThat(statusIds(operations)).containsExactly("ops-backlog");
        assertThat(operations.getTopics()).isEmpty();
        verify(workspaceValidator, never()).validateHasAccess(anyString(), anyString());
        verify(workspaceMemberListingService, never()).listAllWorkspaceMembers(anyString());
    }

    @Test
    void should_list_the_custom_fields_of_a_project_with_their_options() {
        givenAccount("GMT+03:00", defaultPreference());
        givenEveryWorkspaceIsListed();
        List<TaskCustomFieldDto> customFields = List.of(
                customField("field-client", null, "Client", TaskCustomFieldType.SELECT, true, option("option-acme", "Acme")),
                customField("field-points", "project-eng", "Story Point", TaskCustomFieldType.NUMBER, false));
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined("ws-1", "project-eng")).thenReturn(customFields);

        McpContextView view = call("{}");

        McpContextProjectView engineering = view.getWorkspaces().get(0).getProjects().get(0);
        assertThat(engineering.getCustomFields()).extracting(McpContextCustomFieldView::getFieldId).containsExactly("field-client", "field-points");
        McpContextCustomFieldView client = engineering.getCustomFields().get(0);
        assertThat(client.getType()).isEqualTo("SELECT");
        assertThat(client.getRequired()).isTrue();
        assertThat(client.getWorkspaceField()).isTrue();
        assertThat(client.getActiveOptions()).extracting("optionId", "label").containsExactly(tuple("option-acme", "Acme"));
        McpContextCustomFieldView storyPoint = engineering.getCustomFields().get(1);
        assertThat(storyPoint.getWorkspaceField()).isFalse();
        assertThat(storyPoint.getActiveOptions()).isEmpty();
    }

    @Test
    void should_serialize_without_private_fields_or_null_padding() {
        givenAccount("GMT+03:00", defaultPreference());
        givenEveryWorkspaceIsListed();

        String json = McpToolFixtures.JSON_MAPPER.writeValueAsString(call("{}"));

        assertThat(json).doesNotContain("private@example.com", "email", "members", "color", "order",
                "profilePicture", "createdDate", "passiveId", "settings", "ghost");
        assertThat(json).contains("\"defaults\":{\"workspaceId\":\"ws-1\",\"projectId\":\"project-eng\"}");
    }

    @Test
    void should_narrow_the_result_to_the_given_workspace() {
        givenAccount("GMT+03:00", defaultPreference());
        when(workspaceMemberListingService.workspaceActiveMemberCount("ws-2")).thenReturn(1L);
        when(topicRetrieveService.retrieveAllProjectTopics("project-ops")).thenReturn(List.of());

        McpContextView view = call("{\"workspaceId\":\"ws-2\"}");

        assertThat(view.getWorkspaces()).extracting(McpContextWorkspaceView::getWorkspaceId).containsExactly("ws-2");
        assertThat(view.getWorkspaces().get(0).getProjects()).extracting(McpContextProjectView::getProjectId).containsExactly("project-ops");
        assertThat(view.getDefaults().getWorkspaceId()).isEqualTo("ws-1");
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, "ws-2");
        verify(workspaceMemberListingService, never()).workspaceActiveMemberCount("ws-1");
        verify(topicRetrieveService, never()).retrieveAllProjectTopics("project-eng");
    }

    @Test
    void should_refuse_a_workspace_the_account_is_not_in_with_the_same_membership_check() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, "ws-foreign");
        McpToolContext context = context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"workspaceId\":\"ws-foreign\"}");

        assertThatThrownBy(() -> getContextTool.call(context, arguments))
                .isInstanceOf(NoAccessException.class);

        verify(workspaceMemberListingService, never()).retrieveAccountsWorkspaceMemberships(anyString());
    }

    @Test
    void should_list_the_people_of_each_workspace_when_members_are_asked_for() {
        givenAccount("GMT+03:00", defaultPreference());
        givenEveryWorkspaceIsListed();
        List<WorkspaceMemberDto> acmeMembers = List.of(member("ws-1", ACCOUNT_ID, "cagdas"), member("ws-1", "account-2", "deniz"));
        List<WorkspaceMemberDto> sideMembers = List.of(member("ws-2", ACCOUNT_ID, "cagdas"));
        when(workspaceMemberListingService.listAllWorkspaceMembers("ws-1")).thenReturn(acmeMembers);
        when(workspaceMemberListingService.listAllWorkspaceMembers("ws-2")).thenReturn(sideMembers);

        McpContextView view = call("{\"includeMembers\":true}");

        String json = McpToolFixtures.JSON_MAPPER.writeValueAsString(view);
        assertThat(view.getWorkspaces().get(0).getMembers()).extracting("accountId").containsExactly(ACCOUNT_ID, "account-2");
        assertThat(view.getWorkspaces().get(0).getMembers()).extracting("username").containsExactly("cagdas", "deniz");
        assertThat(view.getWorkspaces().get(1).getMembers()).extracting("accountId").containsExactly(ACCOUNT_ID);
        assertThat(json).doesNotContain("@example.com");
    }

    @Test
    void should_leave_out_an_archived_project() {
        givenAccount("GMT+03:00", defaultPreference());
        givenEveryWorkspaceIsListed();

        McpContextView view = call("{}");

        assertThat(view.getWorkspaces().get(0).getProjects()).extracting(McpContextProjectView::getProjectId).containsExactly("project-eng");
        verify(topicRetrieveService, never()).retrieveAllProjectTopics("project-old");
    }

    @Test
    void should_not_report_an_archived_default_project() {
        givenAccount("GMT+03:00", Optional.of(preference("ws-1", "project-old")));
        givenEveryWorkspaceIsListed();

        McpContextView view = call("{}");

        assertThat(view.getDefaults().getWorkspaceId()).isEqualTo("ws-1");
        assertThat(view.getDefaults().getProjectId()).isNull();
    }

    @Test
    void should_report_null_defaults_when_no_preference_is_stored() {
        givenAccount("GMT+03:00", Optional.empty());
        givenEveryWorkspaceIsListed();

        String json = McpToolFixtures.JSON_MAPPER.writeValueAsString(call("{}"));

        assertThat(json).contains("\"defaults\":{\"workspaceId\":null,\"projectId\":null}");
    }

    @ParameterizedTest
    @CsvSource(value = {
            "Europe/Istanbul, Europe/Istanbul",
            "GMT+03:00, Etc/GMT-3",
            "GMT-05:00, Etc/GMT+5",
            "GMT, UTC",
            "GMT+05:30, UTC",
            "not-a-zone, UTC",
            "NULL, UTC"}, nullValues = "NULL")
    void should_turn_stored_time_zones_into_iana_zone_ids(String stored, String expected) {
        ZoneId zoneId = ZonedDateHelper.zoneIdOrUtc(stored);

        String ianaZoneId = ZonedDateHelper.ianaZoneIdOf(zoneId);

        assertThat(ianaZoneId).isEqualTo(expected);
    }

    @Test
    void should_keep_the_real_offset_in_now_when_no_iana_zone_matches_it() {
        givenAccount("GMT+05:30", defaultPreference());
        givenEveryWorkspaceIsListed();

        McpContextView view = call("{}");

        assertThat(view.getAccount().getTimeZone()).isEqualTo("UTC");
        assertThat(view.getAccount().getNow()).endsWith("+05:30");
    }

    @Test
    void should_describe_the_nested_shape_in_the_output_schema() {
        McpSchemaNode schema = getContextTool.definition().getOutputSchema();

        McpSchemaNode workspace = schema.getProperties().get("workspaces").getItems();
        McpSchemaNode project = workspace.getProperties().get("projects").getItems();
        assertThat(schema.getProperties()).containsOnlyKeys("account", "defaults", "grantedScopes", "workspaces");
        assertThat(schema.getProperties().get("grantedScopes").getItems().getType()).isEqualTo(McpSchemaNode.TYPE_STRING);
        assertThat(workspace.getProperties()).containsKeys("workspaceId", "memberCount", "members", "projects");
        assertThat(project.getProperties().get("statuses").getItems().getProperties()).containsOnlyKeys("workflowStatusId", "name", "stateGroup");
        assertThat(project.getProperties().get("topics").getItems().getProperties()).containsOnlyKeys("topicId", "name");
    }

    @Test
    void should_refuse_a_token_without_workspace_read_before_the_tool_runs() throws Exception {
        authenticateWith(Set.of("tasks:read"));

        mockMvc.perform(post("/mcp").contentType(MediaType.APPLICATION_JSON).content("""
                        {"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"get_context","arguments":{}}}
                        """))
                .andExpect(status().isForbidden())
                .andExpect(header().string("WWW-Authenticate", containsString("error=\"insufficient_scope\"")))
                .andExpect(header().string("WWW-Authenticate", containsString("workspace:read")));

        verify(sessionInfoService, never()).currentAccountId();
    }

    private McpContextView call(String json) {
        McpToolContext context = context();
        McpToolArguments arguments = McpToolFixtures.arguments(json);
        McpToolResult result = getContextTool.call(context, arguments);
        assertThat(result.isError()).isFalse();
        return (McpContextView) result.getStructuredContent();
    }

    private McpToolContext context() {
        return McpToolContext.builder().accountId(ACCOUNT_ID).scopes(GRANTED_SCOPES).build();
    }

    private void givenAccount(String timeZone, Optional<WorkspaceDisplayPreferenceDto> preference) {
        AccountDto account = account(timeZone);
        List<DetailedWorkspaceMemberDto> workspaceMemberships = List.of(
                workspaceMembership("ws-1", "acme", "Acme", WorkspaceTier.PRO, WorkspaceAccountRoleType.OWNER),
                workspaceMembership("ws-2", "side", "Side Project", WorkspaceTier.BASIC, WorkspaceAccountRoleType.MEMBER));
        List<ProjectWorkflowStatusDto> engineeringStatuses = List.of(
                workflowStatus("done", ProjectWorkflowStateGroup.COMPLETED, 0),
                workflowStatus("review", ProjectWorkflowStateGroup.STARTED, 1),
                workflowStatus("backlog", ProjectWorkflowStateGroup.BACKLOG, 0),
                workflowStatus("todo", ProjectWorkflowStateGroup.NOT_STARTED, 0),
                workflowStatus("doing", ProjectWorkflowStateGroup.STARTED, 0),
                workflowStatus("cancelled", ProjectWorkflowStateGroup.CANCELLED, 0));
        List<ProjectWorkflowStatusDto> operationsStatuses = List.of(workflowStatus("ops-backlog", ProjectWorkflowStateGroup.BACKLOG, 0));
        List<ProjectMemberDto> projectMemberships = List.of(
                projectMembership("project-eng", "ws-1", "Engineering", "ENG", ProjectMemberRoleType.ADMIN, ProjectStateType.ACTIVE, engineeringStatuses),
                projectMembership("project-old", "ws-1", "Old", "OLD", ProjectMemberRoleType.ADMIN, ProjectStateType.ARCHIVED, List.of()),
                projectMembership("project-ops", "ws-2", "Operations", "OPS", ProjectMemberRoleType.MEMBER, ProjectStateType.ACTIVE, operationsStatuses));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(account);
        when(workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(ACCOUNT_ID)).thenReturn(preference);
        when(workspaceMemberListingService.retrieveAccountsWorkspaceMemberships(ACCOUNT_ID)).thenReturn(workspaceMemberships);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID)).thenReturn(projectMemberships);
    }

    private void givenEveryWorkspaceIsListed() {
        List<TopicDto> engineeringTopics = List.of(topic("topic-bug", "project-eng", "Bug"));
        when(workspaceMemberListingService.workspaceActiveMemberCount("ws-1")).thenReturn(3L);
        when(workspaceMemberListingService.workspaceActiveMemberCount("ws-2")).thenReturn(1L);
        when(topicRetrieveService.retrieveAllProjectTopics("project-eng")).thenReturn(engineeringTopics);
        when(topicRetrieveService.retrieveAllProjectTopics("project-ops")).thenReturn(List.of());
    }

    private Optional<WorkspaceDisplayPreferenceDto> defaultPreference() {
        return Optional.of(preference("ws-1", "project-eng"));
    }

    private AccountDto account(String timeZone) {
        AccountDto account = new AccountDto();
        account.setAccountId(ACCOUNT_ID);
        account.setUsername("cagdas");
        account.setLocaleType(LocaleType.EN);
        account.setTimeZone(timeZone);
        account.setEmail("private@example.com");
        return account;
    }

    private WorkspaceDisplayPreferenceDto preference(String workspaceId, String projectId) {
        WorkspaceDisplayPreferenceDto preference = new WorkspaceDisplayPreferenceDto();
        preference.setAccountId(ACCOUNT_ID);
        preference.setPreferredWorkspaceId(workspaceId);
        preference.setPreferredProjectId(projectId);
        return preference;
    }

    private DetailedWorkspaceMemberDto workspaceMembership(String workspaceId, String handle, String title,
                                                           WorkspaceTier tier, WorkspaceAccountRoleType role) {
        WorkspaceDto workspace = new WorkspaceDto();
        workspace.setWorkspaceId(workspaceId);
        workspace.setUsername(handle);
        workspace.setTitle(title);
        workspace.setTier(tier);
        DetailedWorkspaceMemberDto membership = new DetailedWorkspaceMemberDto();
        membership.setWorkspaceId(workspaceId);
        membership.setAccountId(ACCOUNT_ID);
        membership.setRole(role);
        membership.setWorkspace(workspace);
        return membership;
    }

    private TaskCustomFieldDto customField(String fieldId, String projectId, String name, TaskCustomFieldType type, boolean required,
                                           TaskCustomFieldOptionDto... options) {
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId(fieldId);
        field.setWorkspaceId("ws-1");
        field.setProjectId(projectId);
        field.setName(name);
        field.setFieldType(type);
        field.setRequired(required);
        field.setAllowMultipleValues(false);
        field.setActiveOptions(List.of(options));
        return field;
    }

    private TaskCustomFieldOptionDto option(String optionId, String label) {
        TaskCustomFieldOptionDto option = new TaskCustomFieldOptionDto();
        option.setTaskCustomFieldOptionId(optionId);
        option.setLabel(label);
        return option;
    }

    private ProjectMemberDto projectMembership(String projectId, String workspaceId, String name, String tag, ProjectMemberRoleType role,
                                               ProjectStateType state, List<ProjectWorkflowStatusDto> workflowStatuses) {
        ProjectDto project = new ProjectDto();
        project.setProjectId(projectId);
        project.setWorkspaceId(workspaceId);
        project.setName(name);
        project.setTag(tag);
        project.setProjectState(state);
        project.setWorkflowStatuses(new LinkedHashSet<>(workflowStatuses));
        ProjectMemberDto membership = new ProjectMemberDto();
        membership.setProjectId(projectId);
        membership.setWorkspaceId(workspaceId);
        membership.setAccountId(ACCOUNT_ID);
        membership.setRole(role);
        membership.setProject(project);
        return membership;
    }

    private ProjectWorkflowStatusDto workflowStatus(String id, ProjectWorkflowStateGroup group, int order) {
        ProjectWorkflowStatusDto status = new ProjectWorkflowStatusDto();
        status.setProjectWorkflowStatusId(id);
        status.setName(id);
        status.setWorkflowStateGroup(group);
        status.setOrder(order);
        return status;
    }

    private WorkspaceMemberDto member(String workspaceId, String accountId, String username) {
        AccountDto account = new AccountDto();
        account.setAccountId(accountId);
        account.setUsername(username);
        account.setEmail(username + "@example.com");
        WorkspaceMemberDto member = new WorkspaceMemberDto();
        member.setWorkspaceId(workspaceId);
        member.setAccountId(accountId);
        member.setAccount(account);
        return member;
    }

    private TopicDto topic(String topicId, String projectId, String name) {
        TopicDto topic = new TopicDto();
        topic.setTopicId(topicId);
        topic.setProjectId(projectId);
        topic.setName(name);
        topic.setColor("#ff0000");
        return topic;
    }

    private List<String> statusIds(McpContextProjectView project) {
        return project.getStatuses().stream().map(McpContextWorkflowStatusView::getWorkflowStatusId).toList();
    }

    private MockMvc mcpEndpointServing(GetContextTool tool) {
        McpProperties mcpProperties = new McpProperties();
        mcpProperties.setEnabled(Boolean.TRUE);
        mcpProperties.setResourceUrl("https://api.jinear.test/mcp");
        OauthProperties oauthProperties = new OauthProperties();
        oauthProperties.setIssuerUrl("https://api.jinear.test");
        McpToolRegistry registry = new McpToolRegistry(List.of(tool));
        McpProtocolManager protocolManager = new McpProtocolManager(registry, mcpToolCallLogService, McpToolFixtures.JSON_MAPPER,
                McpToolFixtures.VALIDATOR, McpTestTools.messageSourceLocalizer());
        McpDiscoveryService discoveryService = new McpDiscoveryService(mcpProperties, oauthProperties);
        OauthAccessTokenResolver accessTokenResolver = new OauthAccessTokenResolver(oauthTokenHelper, oauthConnectionService, accountRetrieveService,
                new AgentTokenHelper(), Mockito.mock(AgentRetrieveService.class));
        McpToolScopeValidator scopeValidator = new McpToolScopeValidator(mcpToolCallLogService, discoveryService);
        McpEnabledValidator enabledValidator = new McpEnabledValidator(mcpProperties);
        McpManager manager = new McpManager(protocolManager, scopeValidator, registry, accessTokenResolver, enabledValidator);
        McpController controller = new McpController(manager);
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new McpApiAdvice())
                .build();
    }

    private void authenticateWith(Set<String> scopes) {
        OauthAccessTokenVo vo = new OauthAccessTokenVo();
        vo.setAccountId(ACCOUNT_ID);
        vo.setConnectionId("connection-1");
        vo.setClientId("https://claude.ai/client.json");
        vo.setScopes(scopes);
        SimpleGrantedAuthority authority = new SimpleGrantedAuthority(RoleType.USER.getAuthority());
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(ACCOUNT_ID, null, List.of(authority));
        authentication.setDetails(vo);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
