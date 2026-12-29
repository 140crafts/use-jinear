package co.jinear.core.manager.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.MediaValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.web.multipart.MultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountMediaManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private MediaOperationService mediaOperationService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private MediaValidator mediaValidator;
    @Mock
    private MultipartFile multipartFile;

    private AccountMediaManager accountMediaManager;

    @BeforeEach
    void setUp() {
        accountMediaManager = new AccountMediaManager(
                mediaOperationService,
                sessionInfoService,
                mediaValidator
        );
    }

    @Test
    void should_change_profile_picture_as_public_user_media_after_image_is_validated() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        BaseResponse response = accountMediaManager.changeAccountProfilePicture(multipartFile);

        assertThat(response).isNotNull();
        ArgumentCaptor<InitializeMediaVo> initializeMediaVoCaptor = ArgumentCaptor.forClass(InitializeMediaVo.class);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, mediaValidator, mediaOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(mediaValidator).validateImageTypeAndSize(multipartFile);
        inOrder.verify(mediaValidator).validateForSafeImage(multipartFile);
        inOrder.verify(mediaOperationService).initializeMediaAndDeletePreviousOfSameFileType(initializeMediaVoCaptor.capture());
        inOrder.verifyNoMoreInteractions();
        InitializeMediaVo initializeMediaVo = initializeMediaVoCaptor.getValue();
        assertThat(initializeMediaVo.getOwnerId()).isEqualTo(ACCOUNT_ID);
        assertThat(initializeMediaVo.getRelatedObjectId()).isEqualTo(ACCOUNT_ID);
        assertThat(initializeMediaVo.getFile()).isSameAs(multipartFile);
        assertThat(initializeMediaVo.getFileType()).isEqualTo(FileType.PROFILE_PIC);
        assertThat(initializeMediaVo.getMediaOwnerType()).isEqualTo(MediaOwnerType.USER);
        assertThat(initializeMediaVo.getVisibility()).isEqualTo(MediaVisibilityType.PUBLIC);
    }

    @Test
    void should_not_store_profile_picture_when_image_is_not_safe() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("media.not-safe")).when(mediaValidator).validateForSafeImage(multipartFile);

        assertThatThrownBy(() -> accountMediaManager.changeAccountProfilePicture(multipartFile))
                .isInstanceOf(BusinessException.class)
                .hasMessage("media.not-safe");

        verifyNoInteractions(mediaOperationService);
    }
}
