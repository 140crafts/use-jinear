package co.jinear.core.service.workspace.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.InitializeWorkspaceMemberVoConverter;
import co.jinear.core.converter.workspace.WorkspaceInvitationDtoConverter;
import co.jinear.core.converter.workspace.WorkspaceInvitationInfoDtoConverter;
import co.jinear.core.converter.workspace.WorkspaceInvitationInitializeVoToEntityConverter;
import co.jinear.core.converter.workspace.WorkspaceInvitationMailVoConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.dto.workspace.WorkspaceInvitationDto;
import co.jinear.core.model.dto.workspace.WorkspaceInvitationInfoDto;
import co.jinear.core.model.entity.workspace.WorkspaceInvitation;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceInvitationStatusType;
import co.jinear.core.model.vo.account.AccountInitializeVo;
import co.jinear.core.model.vo.mail.WorkspaceInvitationMailVo;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import co.jinear.core.model.vo.workspace.InitializeWorkspaceMemberVo;
import co.jinear.core.model.vo.workspace.WorkspaceInvitationInitializeVo;
import co.jinear.core.model.vo.workspace.WorkspaceInvitationRespondVo;
import co.jinear.core.repository.WorkspaceInvitationRepository;
import co.jinear.core.service.account.AccountEmailOwnershipService;
import co.jinear.core.service.account.AccountInitializeService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.mail.MailService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.member.ProjectMemberActivityService;
import co.jinear.core.service.project.member.ProjectMemberService;
import co.jinear.core.service.token.TokenService;
import co.jinear.core.service.workspace.WorkspaceDisplayPreferenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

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

class WorkspaceInvitationOperationServiceTest extends BaseTest {

    private static final String INVITATION_ID = "invitation-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String EMAIL = "guest@jinear.test";
    private static final String TOKEN = "unique-token";
    private static final String TOKEN_ID = "token-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private WorkspaceInvitationRepository workspaceInvitationRepository;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private WorkspaceInvitationInitializeVoToEntityConverter workspaceInvitationInitializeVoToEntityConverter;
    @Mock
    private MailService mailService;
    @Mock
    private WorkspaceInvitationMailVoConverter workspaceInvitationMailVoConverter;
    @Mock
    private WorkspaceInvitationDtoConverter workspaceInvitationDtoConverter;
    @Mock
    private TokenService tokenService;
    @Mock
    private WorkspaceInvitationRetrieveService workspaceInvitationRetrieveService;
    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private ProjectMemberService projectMemberService;
    @Mock
    private AccountInitializeService accountInitializeService;
    @Mock
    private AccountEmailOwnershipService accountEmailOwnershipService;
    @Mock
    private InitializeWorkspaceMemberVoConverter initializeWorkspaceMemberVoConverter;
    @Mock
    private WorkspaceInvitationInfoDtoConverter workspaceInvitationInfoDtoConverter;
    @Mock
    private WorkspaceDisplayPreferenceService workspaceDisplayPreferenceService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private WorkspaceMemberActivityService workspaceMemberActivityService;
    @Mock
    private ProjectMemberActivityService projectMemberActivityService;

    private WorkspaceInvitationOperationService workspaceInvitationOperationService;

    @BeforeEach
    void setUp() {
        workspaceInvitationOperationService = new WorkspaceInvitationOperationService(
                workspaceInvitationRepository,
                accountRetrieveService,
                workspaceInvitationInitializeVoToEntityConverter,
                mailService,
                workspaceInvitationMailVoConverter,
                workspaceInvitationDtoConverter,
                tokenService,
                workspaceInvitationRetrieveService,
                workspaceMemberService,
                projectMemberService,
                accountInitializeService,
                accountEmailOwnershipService,
                initializeWorkspaceMemberVoConverter,
                workspaceInvitationInfoDtoConverter,
                workspaceDisplayPreferenceService,
                passiveService,
                workspaceMemberActivityService,
                projectMemberActivityService
        );
    }

    @Test
    void should_save_invitation_with_existing_account_and_send_mail() throws Exception {
        WorkspaceInvitationInitializeVo workspaceInvitationInitializeVo = buildInitializeVo();
        WorkspaceInvitation workspaceInvitation = buildInvitation(null);
        WorkspaceInvitation savedInvitation = buildInvitation(ACCOUNT_ID);
        AccountDto accountDto = buildAccount();
        WorkspaceInvitationMailVo workspaceInvitationMailVo = new WorkspaceInvitationMailVo();
        WorkspaceInvitationDto workspaceInvitationDto = new WorkspaceInvitationDto();
        when(workspaceInvitationInitializeVoToEntityConverter.convert(workspaceInvitationInitializeVo)).thenReturn(workspaceInvitation);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(accountDto));
        when(workspaceInvitationRepository.save(workspaceInvitation)).thenReturn(savedInvitation);
        when(workspaceInvitationMailVoConverter.convert(workspaceInvitationInitializeVo, savedInvitation)).thenReturn(workspaceInvitationMailVo);
        when(workspaceInvitationDtoConverter.convert(workspaceInvitation)).thenReturn(workspaceInvitationDto);

        WorkspaceInvitationDto result = workspaceInvitationOperationService.initializeInvitation(workspaceInvitationInitializeVo);

        assertThat(result).isSameAs(workspaceInvitationDto);
        assertThat(workspaceInvitation.getAccountId()).isEqualTo(ACCOUNT_ID);
        InOrder inOrder = Mockito.inOrder(workspaceInvitationRepository, mailService);
        inOrder.verify(workspaceInvitationRepository).save(workspaceInvitation);
        inOrder.verify(mailService).sendWorkspaceInvitationMail(workspaceInvitationMailVo);
    }

    @Test
    void should_save_invitation_without_account_when_email_has_no_account() {
        WorkspaceInvitationInitializeVo workspaceInvitationInitializeVo = buildInitializeVo();
        WorkspaceInvitation workspaceInvitation = buildInvitation(null);
        when(workspaceInvitationInitializeVoToEntityConverter.convert(workspaceInvitationInitializeVo)).thenReturn(workspaceInvitation);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.empty());
        when(workspaceInvitationRepository.save(workspaceInvitation)).thenReturn(workspaceInvitation);

        workspaceInvitationOperationService.initializeInvitation(workspaceInvitationInitializeVo);

        assertThat(workspaceInvitation.getAccountId()).isNull();
    }

    @Test
    void should_save_and_send_invitation_with_normalized_email_when_email_has_capital_letters_and_spaces() {
        WorkspaceInvitationInitializeVo workspaceInvitationInitializeVo = buildInitializeVo();
        workspaceInvitationInitializeVo.setEmail(" Guest@Jinear.TEST ");
        WorkspaceInvitation workspaceInvitation = buildInvitation(null);
        when(workspaceInvitationInitializeVoToEntityConverter.convert(workspaceInvitationInitializeVo)).thenReturn(workspaceInvitation);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.empty());
        when(workspaceInvitationRepository.save(workspaceInvitation)).thenReturn(workspaceInvitation);

        workspaceInvitationOperationService.initializeInvitation(workspaceInvitationInitializeVo);

        assertThat(workspaceInvitationInitializeVo.getEmail()).isEqualTo(EMAIL);
        verify(workspaceInvitationInitializeVoToEntityConverter).convert(workspaceInvitationInitializeVo);
        verify(accountRetrieveService).retrieveByEmailOptional(EMAIL);
    }

    @Test
    void should_keep_invitation_when_mail_send_fails() throws Exception {
        WorkspaceInvitationInitializeVo workspaceInvitationInitializeVo = buildInitializeVo();
        WorkspaceInvitation workspaceInvitation = buildInvitation(null);
        WorkspaceInvitationMailVo workspaceInvitationMailVo = new WorkspaceInvitationMailVo();
        WorkspaceInvitationDto workspaceInvitationDto = new WorkspaceInvitationDto();
        when(workspaceInvitationInitializeVoToEntityConverter.convert(workspaceInvitationInitializeVo)).thenReturn(workspaceInvitation);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.empty());
        when(workspaceInvitationRepository.save(workspaceInvitation)).thenReturn(workspaceInvitation);
        when(workspaceInvitationMailVoConverter.convert(workspaceInvitationInitializeVo, workspaceInvitation)).thenReturn(workspaceInvitationMailVo);
        doThrow(new IllegalStateException("smtp down")).when(mailService).sendWorkspaceInvitationMail(workspaceInvitationMailVo);
        when(workspaceInvitationDtoConverter.convert(workspaceInvitation)).thenReturn(workspaceInvitationDto);

        WorkspaceInvitationDto result = workspaceInvitationOperationService.initializeInvitation(workspaceInvitationInitializeVo);

        assertThat(result).isSameAs(workspaceInvitationDto);
    }

    @Test
    void should_passivize_invitation_and_its_token_with_same_passive() {
        WorkspaceInvitation workspaceInvitation = buildInvitation(ACCOUNT_ID);
        TokenDto tokenDto = buildToken();
        when(workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID)).thenReturn(workspaceInvitation);
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);
        when(tokenService.retrieveValidTokenWithRelatedObject(INVITATION_ID, TokenType.WORKSPACE_INVITATION)).thenReturn(Optional.of(tokenDto));

        String passiveId = workspaceInvitationOperationService.deleteInvitation(INVITATION_ID);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertThat(workspaceInvitation.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(workspaceInvitationRepository).save(workspaceInvitation);
        verify(tokenService).passivizeToken(TOKEN_ID, PASSIVE_ID);
    }

    @Test
    void should_passivize_invitation_without_valid_token() {
        WorkspaceInvitation workspaceInvitation = buildInvitation(ACCOUNT_ID);
        when(workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID)).thenReturn(workspaceInvitation);
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);
        when(tokenService.retrieveValidTokenWithRelatedObject(INVITATION_ID, TokenType.WORKSPACE_INVITATION)).thenReturn(Optional.empty());

        workspaceInvitationOperationService.deleteInvitation(INVITATION_ID);

        assertThat(workspaceInvitation.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(tokenService, never()).passivizeToken(anyString(), anyString());
    }

    @Test
    void should_retrieve_invitation_info_from_valid_token() {
        WorkspaceInvitation workspaceInvitation = buildInvitation(ACCOUNT_ID);
        WorkspaceInvitationInfoDto workspaceInvitationInfoDto = new WorkspaceInvitationInfoDto();
        when(tokenService.retrieveValidToken(TOKEN, TokenType.WORKSPACE_INVITATION)).thenReturn(buildToken());
        when(workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID)).thenReturn(workspaceInvitation);
        when(workspaceInvitationInfoDtoConverter.convert(workspaceInvitation)).thenReturn(workspaceInvitationInfoDto);

        WorkspaceInvitationInfoDto result = workspaceInvitationOperationService.retrieveInvitationInfo(TOKEN);

        assertThat(result).isSameAs(workspaceInvitationInfoDto);
    }

    @Test
    void should_throw_exception_when_token_is_not_valid() {
        when(tokenService.retrieveValidToken(TOKEN, TokenType.WORKSPACE_INVITATION)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> workspaceInvitationOperationService.retrieveInvitationInfo(TOKEN))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceInvitationRetrieveService, workspaceInvitationInfoDtoConverter);
    }

    @Test
    void should_accept_invitation_of_existing_account_join_workspace_and_project_and_initialize_activities() {
        WorkspaceInvitation workspaceInvitation = buildInvitation(ACCOUNT_ID);
        workspaceInvitation.setForRole(WorkspaceAccountRoleType.ADMIN);
        WorkspaceInvitationRespondVo workspaceInvitationRespondVo = buildRespondVo(Boolean.TRUE, EMAIL);
        workspaceInvitationRespondVo.setCurrentAccountSessionId(SESSION_ID);
        InitializeWorkspaceMemberVo initializeWorkspaceMemberVo = new InitializeWorkspaceMemberVo();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(tokenService.retrieveValidToken(TOKEN, TokenType.WORKSPACE_INVITATION)).thenReturn(buildToken());
        when(workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID)).thenReturn(workspaceInvitation);
        when(initializeWorkspaceMemberVoConverter.convert(workspaceInvitation, ACCOUNT_ID)).thenReturn(initializeWorkspaceMemberVo);
        when(projectMemberService.addProjectMember(any(ProjectMemberAddVo.class))).thenReturn(projectMemberDto);

        workspaceInvitationOperationService.decideAndFinalizeInvitation(workspaceInvitationRespondVo);

        assertThat(workspaceInvitation.getStatus()).isEqualTo(WorkspaceInvitationStatusType.ACCEPTED);
        ArgumentCaptor<ProjectMemberAddVo> projectMemberCaptor = ArgumentCaptor.forClass(ProjectMemberAddVo.class);
        InOrder inOrder = Mockito.inOrder(workspaceInvitationRepository, accountEmailOwnershipService, workspaceMemberService, workspaceMemberActivityService, projectMemberService, projectMemberActivityService, workspaceDisplayPreferenceService);
        inOrder.verify(workspaceInvitationRepository).save(workspaceInvitation);
        inOrder.verify(accountEmailOwnershipService).confirmEmailOwnership(ACCOUNT_ID);
        inOrder.verify(workspaceMemberService).initializeWorkspaceMember(initializeWorkspaceMemberVo);
        inOrder.verify(workspaceMemberActivityService).initializeWorkspaceMemberJoinedActivity(ACCOUNT_ID, SESSION_ID, WORKSPACE_ID, ACCOUNT_ID, WorkspaceAccountRoleType.ADMIN);
        inOrder.verify(projectMemberService).addProjectMember(projectMemberCaptor.capture());
        inOrder.verify(projectMemberActivityService).initializeProjectMemberJoinedActivity(ACCOUNT_ID, SESSION_ID, projectMemberDto);
        inOrder.verify(workspaceDisplayPreferenceService).setAccountPreferredWorkspace(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceDisplayPreferenceService).setAccountPreferredProjectId(ACCOUNT_ID, PROJECT_ID);
        ProjectMemberAddVo projectMemberAddVo = projectMemberCaptor.getValue();
        assertThat(projectMemberAddVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(projectMemberAddVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(projectMemberAddVo.getRole()).isEqualTo(ProjectMemberRoleType.MEMBER);
        verifyNoInteractions(accountRetrieveService, accountInitializeService);
    }

    @Test
    void should_accept_invitation_with_account_found_by_email_when_invitation_has_no_account() {
        WorkspaceInvitation workspaceInvitation = buildInvitation(null);
        WorkspaceInvitationRespondVo workspaceInvitationRespondVo = buildRespondVo(Boolean.TRUE, null);
        AccountDto accountDto = buildAccount();
        when(tokenService.retrieveValidToken(TOKEN, TokenType.WORKSPACE_INVITATION)).thenReturn(buildToken());
        when(workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID)).thenReturn(workspaceInvitation);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(accountDto));

        workspaceInvitationOperationService.decideAndFinalizeInvitation(workspaceInvitationRespondVo);

        verify(accountEmailOwnershipService).confirmEmailOwnership(ACCOUNT_ID);
        verify(initializeWorkspaceMemberVoConverter).convert(workspaceInvitation, ACCOUNT_ID);
        verify(workspaceMemberActivityService).initializeWorkspaceMemberJoinedActivity(ACCOUNT_ID, null, WORKSPACE_ID, ACCOUNT_ID, null);
        verifyNoInteractions(accountInitializeService);
    }

    @Test
    void should_register_confirmed_account_with_preferred_locale_when_email_has_no_account() {
        WorkspaceInvitation workspaceInvitation = buildInvitation(null);
        WorkspaceInvitationRespondVo workspaceInvitationRespondVo = buildRespondVo(Boolean.TRUE, null);
        AccountDto accountDto = buildAccount();
        when(tokenService.retrieveValidToken(TOKEN, TokenType.WORKSPACE_INVITATION)).thenReturn(buildToken());
        when(workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID)).thenReturn(workspaceInvitation);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.empty());
        when(accountInitializeService.initializeAccount(any(AccountInitializeVo.class))).thenReturn(accountDto);

        workspaceInvitationOperationService.decideAndFinalizeInvitation(workspaceInvitationRespondVo);

        ArgumentCaptor<AccountInitializeVo> accountCaptor = ArgumentCaptor.forClass(AccountInitializeVo.class);
        verify(accountInitializeService).initializeAccount(accountCaptor.capture());
        AccountInitializeVo accountInitializeVo = accountCaptor.getValue();
        assertThat(accountInitializeVo.getEmail()).isEqualTo(EMAIL);
        assertThat(accountInitializeVo.getEmailConfirmed()).isTrue();
        assertThat(accountInitializeVo.getLocale()).isEqualTo(LocaleType.TR);
        verify(accountEmailOwnershipService).confirmEmailOwnership(ACCOUNT_ID);
    }

    @Test
    void should_decline_invitation_without_joining() {
        WorkspaceInvitation workspaceInvitation = buildInvitation(ACCOUNT_ID);
        WorkspaceInvitationRespondVo workspaceInvitationRespondVo = buildRespondVo(Boolean.FALSE, null);
        when(tokenService.retrieveValidToken(TOKEN, TokenType.WORKSPACE_INVITATION)).thenReturn(buildToken());
        when(workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID)).thenReturn(workspaceInvitation);

        workspaceInvitationOperationService.decideAndFinalizeInvitation(workspaceInvitationRespondVo);

        assertThat(workspaceInvitation.getStatus()).isEqualTo(WorkspaceInvitationStatusType.DECLINED);
        verify(workspaceInvitationRepository).save(workspaceInvitation);
        verifyNoInteractions(workspaceMemberService, projectMemberService, workspaceDisplayPreferenceService, accountEmailOwnershipService, workspaceMemberActivityService, projectMemberActivityService);
    }

    @Test
    void should_decline_invitation_when_answer_is_missing() {
        WorkspaceInvitation workspaceInvitation = buildInvitation(ACCOUNT_ID);
        WorkspaceInvitationRespondVo workspaceInvitationRespondVo = buildRespondVo(null, null);
        when(tokenService.retrieveValidToken(TOKEN, TokenType.WORKSPACE_INVITATION)).thenReturn(buildToken());
        when(workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID)).thenReturn(workspaceInvitation);

        workspaceInvitationOperationService.decideAndFinalizeInvitation(workspaceInvitationRespondVo);

        assertThat(workspaceInvitation.getStatus()).isEqualTo(WorkspaceInvitationStatusType.DECLINED);
        verifyNoInteractions(workspaceMemberService);
    }

    @Test
    void should_accept_when_responding_email_differs_only_in_case() {
        WorkspaceInvitation workspaceInvitation = buildInvitation(ACCOUNT_ID);
        WorkspaceInvitationRespondVo workspaceInvitationRespondVo = buildRespondVo(Boolean.TRUE, "GUEST@jinear.test");
        when(tokenService.retrieveValidToken(TOKEN, TokenType.WORKSPACE_INVITATION)).thenReturn(buildToken());
        when(workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID)).thenReturn(workspaceInvitation);

        workspaceInvitationOperationService.decideAndFinalizeInvitation(workspaceInvitationRespondVo);

        assertThat(workspaceInvitation.getStatus()).isEqualTo(WorkspaceInvitationStatusType.ACCEPTED);
    }

    @Test
    void should_accept_when_responding_email_differs_only_in_case_and_spaces() {
        WorkspaceInvitation workspaceInvitation = buildInvitation(ACCOUNT_ID);
        workspaceInvitation.setEmail(" Guest@jinear.test ");
        WorkspaceInvitationRespondVo workspaceInvitationRespondVo = buildRespondVo(Boolean.TRUE, "GUEST@jinear.test");
        when(tokenService.retrieveValidToken(TOKEN, TokenType.WORKSPACE_INVITATION)).thenReturn(buildToken());
        when(workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID)).thenReturn(workspaceInvitation);

        workspaceInvitationOperationService.decideAndFinalizeInvitation(workspaceInvitationRespondVo);

        assertThat(workspaceInvitation.getStatus()).isEqualTo(WorkspaceInvitationStatusType.ACCEPTED);
    }

    @Test
    void should_refuse_response_from_account_with_another_email() {
        WorkspaceInvitation workspaceInvitation = buildInvitation(ACCOUNT_ID);
        WorkspaceInvitationRespondVo workspaceInvitationRespondVo = buildRespondVo(Boolean.TRUE, "other@jinear.test");
        when(tokenService.retrieveValidToken(TOKEN, TokenType.WORKSPACE_INVITATION)).thenReturn(buildToken());
        when(workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID)).thenReturn(workspaceInvitation);

        assertThatThrownBy(() -> workspaceInvitationOperationService.decideAndFinalizeInvitation(workspaceInvitationRespondVo))
                .isInstanceOf(NoAccessException.class);

        assertThat(workspaceInvitation.getStatus()).isEqualTo(WorkspaceInvitationStatusType.WAITING_FOR_ANSWER);
        verifyNoInteractions(workspaceInvitationRepository, workspaceMemberService);
    }

    private WorkspaceInvitationInitializeVo buildInitializeVo() {
        WorkspaceInvitationInitializeVo workspaceInvitationInitializeVo = new WorkspaceInvitationInitializeVo();
        workspaceInvitationInitializeVo.setEmail(EMAIL);
        workspaceInvitationInitializeVo.setWorkspaceId(WORKSPACE_ID);
        workspaceInvitationInitializeVo.setInitialProjectId(PROJECT_ID);
        return workspaceInvitationInitializeVo;
    }

    private WorkspaceInvitation buildInvitation(String accountId) {
        WorkspaceInvitation workspaceInvitation = new WorkspaceInvitation();
        workspaceInvitation.setWorkspaceInvitationId(INVITATION_ID);
        workspaceInvitation.setWorkspaceId(WORKSPACE_ID);
        workspaceInvitation.setInitialProjectId(PROJECT_ID);
        workspaceInvitation.setEmail(EMAIL);
        workspaceInvitation.setAccountId(accountId);
        workspaceInvitation.setStatus(WorkspaceInvitationStatusType.WAITING_FOR_ANSWER);
        return workspaceInvitation;
    }

    private WorkspaceInvitationRespondVo buildRespondVo(Boolean accepted, String currentAccountEmail) {
        WorkspaceInvitationRespondVo workspaceInvitationRespondVo = new WorkspaceInvitationRespondVo();
        workspaceInvitationRespondVo.setToken(TOKEN);
        workspaceInvitationRespondVo.setAccepted(accepted);
        workspaceInvitationRespondVo.setPreferredLocale(LocaleType.TR);
        workspaceInvitationRespondVo.setCurrentAccountEmail(currentAccountEmail);
        return workspaceInvitationRespondVo;
    }

    private TokenDto buildToken() {
        TokenDto tokenDto = new TokenDto();
        tokenDto.setTokenId(TOKEN_ID);
        tokenDto.setRelatedObject(INVITATION_ID);
        return tokenDto;
    }

    private AccountDto buildAccount() {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        accountDto.setEmail(EMAIL);
        return accountDto;
    }
}
