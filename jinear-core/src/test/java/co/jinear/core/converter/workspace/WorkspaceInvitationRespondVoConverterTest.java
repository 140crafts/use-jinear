package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.request.workspace.WorkspaceMemberInvitationRespondRequest;
import co.jinear.core.model.vo.workspace.WorkspaceInvitationRespondVo;
import co.jinear.core.service.account.AccountRetrieveService;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceInvitationRespondVoConverterTest extends BaseTest {

    private static final String TOKEN = "token-1";
    private static final String CURRENT_ACCOUNT_ID = "account-1";
    private static final String CURRENT_ACCOUNT_EMAIL = "current@jinear.test";
    private static final String CURRENT_ACCOUNT_SESSION_ID = "session-1";

    @Mock
    private AccountRetrieveService accountRetrieveService;

    private final WorkspaceInvitationRespondVoConverter converter = Mappers.getMapper(WorkspaceInvitationRespondVoConverter.class);

    @Test
    void should_map_request_and_email_and_session_id_of_current_account() {
        WorkspaceMemberInvitationRespondRequest request = buildRequest();
        AccountDto accountDto = new AccountDto();
        accountDto.setEmail(CURRENT_ACCOUNT_EMAIL);
        when(accountRetrieveService.retrieve(CURRENT_ACCOUNT_ID)).thenReturn(accountDto);

        WorkspaceInvitationRespondVo result = converter.convert(request, Optional.of(CURRENT_ACCOUNT_ID), CURRENT_ACCOUNT_SESSION_ID, accountRetrieveService);

        assertThat(result.getToken()).isEqualTo(TOKEN);
        assertThat(result.getAccepted()).isTrue();
        assertThat(result.getPreferredLocale()).isEqualTo(LocaleType.TR);
        assertThat(result.getCurrentAccountEmail()).isEqualTo(CURRENT_ACCOUNT_EMAIL);
        assertThat(result.getCurrentAccountSessionId()).isEqualTo(CURRENT_ACCOUNT_SESSION_ID);
    }

    @Test
    void should_map_request_without_email_and_session_id_when_nobody_is_logged_in() {
        WorkspaceMemberInvitationRespondRequest request = buildRequest();

        WorkspaceInvitationRespondVo result = converter.convert(request, Optional.empty(), null, accountRetrieveService);

        assertThat(result.getToken()).isEqualTo(TOKEN);
        assertThat(result.getCurrentAccountEmail()).isNull();
        assertThat(result.getCurrentAccountSessionId()).isNull();
        verifyNoInteractions(accountRetrieveService);
    }

    private WorkspaceMemberInvitationRespondRequest buildRequest() {
        WorkspaceMemberInvitationRespondRequest request = new WorkspaceMemberInvitationRespondRequest();
        request.setToken(TOKEN);
        request.setAccepted(Boolean.TRUE);
        request.setLocale(LocaleType.TR);
        return request;
    }
}
