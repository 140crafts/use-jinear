package co.jinear.core.service.media;

import co.jinear.core.config.properties.FileStorageProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.system.gcloud.vision.CloudVision;
import co.jinear.core.system.gcloud.vision.GVisionApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class MediaValidatorTest extends BaseTest {

    private static final int TEN_MEGABYTES = 10 * 1024 * 1024;

    @Mock
    private FileStorageProperties fileStorageProperties;
    @Mock
    private GVisionApiResponse visionApiResponse;

    private MediaValidator mediaValidator;

    private MultipartFile file;

    @BeforeEach
    void setUp() {
        mediaValidator = new MediaValidator(fileStorageProperties);
        file = new MockMultipartFile("file", "photo.png", "image/png", new byte[]{1, 2, 3});
    }

    @Test
    void should_skip_the_vision_check_when_explicit_content_check_is_disabled() {
        when(fileStorageProperties.getExplicitContentCheckEnabled()).thenReturn(Boolean.FALSE);

        try (MockedStatic<CloudVision> cloudVision = mockStatic(CloudVision.class)) {
            assertThatCode(() -> mediaValidator.validateForSafeImage(file))
                    .doesNotThrowAnyException();

            cloudVision.verifyNoInteractions();
        }
    }

    @Test
    void should_skip_the_vision_check_when_explicit_content_flag_is_missing() {
        when(fileStorageProperties.getExplicitContentCheckEnabled()).thenReturn(null);

        try (MockedStatic<CloudVision> cloudVision = mockStatic(CloudVision.class)) {
            assertThatCode(() -> mediaValidator.validateForSafeImage(file))
                    .doesNotThrowAnyException();

            cloudVision.verifyNoInteractions();
        }
    }

    @Test
    void should_accept_image_the_vision_check_marks_as_safe() {
        when(fileStorageProperties.getExplicitContentCheckEnabled()).thenReturn(Boolean.TRUE);
        when(visionApiResponse.getIsSafe()).thenReturn(Boolean.TRUE);

        try (MockedStatic<CloudVision> cloudVision = mockStatic(CloudVision.class)) {
            cloudVision.when(() -> CloudVision.analyzeImage(file)).thenReturn(visionApiResponse);

            assertThatCode(() -> mediaValidator.validateForSafeImage(file))
                    .doesNotThrowAnyException();
        }
    }

    @Test
    void should_throw_exception_when_the_vision_check_marks_the_image_as_unsafe() {
        when(fileStorageProperties.getExplicitContentCheckEnabled()).thenReturn(Boolean.TRUE);
        when(visionApiResponse.getIsSafe()).thenReturn(Boolean.FALSE);

        try (MockedStatic<CloudVision> cloudVision = mockStatic(CloudVision.class)) {
            cloudVision.when(() -> CloudVision.analyzeImage(file)).thenReturn(visionApiResponse);

            assertThatThrownBy(() -> mediaValidator.validateForSafeImage(file))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("media.explicit.content");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"image/jpeg", "image/png", "image/gif", "image/webp"})
    void should_accept_cover_image_of_ten_megabytes(String contentType) {
        MultipartFile coverImage = new MockMultipartFile("file", "cover", contentType, new byte[TEN_MEGABYTES]);

        assertThatCode(() -> mediaValidator.validateCoverImageTypeAndSize(coverImage))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_cover_image_is_larger_than_ten_megabytes() {
        MultipartFile coverImage = new MockMultipartFile("file", "cover.png", "image/png", new byte[TEN_MEGABYTES + 1]);

        assertCoverImageIsRefused(coverImage);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"image/svg+xml", "text/html", "application/pdf", "video/mp4"})
    void should_throw_exception_when_cover_image_has_another_type(String contentType) {
        MultipartFile coverImage = new MockMultipartFile("file", "cover", contentType, new byte[]{1, 2, 3});

        assertCoverImageIsRefused(coverImage);
    }

    private void assertCoverImageIsRefused(MultipartFile coverImage) {
        assertThatThrownBy(() -> mediaValidator.validateCoverImageTypeAndSize(coverImage))
                .isInstanceOf(BusinessException.class)
                .hasMessage("media.cover-image.type-or-size-not-valid")
                .extracting("arguments")
                .isEqualTo(new Object[]{10});
    }
}
