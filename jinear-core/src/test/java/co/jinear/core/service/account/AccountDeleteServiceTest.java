package co.jinear.core.service.account;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.account.AccountDeleteEligibilityDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.token.GenerateTokenVo;
import co.jinear.core.service.mail.LocaleStringService;
import co.jinear.core.service.mail.MailService;
import co.jinear.core.service.token.TokenService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountDeleteServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String EMAIL = "user@jinear.test";
    private static final String DELETION_TOKEN = "deletion-token-1";
    private static final String OWNED_WORKSPACE_ID = "workspace-owned";
    private static final String MEMBER_WORKSPACE_ID = "workspace-member";
    private static final String ACCOUNT_DELETE_URL = "https://app.jinear.test/engage/delete-account-complete?token={token}";
    private static final Long DELETION_CONFIRM_TTL = 24L * 60 * 60 * 1000;

    @Mock
    private TokenService tokenService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private MailService mailService;
    @Mock
    private LocaleStringService localeStringService;
    @Mock
    private FeProperties feProperties;
    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private WorkspaceMemberListingService workspaceMemberListingService;
    @Mock
    private AccountUpdateService accountUpdateService;

    private AccountDeleteService accountDeleteService;

    @BeforeEach
    void setUp() {
        accountDeleteService = new AccountDeleteService(
                tokenService,
                accountRetrieveService,
                mailService,
                localeStringService,
                feProperties,
                workspaceRetrieveService,
                workspaceMemberListingService,
                accountUpdateService
        );
    }

    @Test
    void should_send_account_delete_mail_with_existing_live_token() throws Exception {
        AccountDto accountDto = buildAccountDto(LocaleType.TR);
        TokenDto tokenDto = buildTokenDto();
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(accountDto);
        when(tokenService.retrieveValidTokenWithRelatedObject(EMAIL, TokenType.ACCOUNT_DELETION)).thenReturn(Optional.of(tokenDto));
        stubMailStrings(LocaleType.TR);

        accountDeleteService.sendAccountDeleteConfirmationMail(ACCOUNT_ID);

        verify(tokenService, never()).generateToken(any(GenerateTokenVo.class));
        ArgumentCaptor<GenericInfoWithSubInfoMailWithCtaButtonVo> mailCaptor = ArgumentCaptor.forClass(GenericInfoWithSubInfoMailWithCtaButtonVo.class);
        verify(mailService).sendGenericInfoWithSubInfoWithCtaButtonMail(mailCaptor.capture());
        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = mailCaptor.getValue();
        assertThat(mailVo.getEmail()).isEqualTo(EMAIL);
        assertThat(mailVo.getPreferredLocale()).isEqualTo(LocaleType.TR);
        assertThat(mailVo.getMailTitle()).isEqualTo("title");
        assertThat(mailVo.getMailBodyTitle()).isEqualTo("title");
        assertThat(mailVo.getMailBodyText()).isEqualTo("text");
        assertThat(mailVo.getMailBodySubtext()).isEqualTo("subtext");
        assertThat(mailVo.getCtaLabel()).isEqualTo("cta");
        assertThat(mailVo.getHref()).isEqualTo("https://app.jinear.test/engage/delete-account-complete?token=" + DELETION_TOKEN);
    }

    @Test
    void should_generate_deletion_token_for_one_day_when_there_is_no_live_token() throws Exception {
        AccountDto accountDto = buildAccountDto(null);
        TokenDto tokenDto = buildTokenDto();
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(accountDto);
        when(tokenService.retrieveValidTokenWithRelatedObject(EMAIL, TokenType.ACCOUNT_DELETION)).thenReturn(Optional.empty());
        when(tokenService.generateToken(any(GenerateTokenVo.class))).thenReturn(tokenDto);
        stubMailStrings(LocaleType.EN);

        accountDeleteService.sendAccountDeleteConfirmationMail(ACCOUNT_ID);

        ArgumentCaptor<GenerateTokenVo> tokenCaptor = ArgumentCaptor.forClass(GenerateTokenVo.class);
        verify(tokenService).generateToken(tokenCaptor.capture());
        GenerateTokenVo generateTokenVo = tokenCaptor.getValue();
        assertThat(generateTokenVo.getRelatedObject()).isEqualTo(EMAIL);
        assertThat(generateTokenVo.getTokenType()).isEqualTo(TokenType.ACCOUNT_DELETION);
        assertThat(generateTokenVo.getUniqueToken()).isNotBlank();
        assertThat(generateTokenVo.getCommonToken()).isEqualTo(generateTokenVo.getUniqueToken());
        assertThat(generateTokenVo.getTtl()).isEqualTo(DELETION_CONFIRM_TTL);
        ArgumentCaptor<GenericInfoWithSubInfoMailWithCtaButtonVo> mailCaptor = ArgumentCaptor.forClass(GenericInfoWithSubInfoMailWithCtaButtonVo.class);
        verify(mailService).sendGenericInfoWithSubInfoWithCtaButtonMail(mailCaptor.capture());
        assertThat(mailCaptor.getValue().getPreferredLocale()).isEqualTo(LocaleType.EN);
    }

    @Test
    void should_throw_exception_when_account_delete_mail_cannot_be_sent() throws Exception {
        AccountDto accountDto = buildAccountDto(LocaleType.EN);
        TokenDto tokenDto = buildTokenDto();
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(accountDto);
        when(tokenService.retrieveValidTokenWithRelatedObject(EMAIL, TokenType.ACCOUNT_DELETION)).thenReturn(Optional.of(tokenDto));
        stubMailStrings(LocaleType.EN);
        doThrow(new RuntimeException("smtp down")).when(mailService).sendGenericInfoWithSubInfoWithCtaButtonMail(any(GenericInfoWithSubInfoMailWithCtaButtonVo.class));

        assertThatThrownBy(() -> accountDeleteService.sendAccountDeleteConfirmationMail(ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_anonymize_account_when_deletion_token_belongs_to_current_account() {
        TokenDto tokenDto = buildTokenDto();
        AccountDto accountDto = buildAccountDto(LocaleType.EN);
        when(tokenService.retrieveValidToken(DELETION_TOKEN, TokenType.ACCOUNT_DELETION)).thenReturn(tokenDto);
        when(accountRetrieveService.retrieveByEmail(EMAIL)).thenReturn(accountDto);
        when(workspaceRetrieveService.retrieveAccountWorkspaces(ACCOUNT_ID)).thenReturn(List.of());

        accountDeleteService.confirmDelete(DELETION_TOKEN, ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(tokenService, accountRetrieveService, workspaceRetrieveService, accountUpdateService);
        inOrder.verify(tokenService).retrieveValidToken(DELETION_TOKEN, TokenType.ACCOUNT_DELETION);
        inOrder.verify(accountRetrieveService).retrieveByEmail(EMAIL);
        inOrder.verify(workspaceRetrieveService).retrieveAccountWorkspaces(ACCOUNT_ID);
        inOrder.verify(accountUpdateService).anonymizeAccount(ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_deletion_token_belongs_to_another_account() {
        TokenDto tokenDto = buildTokenDto();
        AccountDto accountDto = buildAccountDto(LocaleType.EN);
        when(tokenService.retrieveValidToken(DELETION_TOKEN, TokenType.ACCOUNT_DELETION)).thenReturn(tokenDto);
        when(accountRetrieveService.retrieveByEmail(EMAIL)).thenReturn(accountDto);

        assertThatThrownBy(() -> accountDeleteService.confirmDelete(DELETION_TOKEN, OTHER_ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(accountUpdateService, workspaceRetrieveService);
    }

    @Test
    void should_throw_exception_when_deletion_token_is_not_valid() {
        when(tokenService.retrieveValidToken(DELETION_TOKEN, TokenType.ACCOUNT_DELETION)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> accountDeleteService.confirmDelete(DELETION_TOKEN, ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(accountRetrieveService, accountUpdateService);
    }

    @Test
    void should_not_be_eligible_when_account_owns_workspace_with_other_active_members() {
        DetailedWorkspaceMemberDto ownedWorkspace = buildMembership(OWNED_WORKSPACE_ID, WorkspaceAccountRoleType.OWNER);
        DetailedWorkspaceMemberDto memberWorkspace = buildMembership(MEMBER_WORKSPACE_ID, WorkspaceAccountRoleType.MEMBER);
        when(workspaceRetrieveService.retrieveAccountWorkspaces(ACCOUNT_ID)).thenReturn(List.of(ownedWorkspace, memberWorkspace));
        when(workspaceMemberListingService.workspaceActiveMemberCount(OWNED_WORKSPACE_ID)).thenReturn(2L);

        AccountDeleteEligibilityDto eligibilityDto = accountDeleteService.retrieveEligibility(ACCOUNT_ID);

        assertThat(eligibilityDto.isEligible()).isFalse();
        assertThat(eligibilityDto.getWorkspacesWithActiveMembers()).containsExactly(ownedWorkspace);
        verify(workspaceMemberListingService, never()).workspaceActiveMemberCount(MEMBER_WORKSPACE_ID);
    }

    @Test
    void should_be_eligible_when_owned_workspace_has_only_the_owner() {
        DetailedWorkspaceMemberDto ownedWorkspace = buildMembership(OWNED_WORKSPACE_ID, WorkspaceAccountRoleType.OWNER);
        when(workspaceRetrieveService.retrieveAccountWorkspaces(ACCOUNT_ID)).thenReturn(List.of(ownedWorkspace));
        when(workspaceMemberListingService.workspaceActiveMemberCount(OWNED_WORKSPACE_ID)).thenReturn(1L);

        AccountDeleteEligibilityDto eligibilityDto = accountDeleteService.retrieveEligibility(ACCOUNT_ID);

        assertThat(eligibilityDto.isEligible()).isTrue();
        assertThat(eligibilityDto.getWorkspacesWithActiveMembers()).isEmpty();
    }

    @Test
    void should_throw_exception_when_validated_account_is_not_eligible() {
        DetailedWorkspaceMemberDto ownedWorkspace = buildMembership(OWNED_WORKSPACE_ID, WorkspaceAccountRoleType.OWNER);
        when(workspaceRetrieveService.retrieveAccountWorkspaces(ACCOUNT_ID)).thenReturn(List.of(ownedWorkspace));
        when(workspaceMemberListingService.workspaceActiveMemberCount(OWNED_WORKSPACE_ID)).thenReturn(3L);

        assertThatThrownBy(() -> accountDeleteService.validateEligibility(ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_not_anonymize_account_when_it_is_not_eligible() {
        DetailedWorkspaceMemberDto ownedWorkspace = buildMembership(OWNED_WORKSPACE_ID, WorkspaceAccountRoleType.OWNER);
        when(workspaceRetrieveService.retrieveAccountWorkspaces(ACCOUNT_ID)).thenReturn(List.of(ownedWorkspace));
        when(workspaceMemberListingService.workspaceActiveMemberCount(OWNED_WORKSPACE_ID)).thenReturn(3L);

        assertThatThrownBy(() -> accountDeleteService.validateEligibilityAndAnonymize(ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);

        verify(accountUpdateService, never()).anonymizeAccount(anyString());
    }

    @Test
    void should_anonymize_account_when_it_is_eligible() {
        when(workspaceRetrieveService.retrieveAccountWorkspaces(ACCOUNT_ID)).thenReturn(List.of());

        accountDeleteService.validateEligibilityAndAnonymize(ACCOUNT_ID);

        verify(accountUpdateService).anonymizeAccount(ACCOUNT_ID);
    }

    private void stubMailStrings(LocaleType localeType) {
        when(localeStringService.retrieveLocalString(LocaleStringType.ACCOUNT_DELETION_MAIL_TITLE, localeType)).thenReturn("title");
        when(localeStringService.retrieveLocalString(LocaleStringType.ACCOUNT_DELETION_MAIL_TEXT, localeType)).thenReturn("text");
        when(localeStringService.retrieveLocalString(LocaleStringType.ACCOUNT_DELETION_MAIL_SUBTEXT, localeType)).thenReturn("subtext");
        when(localeStringService.retrieveLocalString(LocaleStringType.ACCOUNT_DELETION_MAIL_CTA_LABEL, localeType)).thenReturn("cta");
        when(feProperties.getAccountDeleteUrl()).thenReturn(ACCOUNT_DELETE_URL);
    }

    private AccountDto buildAccountDto(LocaleType localeType) {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        accountDto.setEmail(EMAIL);
        accountDto.setLocaleType(localeType);
        return accountDto;
    }

    private TokenDto buildTokenDto() {
        TokenDto tokenDto = new TokenDto();
        tokenDto.setTokenId("token-1");
        tokenDto.setRelatedObject(EMAIL);
        tokenDto.setUniqueToken(DELETION_TOKEN);
        tokenDto.setCommonToken(DELETION_TOKEN);
        return tokenDto;
    }

    private DetailedWorkspaceMemberDto buildMembership(String workspaceId, WorkspaceAccountRoleType role) {
        DetailedWorkspaceMemberDto detailedWorkspaceMemberDto = new DetailedWorkspaceMemberDto();
        detailedWorkspaceMemberDto.setWorkspaceId(workspaceId);
        detailedWorkspaceMemberDto.setAccountId(ACCOUNT_ID);
        detailedWorkspaceMemberDto.setRole(role);
        return detailedWorkspaceMemberDto;
    }
}
