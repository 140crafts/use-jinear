package co.jinear.core.service.media;

import co.jinear.core.config.properties.FileStorageProperties;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.system.gcloud.vision.CloudVision;
import co.jinear.core.system.gcloud.vision.GVisionApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaValidator {

    private static final String IMAGE_TYPE_OR_SIZE_NOT_VALID_MESSAGE_KEY = "media.image.type-or-size-not-valid";
    private static final Set<String> ACCEPTED_IMAGE_CONTENT_TYPES = Set.of(MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE, MediaType.IMAGE_GIF_VALUE, "image/webp");
    private static final int MAX_IMAGE_SIZE_IN_MB = 10;
    private static final long MAX_IMAGE_SIZE_IN_BYTES = MAX_IMAGE_SIZE_IN_MB * 1024L * 1024L;

    private static final int IMAGE_SIGNATURE_LENGTH = 12;
    private static final Pattern ACCEPTED_IMAGE_SIGNATURES = Pattern.compile(
            "^(?:\\xFF\\xD8\\xFF|\\x89PNG\\r\\n\\x1A\\n|GIF8[79]a|RIFF.{4}WEBP)",
            Pattern.DOTALL);

    private final FileStorageProperties fileStorageProperties;

    public void validateForSafeImage(MultipartFile file) {
        if (Boolean.TRUE.equals(fileStorageProperties.getExplicitContentCheckEnabled()) && containsExplicitContent(file)) {
            log.info("File contains explicit content.");
            throw new BusinessException("media.explicit.content");
        }
    }

    public void validateImageTypeAndSize(MultipartFile file) {
        if (!hasAcceptedImageContentType(file) || file.getSize() > MAX_IMAGE_SIZE_IN_BYTES) {
            log.info("Image type or size is not valid. contentType: {}, size: {}", file.getContentType(), file.getSize());
            throw new BusinessException(IMAGE_TYPE_OR_SIZE_NOT_VALID_MESSAGE_KEY, MAX_IMAGE_SIZE_IN_MB);
        }
    }

    public void validateImageContent(MultipartFile file) {
        if (!ACCEPTED_IMAGE_SIGNATURES.matcher(readImageSignature(file)).find()) {
            log.info("Image content is not valid. contentType: {}", file.getContentType());
            throw new BusinessException(IMAGE_TYPE_OR_SIZE_NOT_VALID_MESSAGE_KEY, MAX_IMAGE_SIZE_IN_MB);
        }
    }

    private String readImageSignature(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            return new String(inputStream.readNBytes(IMAGE_SIGNATURE_LENGTH), StandardCharsets.ISO_8859_1);
        } catch (IOException e) {
            log.error("Image content could not be read.", e);
            throw new BusinessException();
        }
    }

    private boolean hasAcceptedImageContentType(MultipartFile file) {
        return Optional.of(file)
                .map(MultipartFile::getContentType)
                .filter(ACCEPTED_IMAGE_CONTENT_TYPES::contains)
                .isPresent();
    }

    private boolean containsExplicitContent(MultipartFile file) {
        log.info("Contains explicit content for file has started.");
        GVisionApiResponse visionApiResponse = CloudVision.analyzeImage(file);
        log.info("Contains explicit content for file has finished. visionApiResponse: {}", visionApiResponse);
        return !visionApiResponse.getIsSafe();
    }
}
