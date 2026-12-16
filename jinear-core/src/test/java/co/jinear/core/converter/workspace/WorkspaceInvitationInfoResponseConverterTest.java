package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.workspace.WorkspaceInvitationInfoDto;
import co.jinear.core.model.response.workspace.WorkspaceInvitationInfoResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceInvitationInfoResponseConverterTest extends BaseTest {

    private final WorkspaceInvitationInfoResponseConverter converter = Mappers.getMapper(WorkspaceInvitationInfoResponseConverter.class);

    @Test
    void should_map() {
        WorkspaceInvitationInfoDto workspaceInvitationInfoDto = new WorkspaceInvitationInfoDto();

        WorkspaceInvitationInfoResponse result = converter.convert(workspaceInvitationInfoDto);

        assertThat(result.getWorkspaceInvitationInfoDto()).isSameAs(workspaceInvitationInfoDto);
    }

    @Test
    void should_map_to_null_when_dto_is_null() {
        WorkspaceInvitationInfoResponse result = converter.convert(null);

        assertThat(result).isNull();
    }
}
