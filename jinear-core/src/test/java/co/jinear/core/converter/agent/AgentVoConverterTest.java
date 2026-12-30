package co.jinear.core.converter.agent;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileOwnershipStatusType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.request.agent.AgentInitializeRequest;
import co.jinear.core.model.vo.agent.AgentInitializeVo;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AgentVoConverterTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-id";
    private static final String OWNER_ACCOUNT_ID = "owner-account-id";
    private static final String AGENT_ACCOUNT_ID = "agent-account-id";
    private static final Set<String> SCOPES = Set.of("workspace:read", "tasks:read");

    private final AgentVoConverter agentVoConverter = Mappers.getMapper(AgentVoConverter.class);

    @Test
    void should_map_the_request_with_a_trimmed_name() {
        AgentInitializeRequest agentInitializeRequest = new AgentInitializeRequest();
        agentInitializeRequest.setName("  Review Bot ");
        agentInitializeRequest.setScopes(SCOPES);

        AgentInitializeVo agentInitializeVo = agentVoConverter.map(agentInitializeRequest, WORKSPACE_ID, OWNER_ACCOUNT_ID);

        assertThat(agentInitializeVo.getName()).isEqualTo("Review Bot");
        assertThat(agentInitializeVo.getScopes()).isEqualTo(SCOPES);
        assertThat(agentInitializeVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(agentInitializeVo.getOwnerAccountId()).isEqualTo(OWNER_ACCOUNT_ID);
    }

    @Test
    void should_map_the_file_as_the_public_profile_picture_of_the_agent_account() {
        MockMultipartFile file = new MockMultipartFile("file", "agent.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1});

        InitializeMediaVo initializeMediaVo = agentVoConverter.mapToProfilePicture(AGENT_ACCOUNT_ID, file);

        assertThat(initializeMediaVo.getFile()).isSameAs(file);
        assertThat(initializeMediaVo.getOwnerId()).isEqualTo(AGENT_ACCOUNT_ID);
        assertThat(initializeMediaVo.getRelatedObjectId()).isEqualTo(AGENT_ACCOUNT_ID);
        assertThat(initializeMediaVo.getFileType()).isEqualTo(FileType.PROFILE_PIC);
        assertThat(initializeMediaVo.getMediaOwnerType()).isEqualTo(MediaOwnerType.USER);
        assertThat(initializeMediaVo.getVisibility()).isEqualTo(MediaVisibilityType.PUBLIC);
        assertThat(initializeMediaVo.getOwnershipStatus()).isEqualTo(MediaFileOwnershipStatusType.OWNED);
    }
}
