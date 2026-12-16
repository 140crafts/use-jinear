package co.jinear.core.manager.media;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileOwnershipStatusType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.request.media.InternalBatchMediaRetrieveRequest;
import co.jinear.core.model.request.media.InternalMediaInitializeFromUrlRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.media.InternalBatchMediaRetrieveResponse;
import co.jinear.core.model.response.media.InternalMediaInitializeResponse;
import co.jinear.core.model.vo.media.BaseInitializeMediaVo;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import co.jinear.core.model.vo.media.RemoveMediaVo;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.MediaRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.mock.web.MockMultipartFile;
import tools.jackson.databind.json.JsonMapper;

import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InternalMediaManagerTest extends BaseTest {

    private static final String OWNER_ID = "account-1";
    private static final String RELATED_OBJECT_ID = "note-1";
    private static final String MEDIA_ID = "media-1";
    private static final String IMAGE_URL = "https://images.example/cover.png";

    @Mock
    private MediaOperationService mediaOperationService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;

    private InternalMediaManager internalMediaManager;

    @BeforeEach
    void setUp() {
        JsonMapper jsonMapper = JsonMapper.builderWithJackson2Defaults().build();
        internalMediaManager = new InternalMediaManager(
                mediaOperationService,
                mediaRetrieveService,
                jsonMapper
        );
    }

    @Test
    void should_initialize_media_from_json_metadata_and_file() {
        MockMultipartFile file = new MockMultipartFile("file", "cover.png", "image/png", new byte[]{1, 2, 3});
        String metadata = "{\"ownerId\":\"account-1\",\"relatedObjectId\":\"note-1\",\"fileType\":\"RICH_TEXT_IMAGE\",\"mediaOwnerType\":\"RICH_TEXT\",\"visibility\":\"PUBLIC\",\"ownershipStatus\":\"WAITING\"}";
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        when(mediaOperationService.initializeMedia(any(InitializeMediaVo.class))).thenReturn(accessibleMediaDto);

        InternalMediaInitializeResponse response = internalMediaManager.initializeMedia(file, metadata);

        assertThat(response.getMedia()).isSameAs(accessibleMediaDto);
        ArgumentCaptor<InitializeMediaVo> captor = ArgumentCaptor.forClass(InitializeMediaVo.class);
        verify(mediaOperationService).initializeMedia(captor.capture());
        InitializeMediaVo initializeMediaVo = captor.getValue();
        assertThat(initializeMediaVo.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(initializeMediaVo.getRelatedObjectId()).isEqualTo(RELATED_OBJECT_ID);
        assertThat(initializeMediaVo.getFileType()).isEqualTo(FileType.RICH_TEXT_IMAGE);
        assertThat(initializeMediaVo.getMediaOwnerType()).isEqualTo(MediaOwnerType.RICH_TEXT);
        assertThat(initializeMediaVo.getVisibility()).isEqualTo(MediaVisibilityType.PUBLIC);
        assertThat(initializeMediaVo.getOwnershipStatus()).isEqualTo(MediaFileOwnershipStatusType.WAITING);
        assertThat(initializeMediaVo.getFile()).isSameAs(file);
    }

    @Test
    void should_initialize_media_from_url() throws Exception {
        InternalMediaInitializeFromUrlRequest request = new InternalMediaInitializeFromUrlRequest();
        request.setOwnerId(OWNER_ID);
        request.setRelatedObjectId(RELATED_OBJECT_ID);
        request.setFileType(FileType.RICH_TEXT_IMAGE);
        request.setMediaOwnerType(MediaOwnerType.RICH_TEXT);
        request.setVisibility(MediaVisibilityType.PRIVATE);
        request.setUrl(IMAGE_URL);
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        when(mediaOperationService.initializeMediaFromUrl(any(BaseInitializeMediaVo.class), any(URL.class))).thenReturn(accessibleMediaDto);

        InternalMediaInitializeResponse response = internalMediaManager.initializeMediaFromUrl(request);

        assertThat(response.getMedia()).isSameAs(accessibleMediaDto);
        ArgumentCaptor<BaseInitializeMediaVo> voCaptor = ArgumentCaptor.forClass(BaseInitializeMediaVo.class);
        ArgumentCaptor<URL> urlCaptor = ArgumentCaptor.forClass(URL.class);
        verify(mediaOperationService).initializeMediaFromUrl(voCaptor.capture(), urlCaptor.capture());
        BaseInitializeMediaVo baseInitializeMediaVo = voCaptor.getValue();
        assertThat(baseInitializeMediaVo.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(baseInitializeMediaVo.getRelatedObjectId()).isEqualTo(RELATED_OBJECT_ID);
        assertThat(baseInitializeMediaVo.getFileType()).isEqualTo(FileType.RICH_TEXT_IMAGE);
        assertThat(baseInitializeMediaVo.getMediaOwnerType()).isEqualTo(MediaOwnerType.RICH_TEXT);
        assertThat(baseInitializeMediaVo.getVisibility()).isEqualTo(MediaVisibilityType.PRIVATE);
        assertThat(baseInitializeMediaVo.getOwnershipStatus()).isEqualTo(MediaFileOwnershipStatusType.OWNED);
        assertThat(urlCaptor.getValue().toString()).isEqualTo(IMAGE_URL);
    }

    @Test
    void should_throw_illegal_argument_exception_when_url_is_malformed() {
        InternalMediaInitializeFromUrlRequest request = new InternalMediaInitializeFromUrlRequest();
        request.setUrl("not a url");

        assertThatThrownBy(() -> internalMediaManager.initializeMediaFromUrl(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid URL: not a url");

        verifyNoInteractions(mediaOperationService);
    }

    @Test
    void should_retrieve_media_of_related_object() {
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        Optional<AccessibleMediaDto> media = Optional.of(accessibleMediaDto);
        when(mediaRetrieveService.retrieveAccessibleMediaWithRelatedObjectIdAndFileTypeOptional(RELATED_OBJECT_ID, null)).thenReturn(media);

        InternalMediaInitializeResponse response = internalMediaManager.retrieveMedia(MEDIA_ID, RELATED_OBJECT_ID);

        assertThat(response.getMedia()).isSameAs(accessibleMediaDto);
    }

    @Test
    void should_return_empty_response_when_related_object_has_no_media() {
        Optional<AccessibleMediaDto> media = Optional.empty();
        when(mediaRetrieveService.retrieveAccessibleMediaWithRelatedObjectIdAndFileTypeOptional(RELATED_OBJECT_ID, null)).thenReturn(media);

        InternalMediaInitializeResponse response = internalMediaManager.retrieveMedia(MEDIA_ID, RELATED_OBJECT_ID);

        assertThat(response.getMedia()).isNull();
    }

    @Test
    void should_retrieve_media_of_many_related_objects() {
        Set<String> relatedObjectIds = Set.of(RELATED_OBJECT_ID);
        List<FileType> fileTypes = List.of(FileType.MATERIAL_MEDIA);
        InternalBatchMediaRetrieveRequest request = new InternalBatchMediaRetrieveRequest();
        request.setRelatedObjectIds(relatedObjectIds);
        request.setFileTypes(fileTypes);
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        List<AccessibleMediaDto> mediaList = List.of(accessibleMediaDto);
        when(mediaRetrieveService.retrieveAllByRelatedObjectIds(relatedObjectIds, fileTypes)).thenReturn(mediaList);

        InternalBatchMediaRetrieveResponse response = internalMediaManager.retrieveMediaBatch(request);

        assertThat(response.getData()).containsExactly(accessibleMediaDto);
    }

    @Test
    void should_delete_media_for_responsible_account() {
        BaseResponse response = internalMediaManager.deleteMedia(MEDIA_ID, OWNER_ID);

        assertThat(response).isNotNull();
        ArgumentCaptor<RemoveMediaVo> captor = ArgumentCaptor.forClass(RemoveMediaVo.class);
        verify(mediaOperationService).deleteMedia(captor.capture());
        assertThat(captor.getValue().getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(captor.getValue().getResponsibleAccountId()).isEqualTo(OWNER_ID);
        assertThat(captor.getValue().getExistingPassiveId()).isNull();
    }
}
