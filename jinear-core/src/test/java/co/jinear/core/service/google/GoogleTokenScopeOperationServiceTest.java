package co.jinear.core.service.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.google.GoogleTokenScopeDtoConverter;
import co.jinear.core.converter.google.InitializeGoogleTokenScopeVoToEntityConverter;
import co.jinear.core.model.dto.google.GoogleTokenScopeDto;
import co.jinear.core.model.entity.google.GoogleTokenScope;
import co.jinear.core.model.enumtype.google.GoogleScopeType;
import co.jinear.core.model.vo.google.InitializeGoogleTokenScopeVo;
import co.jinear.core.repository.GoogleTokenScopeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GoogleTokenScopeOperationServiceTest extends BaseTest {

    private static final String GOOGLE_TOKEN_ID = "google-token-id";
    private static final String PASSIVE_ID = "passive-id";

    @Mock
    private GoogleTokenScopeRepository googleTokenScopeRepository;
    @Mock
    private InitializeGoogleTokenScopeVoToEntityConverter initializeGoogleTokenScopeVoToEntityConverter;
    @Mock
    private GoogleTokenScopeDtoConverter googleTokenScopeDtoConverter;

    private GoogleTokenScopeOperationService googleTokenScopeOperationService;

    @BeforeEach
    void setUp() {
        googleTokenScopeOperationService = new GoogleTokenScopeOperationService(
                googleTokenScopeRepository,
                initializeGoogleTokenScopeVoToEntityConverter,
                googleTokenScopeDtoConverter
        );
    }

    @Test
    void should_save_one_scope_and_return_its_dto() {
        InitializeGoogleTokenScopeVo vo = new InitializeGoogleTokenScopeVo(GOOGLE_TOKEN_ID, GoogleScopeType.CALENDAR);
        GoogleTokenScope entity = new GoogleTokenScope();
        GoogleTokenScope saved = new GoogleTokenScope();
        GoogleTokenScopeDto dto = new GoogleTokenScopeDto();
        when(initializeGoogleTokenScopeVoToEntityConverter.convert(vo)).thenReturn(entity);
        when(googleTokenScopeRepository.save(entity)).thenReturn(saved);
        when(googleTokenScopeDtoConverter.convert(saved)).thenReturn(dto);

        GoogleTokenScopeDto result = googleTokenScopeOperationService.initialize(vo);

        assertThat(result).isSameAs(dto);
    }

    @Test
    void should_save_all_scopes_in_one_call_and_return_their_dtos() {
        InitializeGoogleTokenScopeVo firstVo = new InitializeGoogleTokenScopeVo(GOOGLE_TOKEN_ID, GoogleScopeType.OPEN_ID);
        InitializeGoogleTokenScopeVo secondVo = new InitializeGoogleTokenScopeVo(GOOGLE_TOKEN_ID, GoogleScopeType.CALENDAR);
        GoogleTokenScope firstEntity = new GoogleTokenScope();
        GoogleTokenScope secondEntity = new GoogleTokenScope();
        GoogleTokenScopeDto firstDto = new GoogleTokenScopeDto();
        GoogleTokenScopeDto secondDto = new GoogleTokenScopeDto();
        List<GoogleTokenScope> entities = List.of(firstEntity, secondEntity);
        when(initializeGoogleTokenScopeVoToEntityConverter.convert(firstVo)).thenReturn(firstEntity);
        when(initializeGoogleTokenScopeVoToEntityConverter.convert(secondVo)).thenReturn(secondEntity);
        when(googleTokenScopeRepository.saveAll(entities)).thenReturn(entities);
        when(googleTokenScopeDtoConverter.convert(firstEntity)).thenReturn(firstDto);
        when(googleTokenScopeDtoConverter.convert(secondEntity)).thenReturn(secondDto);

        List<GoogleTokenScopeDto> result = googleTokenScopeOperationService.initializeAll(List.of(firstVo, secondVo));

        assertThat(result).containsExactly(firstDto, secondDto);
    }

    @Test
    void should_return_empty_list_when_no_scopes_are_given() {
        List<GoogleTokenScope> noEntities = List.of();
        when(googleTokenScopeRepository.saveAll(noEntities)).thenReturn(noEntities);

        List<GoogleTokenScopeDto> result = googleTokenScopeOperationService.initializeAll(List.of());

        assertThat(result).isEmpty();
    }

    @Test
    void should_mark_all_scopes_of_the_token_as_passive() {
        googleTokenScopeOperationService.removeAllWithGoogleTokenId(GOOGLE_TOKEN_ID, PASSIVE_ID);

        verify(googleTokenScopeRepository).updateAllAsPassiveWithGoogleTokenId(GOOGLE_TOKEN_ID, PASSIVE_ID);
    }
}
