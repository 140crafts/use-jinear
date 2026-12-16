package co.jinear.core.service.integration;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.integration.IntegrationInfoDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.integration.IntegrationInfoDto;
import co.jinear.core.model.entity.integration.IntegrationInfo;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.repository.IntegrationInfoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class IntegrationInfoRetrieveServiceTest extends BaseTest {

    private static final String INTEGRATION_INFO_ID = "integration-info-id";
    private static final String ACCOUNT_ID = "account-id";
    private static final String RELATED_OBJECT_ID = "google-user-info-id";

    @Mock
    private IntegrationInfoRepository integrationInfoRepository;
    @Mock
    private IntegrationInfoDtoConverter integrationInfoDtoConverter;

    private IntegrationInfoRetrieveService integrationInfoRetrieveService;

    @BeforeEach
    void setUp() {
        integrationInfoRetrieveService = new IntegrationInfoRetrieveService(integrationInfoRepository, integrationInfoDtoConverter);
    }

    @Test
    void should_return_the_active_integration_info_dto() {
        IntegrationInfo integrationInfo = new IntegrationInfo();
        IntegrationInfoDto dto = new IntegrationInfoDto();
        when(integrationInfoRepository.findByIntegrationInfoIdAndPassiveIdIsNull(INTEGRATION_INFO_ID)).thenReturn(Optional.of(integrationInfo));
        when(integrationInfoDtoConverter.map(integrationInfo)).thenReturn(dto);

        IntegrationInfoDto result = integrationInfoRetrieveService.retrieve(INTEGRATION_INFO_ID);

        assertThat(result).isSameAs(dto);
    }

    @Test
    void should_throw_not_found_exception_when_integration_info_is_not_active() {
        when(integrationInfoRepository.findByIntegrationInfoIdAndPassiveIdIsNull(INTEGRATION_INFO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> integrationInfoRetrieveService.retrieve(INTEGRATION_INFO_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_the_integration_info_dto_for_account_provider_and_related_object() {
        IntegrationInfo integrationInfo = new IntegrationInfo();
        IntegrationInfoDto dto = new IntegrationInfoDto();
        when(integrationInfoRepository.findByAccountIdAndProviderAndRelatedObjectIdAndPassiveIdIsNull(ACCOUNT_ID, IntegrationProvider.GOOGLE, RELATED_OBJECT_ID)).thenReturn(Optional.of(integrationInfo));
        when(integrationInfoDtoConverter.map(integrationInfo)).thenReturn(dto);

        Optional<IntegrationInfoDto> result = integrationInfoRetrieveService.retrieveIntegrationWithProvider(ACCOUNT_ID, IntegrationProvider.GOOGLE, RELATED_OBJECT_ID);

        assertThat(result).containsSame(dto);
    }

    @Test
    void should_return_empty_when_no_integration_info_exists_for_the_provider() {
        when(integrationInfoRepository.findByAccountIdAndProviderAndRelatedObjectIdAndPassiveIdIsNull(ACCOUNT_ID, IntegrationProvider.GOOGLE, RELATED_OBJECT_ID)).thenReturn(Optional.empty());

        Optional<IntegrationInfoDto> result = integrationInfoRetrieveService.retrieveIntegrationWithProvider(ACCOUNT_ID, IntegrationProvider.GOOGLE, RELATED_OBJECT_ID);

        assertThat(result).isEmpty();
    }
}
