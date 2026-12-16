package co.jinear.core.service.media.fileoperation;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class MediaFileOperationServiceFactoryTest extends BaseTest {

    @Mock
    private MediaFileOperationStrategy minioStrategy;
    @Mock
    private MediaFileOperationStrategy gcloudStrategy;

    @Test
    void should_return_the_strategy_registered_for_each_provider() {
        when(minioStrategy.getType()).thenReturn(MediaFileProviderType.MINIO);
        when(gcloudStrategy.getType()).thenReturn(MediaFileProviderType.GCLOUD);
        MediaFileOperationServiceFactory factory = new MediaFileOperationServiceFactory(List.of(minioStrategy, gcloudStrategy));

        MediaFileOperationStrategy minioResult = factory.getStrategy(MediaFileProviderType.MINIO);
        MediaFileOperationStrategy gcloudResult = factory.getStrategy(MediaFileProviderType.GCLOUD);

        assertThat(minioResult).isSameAs(minioStrategy);
        assertThat(gcloudResult).isSameAs(gcloudStrategy);
    }

    @Test
    void should_throw_exception_when_no_strategy_is_registered_for_the_provider() {
        when(minioStrategy.getType()).thenReturn(MediaFileProviderType.MINIO);
        MediaFileOperationServiceFactory factory = new MediaFileOperationServiceFactory(List.of(minioStrategy));

        assertThatThrownBy(() -> factory.getStrategy(MediaFileProviderType.GCLOUD))
                .isInstanceOf(BusinessException.class);
    }
}
