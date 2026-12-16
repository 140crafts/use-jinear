package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.entity.workspace.WorkspaceInvitation;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.vo.mail.WorkspaceInvitationMailVo;
import co.jinear.core.model.vo.token.GenerateTokenVo;
import co.jinear.core.model.vo.workspace.WorkspaceInvitationInitializeVo;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.token.TokenService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class WorkspaceInvitationMailVoConverterTest extends BaseTest {

    private static final String EMAIL = "invited@jinear.test";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String WORKSPACE_TITLE = "Jinear";
    private static final String INVITED_BY = "account-inviter";
    private static final String SENDER_USERNAME = "inviter";
    private static final String INVITATION_ID = "invitation-1";
    private static final String UNIQUE_TOKEN = "unique-token-1";

    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private WorkspaceInvitationTokenConverter workspaceInvitationTokenConverter;
    @Mock
    private TokenService tokenService;

    private WorkspaceInvitationMailVoConverter converter;

    @BeforeEach
    void setUp() {
        converter = new WorkspaceInvitationMailVoConverter(
                workspaceRetrieveService,
                accountRetrieveService,
                workspaceInvitationTokenConverter,
                tokenService
        );
    }

    @Test
    void should_build_mail_with_sender_workspace_and_unique_token() {
        WorkspaceInvitationInitializeVo vo = new WorkspaceInvitationInitializeVo();
        vo.setEmail(EMAIL);
        vo.setWorkspaceId(WORKSPACE_ID);
        vo.setInvitedBy(INVITED_BY);
        vo.setPreferredLocale(LocaleType.TR);
        WorkspaceInvitation saved = new WorkspaceInvitation();
        saved.setWorkspaceInvitationId(INVITATION_ID);
        AccountDto senderDto = new AccountDto();
        senderDto.setUsername(SENDER_USERNAME);
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setTitle(WORKSPACE_TITLE);
        GenerateTokenVo generateTokenVo = new GenerateTokenVo();
        TokenDto tokenDto = new TokenDto();
        tokenDto.setUniqueToken(UNIQUE_TOKEN);
        when(accountRetrieveService.retrieve(INVITED_BY)).thenReturn(senderDto);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(workspaceInvitationTokenConverter.convert(INVITATION_ID)).thenReturn(generateTokenVo);
        when(tokenService.generateToken(generateTokenVo)).thenReturn(tokenDto);

        WorkspaceInvitationMailVo result = converter.convert(vo, saved);

        assertThat(result.getEmail()).isEqualTo(EMAIL);
        assertThat(result.getPreferredLocale()).isEqualTo(LocaleType.TR);
        assertThat(result.getSenderName()).isEqualTo(SENDER_USERNAME);
        assertThat(result.getWorkspaceName()).isEqualTo(WORKSPACE_TITLE);
        assertThat(result.getToken()).isEqualTo(UNIQUE_TOKEN);
    }
}
