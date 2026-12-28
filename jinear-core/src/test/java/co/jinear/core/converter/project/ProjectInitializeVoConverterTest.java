package co.jinear.core.converter.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectVisibilityType;
import co.jinear.core.model.request.project.ProjectInitializeRequest;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectInitializeVoConverterTest extends BaseTest {

    private static final String CURRENT_ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NAME = "Engineering";
    private static final String USERNAME = "engineering";
    private static final String TAG = "eng";

    private final ProjectInitializeVoConverter converter = Mappers.getMapper(ProjectInitializeVoConverter.class);

    @Test
    void should_map() {
        ProjectInitializeRequest request = new ProjectInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setName(NAME);
        request.setUsername(USERNAME);
        request.setTag(TAG);
        request.setVisibility(ProjectVisibilityType.HIDDEN);
        request.setJoinMethod(ProjectJoinMethodType.ON_DEMAND);
        request.setTaskVisibility(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        request.setLocale(LocaleType.TR);

        ProjectInitializeVo result = converter.map(request, CURRENT_ACCOUNT_ID);

        assertThat(result.getInitializedBy()).isEqualTo(CURRENT_ACCOUNT_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getUsername()).isEqualTo(USERNAME);
        assertThat(result.getTag()).isEqualTo(TAG);
        assertThat(result.getVisibility()).isEqualTo(ProjectVisibilityType.HIDDEN);
        assertThat(result.getJoinMethod()).isEqualTo(ProjectJoinMethodType.ON_DEMAND);
        assertThat(result.getTaskVisibility()).isEqualTo(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        assertThat(result.getLocale()).isEqualTo(LocaleType.TR);
        assertThat(result.getProjectState()).isEqualTo(ProjectStateType.ACTIVE);
    }

    @Test
    void should_map_request_defaults() {
        ProjectInitializeRequest request = new ProjectInitializeRequest();

        ProjectInitializeVo result = converter.map(request, CURRENT_ACCOUNT_ID);

        assertThat(result.getVisibility()).isEqualTo(ProjectVisibilityType.VISIBLE);
        assertThat(result.getJoinMethod()).isEqualTo(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        assertThat(result.getTaskVisibility()).isEqualTo(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        assertThat(result.getLocale()).isEqualTo(LocaleType.EN);
    }

    @Test
    void should_map_to_null_when_request_and_account_are_null() {
        ProjectInitializeVo result = converter.map(null, null);

        assertThat(result).isNull();
    }
}
