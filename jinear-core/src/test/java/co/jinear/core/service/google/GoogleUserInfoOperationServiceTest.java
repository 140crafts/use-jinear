package co.jinear.core.service.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.google.GoogleUserInfoToDtoConverter;
import co.jinear.core.converter.google.InitializeOrUpdateTokenInfoVoToEntityConverter;
import co.jinear.core.model.dto.google.GoogleUserInfoDto;
import co.jinear.core.model.entity.google.GoogleUserInfo;
import co.jinear.core.model.vo.google.InitializeOrUpdateTokenInfoVo;
import co.jinear.core.repository.GoogleUserInfoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GoogleUserInfoOperationServiceTest extends BaseTest {

    private static final String SUB = "google-sub";
    private static final String EMAIL = "user@jinear.test";

    @Mock
    private GoogleUserInfoRepository googleUserInfoRepository;
    @Mock
    private GoogleUserInfoRetrieveService googleUserInfoRetrieveService;
    @Mock
    private InitializeOrUpdateTokenInfoVoToEntityConverter initializeOrUpdateTokenInfoVoToEntityConverter;
    @Mock
    private GoogleUserInfoToDtoConverter googleUserInfoToDtoConverter;

    private GoogleUserInfoOperationService googleUserInfoOperationService;

    @BeforeEach
    void setUp() {
        googleUserInfoOperationService = new GoogleUserInfoOperationService(
                googleUserInfoRepository,
                googleUserInfoRetrieveService,
                initializeOrUpdateTokenInfoVoToEntityConverter,
                googleUserInfoToDtoConverter
        );
    }

    @Test
    void should_create_user_info_when_none_exists_for_the_sub_and_email() {
        InitializeOrUpdateTokenInfoVo vo = buildVo();
        Optional<GoogleUserInfo> noExistingInfo = Optional.empty();
        GoogleUserInfo mapped = new GoogleUserInfo();
        GoogleUserInfo saved = new GoogleUserInfo();
        GoogleUserInfoDto dto = new GoogleUserInfoDto();
        when(googleUserInfoRetrieveService.retrieveEntity(SUB, EMAIL)).thenReturn(noExistingInfo);
        when(initializeOrUpdateTokenInfoVoToEntityConverter.map(vo, noExistingInfo)).thenReturn(mapped);
        when(googleUserInfoRepository.save(mapped)).thenReturn(saved);
        when(googleUserInfoToDtoConverter.convert(saved)).thenReturn(dto);

        GoogleUserInfoDto result = googleUserInfoOperationService.initializeOrUpdateGoogleUserInfo(vo);

        assertThat(result).isSameAs(dto);
    }

    @Test
    void should_update_the_existing_user_info_when_one_exists() {
        InitializeOrUpdateTokenInfoVo vo = buildVo();
        GoogleUserInfo existing = new GoogleUserInfo();
        Optional<GoogleUserInfo> existingInfo = Optional.of(existing);
        GoogleUserInfoDto dto = new GoogleUserInfoDto();
        when(googleUserInfoRetrieveService.retrieveEntity(SUB, EMAIL)).thenReturn(existingInfo);
        when(initializeOrUpdateTokenInfoVoToEntityConverter.map(vo, existingInfo)).thenReturn(existing);
        when(googleUserInfoRepository.save(existing)).thenReturn(existing);
        when(googleUserInfoToDtoConverter.convert(existing)).thenReturn(dto);

        GoogleUserInfoDto result = googleUserInfoOperationService.initializeOrUpdateGoogleUserInfo(vo);

        assertThat(result).isSameAs(dto);
        verify(googleUserInfoRepository).save(existing);
    }

    private InitializeOrUpdateTokenInfoVo buildVo() {
        InitializeOrUpdateTokenInfoVo vo = new InitializeOrUpdateTokenInfoVo();
        vo.setSub(SUB);
        vo.setEmail(EMAIL);
        return vo;
    }
}
