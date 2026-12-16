package co.jinear.core.service.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.google.GoogleTokenToDtoConverter;
import co.jinear.core.converter.google.InitializeOrUpdateGoogleAuthTokenVoToEntityConverter;
import co.jinear.core.model.dto.google.GoogleTokenDto;
import co.jinear.core.model.entity.google.GoogleToken;
import co.jinear.core.model.vo.google.InitializeOrUpdateGoogleAuthTokenVo;
import co.jinear.core.repository.GoogleTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class GoogleTokenOperationServiceTest extends BaseTest {

    private static final String GOOGLE_USER_INFO_ID = "google-user-info-id";

    @Mock
    private GoogleTokenRepository googleTokenRepository;
    @Mock
    private InitializeOrUpdateGoogleAuthTokenVoToEntityConverter initializeOrUpdateGoogleAuthTokenVoToEntityConverter;
    @Mock
    private GoogleTokenToDtoConverter googleTokenToDtoConverter;
    @Mock
    private GoogleTokenRetrieveService googleTokenRetrieveService;

    private GoogleTokenOperationService googleTokenOperationService;

    @BeforeEach
    void setUp() {
        googleTokenOperationService = new GoogleTokenOperationService(
                googleTokenRepository,
                initializeOrUpdateGoogleAuthTokenVoToEntityConverter,
                googleTokenToDtoConverter,
                googleTokenRetrieveService
        );
    }

    @Test
    void should_create_a_new_token_when_none_exists_for_the_google_user() {
        InitializeOrUpdateGoogleAuthTokenVo vo = buildVo();
        Optional<GoogleToken> noExistingToken = Optional.empty();
        GoogleToken mapped = new GoogleToken();
        GoogleToken saved = new GoogleToken();
        GoogleTokenDto googleTokenDto = new GoogleTokenDto();
        when(googleTokenRetrieveService.retrieveEntityOptional(GOOGLE_USER_INFO_ID)).thenReturn(noExistingToken);
        when(initializeOrUpdateGoogleAuthTokenVoToEntityConverter.map(vo, noExistingToken)).thenReturn(mapped);
        when(googleTokenRepository.save(mapped)).thenReturn(saved);
        when(googleTokenToDtoConverter.convert(saved)).thenReturn(googleTokenDto);

        GoogleTokenDto result = googleTokenOperationService.initializeOrUpdateGoogleToken(vo);

        assertThat(result).isSameAs(googleTokenDto);
    }

    @Test
    void should_update_the_existing_token_when_one_exists_for_the_google_user() {
        InitializeOrUpdateGoogleAuthTokenVo vo = buildVo();
        GoogleToken existing = new GoogleToken();
        Optional<GoogleToken> existingToken = Optional.of(existing);
        GoogleToken saved = new GoogleToken();
        GoogleTokenDto googleTokenDto = new GoogleTokenDto();
        when(googleTokenRetrieveService.retrieveEntityOptional(GOOGLE_USER_INFO_ID)).thenReturn(existingToken);
        when(initializeOrUpdateGoogleAuthTokenVoToEntityConverter.map(vo, existingToken)).thenReturn(existing);
        when(googleTokenRepository.save(existing)).thenReturn(saved);
        when(googleTokenToDtoConverter.convert(saved)).thenReturn(googleTokenDto);

        GoogleTokenDto result = googleTokenOperationService.initializeOrUpdateGoogleToken(vo);

        assertThat(result).isSameAs(googleTokenDto);
        InOrder inOrder = Mockito.inOrder(googleTokenRetrieveService, initializeOrUpdateGoogleAuthTokenVoToEntityConverter, googleTokenRepository);
        inOrder.verify(googleTokenRetrieveService).retrieveEntityOptional(GOOGLE_USER_INFO_ID);
        inOrder.verify(initializeOrUpdateGoogleAuthTokenVoToEntityConverter).map(vo, existingToken);
        inOrder.verify(googleTokenRepository).save(existing);
    }

    private InitializeOrUpdateGoogleAuthTokenVo buildVo() {
        InitializeOrUpdateGoogleAuthTokenVo vo = new InitializeOrUpdateGoogleAuthTokenVo();
        vo.setGoogleUserInfoId(GOOGLE_USER_INFO_ID);
        return vo;
    }
}
