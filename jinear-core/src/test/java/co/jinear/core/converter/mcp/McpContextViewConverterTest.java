package co.jinear.core.converter.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.AccountContextDto;
import co.jinear.core.model.dto.account.AccountContextProjectDto;
import co.jinear.core.model.dto.account.AccountContextWorkspaceDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.mcp.view.McpContextCustomFieldView;
import co.jinear.core.model.mcp.view.McpContextProjectView;
import co.jinear.core.model.mcp.view.McpContextView;
import co.jinear.core.model.mcp.view.McpContextWorkspaceView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class McpContextViewConverterTest extends BaseTest {

    private McpContextViewConverter mcpContextViewConverter;

    @BeforeEach
    void setUp() {
        mcpContextViewConverter = new McpContextViewConverter();
    }

    @Test
    void should_convert_the_account_defaults_and_sorted_scopes() {
        AccountContextDto dto = accountContext(List.of());
        Set<String> scopes = Set.of("workspace:read", "notes:read", "tasks:read");

        McpContextView view = mcpContextViewConverter.context(dto, scopes);

        assertThat(view.getAccount().getAccountId()).isEqualTo("account-1");
        assertThat(view.getAccount().getUsername()).isEqualTo("ali");
        assertThat(view.getAccount().getLocale()).isEqualTo("TR");
        assertThat(view.getAccount().getTimeZone()).isEqualTo("Europe/Istanbul");
        assertThat(view.getAccount().getNow()).isEqualTo("2026-12-08T10:15:30+03:00");
        assertThat(view.getDefaults().getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(view.getDefaults().getProjectId()).isEqualTo("project-1");
        assertThat(view.getGrantedScopes()).containsExactly("notes:read", "tasks:read", "workspace:read");
        assertThat(view.getWorkspaces()).isEmpty();
    }

    @Test
    void should_return_no_scopes_and_no_now_when_they_are_missing() {
        AccountContextDto dto = accountContext(List.of());
        dto.setNow(null);

        McpContextView view = mcpContextViewConverter.context(dto, null);

        assertThat(view.getGrantedScopes()).isEmpty();
        assertThat(view.getAccount().getNow()).isNull();
    }

    @Test
    void should_convert_each_workspace_with_its_members_and_projects() {
        AccountContextWorkspaceDto workspace = workspace(List.of(member("account-1", "ali"), member("account-2", null)));
        AccountContextDto dto = accountContext(List.of(workspace));

        McpContextView view = mcpContextViewConverter.context(dto, Set.of());

        McpContextWorkspaceView workspaceView = view.getWorkspaces().getFirst();
        assertThat(workspaceView.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(workspaceView.getUsername()).isEqualTo("acme");
        assertThat(workspaceView.getTitle()).isEqualTo("Acme");
        assertThat(workspaceView.getRole()).isEqualTo("OWNER");
        assertThat(workspaceView.getTier()).isEqualTo("PRO");
        assertThat(workspaceView.getMemberCount()).isEqualTo(2L);
        assertThat(workspaceView.getMembers()).extracting("accountId", "username")
                .containsExactly(tuple("account-1", "ali"), tuple("account-2", null));
        McpContextProjectView projectView = workspaceView.getProjects().getFirst();
        assertThat(projectView.getProjectId()).isEqualTo("project-1");
        assertThat(projectView.getName()).isEqualTo("Engineering");
        assertThat(projectView.getTag()).isEqualTo("ENG");
        assertThat(projectView.getRole()).isEqualTo("ADMIN");
        assertThat(projectView.getStatuses()).extracting("workflowStatusId", "name", "stateGroup")
                .containsExactly(tuple("status-1", "Backlog", "BACKLOG"));
        assertThat(projectView.getTopics()).extracting("topicId", "name").containsExactly(tuple("topic-1", "Bug"));
        McpContextCustomFieldView field = projectView.getCustomFields().getFirst();
        assertThat(field.getFieldId()).isEqualTo("field-1");
        assertThat(field.getType()).isEqualTo("NUMBER");
        assertThat(field.getRequired()).isTrue();
        assertThat(field.getAllowMultipleValues()).isFalse();
        assertThat(field.getMaxDecimalPlaces()).isEqualTo(2);
        assertThat(field.getWorkspaceField()).isFalse();
        assertThat(field.getActiveOptions()).extracting("optionId", "label").containsExactly(tuple("option-1", "One"));
    }

    @Test
    void should_leave_the_members_out_when_they_were_not_asked_for() {
        AccountContextWorkspaceDto workspace = workspace(null);
        workspace.getProjects().getFirst().setWorkspaceAndProjectCustomFieldsCombined(null);
        AccountContextDto dto = accountContext(List.of(workspace));

        McpContextView view = mcpContextViewConverter.context(dto, Set.of());

        McpContextWorkspaceView workspaceView = view.getWorkspaces().getFirst();
        assertThat(workspaceView.getMembers()).isNull();
        assertThat(workspaceView.getProjects().getFirst().getCustomFields()).isEmpty();
    }

    private AccountContextDto accountContext(List<AccountContextWorkspaceDto> workspaces) {
        AccountContextDto dto = new AccountContextDto();
        dto.setAccountId("account-1");
        dto.setUsername("ali");
        dto.setLocaleType(LocaleType.TR);
        dto.setTimeZone("Europe/Istanbul");
        dto.setNow(ZonedDateTime.parse("2026-12-08T10:15:30.123+03:00[Europe/Istanbul]"));
        dto.setPreferredWorkspaceId("workspace-1");
        dto.setPreferredProjectId("project-1");
        dto.setWorkspaces(workspaces);
        return dto;
    }

    private AccountContextWorkspaceDto workspace(List<WorkspaceMemberDto> members) {
        WorkspaceDto workspace = new WorkspaceDto();
        workspace.setWorkspaceId("workspace-1");
        workspace.setUsername("acme");
        workspace.setTitle("Acme");
        workspace.setTier(WorkspaceTier.PRO);
        DetailedWorkspaceMemberDto membership = new DetailedWorkspaceMemberDto();
        membership.setWorkspaceId("workspace-1");
        membership.setRole(WorkspaceAccountRoleType.OWNER);
        membership.setWorkspace(workspace);
        AccountContextWorkspaceDto dto = new AccountContextWorkspaceDto();
        dto.setMembership(membership);
        dto.setMemberCount(2L);
        dto.setMembers(members);
        dto.setProjects(List.of(project()));
        return dto;
    }

    private AccountContextProjectDto project() {
        ProjectDto project = new ProjectDto();
        project.setProjectId("project-1");
        project.setName("Engineering");
        project.setTag("ENG");
        ProjectMemberDto membership = new ProjectMemberDto();
        membership.setRole(ProjectMemberRoleType.ADMIN);
        membership.setProject(project);
        ProjectWorkflowStatusDto status = new ProjectWorkflowStatusDto();
        status.setProjectWorkflowStatusId("status-1");
        status.setName("Backlog");
        status.setWorkflowStateGroup(ProjectWorkflowStateGroup.BACKLOG);
        TopicDto topic = new TopicDto();
        topic.setTopicId("topic-1");
        topic.setName("Bug");
        TaskCustomFieldOptionDto option = new TaskCustomFieldOptionDto();
        option.setTaskCustomFieldOptionId("option-1");
        option.setLabel("One");
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId("field-1");
        field.setProjectId("project-1");
        field.setName("Points");
        field.setFieldType(TaskCustomFieldType.NUMBER);
        field.setRequired(Boolean.TRUE);
        field.setAllowMultipleValues(Boolean.FALSE);
        field.setMaxDecimalPlaces(2);
        field.setActiveOptions(List.of(option));
        AccountContextProjectDto dto = new AccountContextProjectDto();
        dto.setMembership(membership);
        dto.setWorkflowStatuses(List.of(status));
        dto.setTopics(List.of(topic));
        dto.setWorkspaceAndProjectCustomFieldsCombined(List.of(field));
        return dto;
    }

    private WorkspaceMemberDto member(String accountId, String username) {
        WorkspaceMemberDto member = new WorkspaceMemberDto();
        member.setAccountId(accountId);
        if (Objects.nonNull(username)) {
            AccountDto account = new AccountDto();
            account.setUsername(username);
            member.setAccount(account);
        }
        return member;
    }
}
