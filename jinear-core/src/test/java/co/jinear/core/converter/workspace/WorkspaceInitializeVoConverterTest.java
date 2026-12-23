package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceJoinType;
import co.jinear.core.model.enumtype.workspace.WorkspaceVisibilityType;
import co.jinear.core.model.request.workspace.WorkspaceInitializeRequest;
import co.jinear.core.model.vo.workspace.WorkspaceInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceInitializeVoConverterTest extends BaseTest {

    private static final String OWNER_ID = "owner-1";
    private static final String TITLE = "Jinear";
    private static final String DESCRIPTION = "Workspace description";
    private static final String HANDLE = "jinear-handle";

    private final WorkspaceInitializeVoConverter converter = Mappers.getMapper(WorkspaceInitializeVoConverter.class);

    @Test
    void should_map() {
        WorkspaceInitializeRequest request = new WorkspaceInitializeRequest();
        request.setTitle(TITLE);
        request.setDescription(DESCRIPTION);
        request.setHandle(HANDLE);
        request.setVisibility(WorkspaceVisibilityType.VISIBLE);
        request.setJoinType(WorkspaceJoinType.WITH_PASSWORD);
        request.setLocale(LocaleType.TR);

        WorkspaceInitializeVo result = converter.map(request, OWNER_ID, "session-1");

        assertThat(result.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(result.getOwnerSessionId()).isEqualTo("session-1");
        assertThat(result.getTitle()).isEqualTo(TITLE);
        assertThat(result.getDescription()).isEqualTo(DESCRIPTION);
        assertThat(result.getHandle()).isEqualTo(HANDLE);
        assertThat(result.getVisibility()).isEqualTo(WorkspaceVisibilityType.VISIBLE);
        assertThat(result.getJoinType()).isEqualTo(WorkspaceJoinType.WITH_PASSWORD);
        assertThat(result.getLocale()).isEqualTo(LocaleType.TR);
    }

    @Test
    void should_map_request_defaults() {
        WorkspaceInitializeRequest request = new WorkspaceInitializeRequest();
        request.setTitle(TITLE);

        WorkspaceInitializeVo result = converter.map(request, OWNER_ID, "session-1");

        assertThat(result.getVisibility()).isEqualTo(WorkspaceVisibilityType.HIDDEN_UNLISTED);
        assertThat(result.getJoinType()).isEqualTo(WorkspaceJoinType.WITH_REQUEST);
        assertThat(result.getLocale()).isEqualTo(LocaleType.EN);
    }

    @Test
    void should_map_to_null_when_all_sources_are_null() {
        WorkspaceInitializeVo result = converter.map(null, null, null);

        assertThat(result).isNull();
    }
}
