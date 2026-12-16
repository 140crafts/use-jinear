package co.jinear.core.service.integration;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.integration.IntegrationInfoDtoConverter;
import co.jinear.core.model.dto.integration.IntegrationInfoDto;
import co.jinear.core.model.entity.integration.IntegrationInfo;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.model.vo.integration.InitializeIntegrationVo;
import co.jinear.core.repository.IntegrationInfoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IntegrationInfoOperationServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-id";
    private static final String RELATED_OBJECT_ID = "google-user-info-id";

    @Mock
    private IntegrationInfoRepository integrationInfoRepository;
    @Mock
    private IntegrationInfoDtoConverter integrationInfoDtoConverter;

    private IntegrationInfoOperationService integrationInfoOperationService;

    @BeforeEach
    void setUp() {
        integrationInfoOperationService = new IntegrationInfoOperationService(integrationInfoRepository, integrationInfoDtoConverter);
    }

    @Test
    void should_save_integration_info_with_the_vo_values_and_return_its_dto() {
        InitializeIntegrationVo vo = new InitializeIntegrationVo(IntegrationProvider.GOOGLE, ACCOUNT_ID, RELATED_OBJECT_ID);
        IntegrationInfo saved = new IntegrationInfo();
        IntegrationInfoDto dto = new IntegrationInfoDto();
        when(integrationInfoRepository.save(any(IntegrationInfo.class))).thenReturn(saved);
        when(integrationInfoDtoConverter.map(saved)).thenReturn(dto);

        IntegrationInfoDto result = integrationInfoOperationService.initializeIntegration(vo);

        ArgumentCaptor<IntegrationInfo> entityCaptor = ArgumentCaptor.forClass(IntegrationInfo.class);
        verify(integrationInfoRepository).save(entityCaptor.capture());
        IntegrationInfo entity = entityCaptor.getValue();
        assertThat(result).isSameAs(dto);
        assertThat(entity.getProvider()).isEqualTo(IntegrationProvider.GOOGLE);
        assertThat(entity.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(entity.getRelatedObjectId()).isEqualTo(RELATED_OBJECT_ID);
    }
}
