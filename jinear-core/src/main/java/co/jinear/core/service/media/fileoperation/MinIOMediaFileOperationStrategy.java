package co.jinear.core.service.media.fileoperation;

import co.jinear.core.config.properties.MinIoProperties;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.vo.media.MediaInitializeResultVo;
import co.jinear.core.model.vo.media.WaitingMediaResultVo;
import io.minio.*;
import io.minio.errors.ErrorResponseException;
import io.minio.http.Method;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static co.jinear.core.system.FileStorageUtils.generatePath;

@Slf4j
@Service
@ConditionalOnProperty(value = "file-storage.minio.enabled", havingValue = "true")
public class MinIOMediaFileOperationStrategy implements MediaFileOperationStrategy {

    private static final String NO_SUCH_KEY = "NoSuchKey";
    private static final String RESPONSE_CONTENT_DISPOSITION_QUERY_PARAM = "response-content-disposition";

    private final MinIoProperties minIoProperties;
    private final MinioClient minioClient;
    private final MinioClient presignClient;

    public MinIOMediaFileOperationStrategy(MinIoProperties minIoProperties) throws Exception {
        this.minIoProperties = minIoProperties;
        this.minioClient = MinioClient.builder()
                .endpoint(minIoProperties.getEndpoint())
                .credentials(minIoProperties.getKey(), minIoProperties.getSecret())
                .build();
        // Presigned URLs must be signed against the public host the browser actually connects to.
        // SigV4 signs the Host header, so signing against the internal endpoint and rewriting the
        // host afterwards produces a signature the browser's request can never match (403). Building
        // presigned URLs is a local operation (no network round-trip) once a region is pinned, so this
        // client never needs to reach (or trust the TLS certificate of) the public files host.
        this.presignClient = MinioClient.builder()
                .endpoint(stripTrailingSlash(minIoProperties.getBasePath()))
                .credentials(minIoProperties.getKey(), minIoProperties.getSecret())
                .region("us-east-1")
                .build();
        checkAndInitializeBucket(minioClient, minIoProperties.getPublicBucketName(), Boolean.TRUE);
        checkAndInitializeBucket(minioClient, minIoProperties.getPrivateBucketName(), Boolean.FALSE);
    }

    @Override
    public WaitingMediaResultVo presignUrl(String path, String contentType, MediaVisibilityType visibility, long fileSizeInBytes) {
        try {
            String bucketName = MediaVisibilityType.PRIVATE.equals(visibility) ? minIoProperties.getPrivateBucketName() : minIoProperties.getPublicBucketName();
            Integer signedUrlDuration = minIoProperties.getSignedUrlDuration();
            GetPresignedObjectUrlArgs args = GetPresignedObjectUrlArgs.builder()
                    .method(Method.PUT)
                    .bucket(bucketName)
                    .object(path)
                    .expiry(signedUrlDuration, TimeUnit.MINUTES)
                    .extraHeaders(Map.of("Content-Type", contentType, "Content-Length", String.valueOf(fileSizeInBytes)))
                    .build();

            String presignedUrl = presignClient.getPresignedObjectUrl(args);

            ZonedDateTime uploadWindowExpiresAt = ZonedDateTime.now().plus(signedUrlDuration, ChronoUnit.MINUTES);
            WaitingMediaResultVo waitingMediaResultVo = new WaitingMediaResultVo(new URL(presignedUrl), uploadWindowExpiresAt);
            waitingMediaResultVo.setBucketName(bucketName);
            return waitingMediaResultVo;
        } catch (Exception e) {
            log.error("Error generating url", e);
            throw new BusinessException();
        }

    }

    @Override
    public boolean doesObjectExists(String bucketName, String path) {
        try {
            log.info("Does object exists has started. bucketName: {}, path: {}", bucketName, path);
            minioClient.statObject(StatObjectArgs.builder().bucket(bucketName).object(path).build());
            return Boolean.TRUE;
        } catch (ErrorResponseException e) {
            return !NO_SUCH_KEY.equals(e.errorResponse().code());
        } catch (Exception e) {
            log.error("Does object exists has failed.", e);
            throw new BusinessException();
        }
    }

    @Override
    public MediaInitializeResultVo save(MultipartFile file, MediaVisibilityType visibility, String path) {
        String bucketName = MediaVisibilityType.PRIVATE.equals(visibility) ? minIoProperties.getPrivateBucketName() : minIoProperties.getPublicBucketName();
        try {
            PutObjectArgs.Builder putObjectArgsBuilder = PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(path)
                    .stream(file.getInputStream(), file.getSize(), -1);

            Optional.of(file)
                    .map(MultipartFile::getContentType)
                    .ifPresent(putObjectArgsBuilder::contentType);
            minioClient.putObject(putObjectArgsBuilder.build());
            return new MediaInitializeResultVo(bucketName);
        } catch (Exception e) {
            log.error("Save media to storage has failed.", e);
            throw new BusinessException();
        }
    }

    @Override
    public MediaInitializeResultVo save(URL url, MediaVisibilityType visibility, String path, String contentType) {
        String bucketName = MediaVisibilityType.PRIVATE.equals(visibility) ? minIoProperties.getPrivateBucketName() : minIoProperties.getPublicBucketName();
        try {
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            long contentLength = connection.getContentLengthLong();

            try (InputStream inputStream = url.openStream()) {
                PutObjectArgs putObjectArgs = PutObjectArgs.builder()
                        .bucket(bucketName)
                        .object(path)
                        .stream(inputStream, contentLength, -1)
                        .contentType(contentType)
                        .build();

                minioClient.putObject(putObjectArgs);
                return new MediaInitializeResultVo(bucketName);
            }
        } catch (Exception e) {
            log.error("Save media to storage from URL has failed.", e);
            throw new BusinessException();
        }

    }

    @Override
    public void remove(String bucketName, String path) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucketName)
                    .object(path)
                    .build());
        } catch (Exception e) {
            log.error("Save media to storage has failed.", e);
            throw new BusinessException();
        }
    }

    @Override
    public String makePublic(String bucketName, String path) {
        if (minIoProperties.getPublicBucketName().equals(bucketName)) {
            log.info("Already public");
            return bucketName;
        }
        moveObject(minIoProperties.getPrivateBucketName(), minIoProperties.getPublicBucketName(), path);
        return minIoProperties.getPublicBucketName();
    }

    @Override
    public String makePrivate(String bucketName, String path) {
        if (minIoProperties.getPrivateBucketName().equals(bucketName)) {
            log.info("Already private");
            return bucketName;
        }
        moveObject(minIoProperties.getPublicBucketName(), minIoProperties.getPrivateBucketName(), path);
        return minIoProperties.getPrivateBucketName();
    }

    @Override
    public String getFullPath(String bucketName, MediaOwnerType mediaOwnerType, String relatedObjectId, FileType fileType, String mediaKey, String originalName) {
        return minIoProperties.getBasePath() + bucketName + java.io.File.separator + generatePath(mediaOwnerType, relatedObjectId, fileType, mediaKey, originalName);
    }

    @Override
    public MediaFileProviderType getType() {
        return MediaFileProviderType.MINIO;
    }

    @Override
    public URL generatePresignedDownloadUrl(String bucketName, String path) {
        log.info("Generating presigned GET URL for object [{}] in bucket [{}]", path, bucketName);
        return generatePresignedGetUrl(bucketName, path, Map.of());
    }

    @Override
    public URL generatePresignedDownloadUrlWithContentDisposition(String bucketName, String path, String contentDisposition) {
        log.info("Generating presigned GET URL with content disposition for object [{}] in bucket [{}]. contentDisposition: {}", path, bucketName, contentDisposition);
        Map<String, String> queryParams = Map.of(RESPONSE_CONTENT_DISPOSITION_QUERY_PARAM, contentDisposition);
        return generatePresignedGetUrl(bucketName, path, queryParams);
    }

    private URL generatePresignedGetUrl(String bucketName, String path, Map<String, String> queryParams) {
        try {
            GetPresignedObjectUrlArgs args = GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(bucketName)
                    .object(path)
                    .expiry(minIoProperties.getSignedUrlDuration(), TimeUnit.MINUTES)
                    .extraQueryParams(queryParams)
                    .build();
            String presignedUrl = presignClient.getPresignedObjectUrl(args);

            return new URL(presignedUrl);
        } catch (Exception e) {
            log.error("Error generating download url for path: {}", path, e);
            throw new BusinessException("Could not generate download URL.");
        }
    }

    private void moveObject(String sourceBucket, String destBucket, String object) {
        try {
            minioClient.copyObject(
                    CopyObjectArgs.builder()
                            .source(CopySource.builder()
                                    .bucket(sourceBucket)
                                    .object(object)
                                    .build())
                            .bucket(destBucket)
                            .object(object)
                            .build());
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(sourceBucket)
                            .object(object)
                            .build());
        } catch (Exception e) {
            log.error("Move object has failed. sourceBucket: {}, destBucket: {}, object: {}", sourceBucket, destBucket, object, e);
            throw new BusinessException();
        }
    }

    private static String stripTrailingSlash(String url) {
        if (url == null) {
            return null;
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private void checkAndInitializeBucket(MinioClient minioClient, String bucketName, boolean isPublic) throws Exception {
        boolean bucketExists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!bucketExists) {
            log.info("Creating bucket {}", bucketName);
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            if (isPublic) {
                log.info("Creating public policy");
                String policy = String.format("""
                             {
                                 "Version": "2012-10-17",
                                 "Statement": [
                                     {
                                         "Effect": "Allow",
                                         "Principal": {
                                             "AWS": ["*"]
                                         },
                                         "Action": ["s3:GetObject"],
                                         "Resource": ["arn:aws:s3:::%s/*"]
                                     }
                                 ]
                             }
                        """, bucketName);
                minioClient.setBucketPolicy(
                        SetBucketPolicyArgs.builder()
                                .bucket(bucketName)
                                .config(policy)
                                .build()
                );
            }
        }
    }
}
