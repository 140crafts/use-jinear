package co.jinear.core.service.username;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.username.UsernameConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.username.UsernameDto;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.enumtype.username.UsernameRelatedObjectType;
import co.jinear.core.model.vo.username.InitializeUsernameVo;
import co.jinear.core.repository.ReservedUsernameRepository;
import co.jinear.core.repository.UsernameRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UsernameServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String REQUESTED_USERNAME = "Çağdaş.Tunca";
    private static final String NORMALIZED_USERNAME = "cagdas.tunca";
    private static final String TAKEN_USERNAME = "newcomer";
    private static final String APPENDED_USERNAME_PATTERN = "newcomer\\d{1,3}";

    @Mock
    private UsernameRepository usernameRepository;
    @Mock
    private ReservedUsernameRepository reservedUsernameRepository;
    @Mock
    private UsernameConverter usernameConverter;

    private UsernameService usernameService;

    @BeforeEach
    void setUp() {
        usernameService = new UsernameService(
                usernameRepository,
                reservedUsernameRepository,
                usernameConverter
        );
    }

    @Test
    void should_assign_normalized_username_to_related_object() {
        UsernameDto usernameDto = new UsernameDto();
        when(usernameRepository.countAllByRelatedObjectIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(0L);
        when(reservedUsernameRepository.countAllByUsername(REQUESTED_USERNAME)).thenReturn(0L);
        when(usernameRepository.findByUsername(NORMALIZED_USERNAME)).thenReturn(Optional.empty());
        when(usernameRepository.save(any(Username.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(usernameConverter.map(any(Username.class))).thenReturn(usernameDto);

        UsernameDto assigned = usernameService.assignUsername(buildInitializeUsernameVo(REQUESTED_USERNAME, Boolean.FALSE));

        assertThat(assigned).isSameAs(usernameDto);
        ArgumentCaptor<Username> usernameCaptor = ArgumentCaptor.forClass(Username.class);
        verify(usernameRepository).save(usernameCaptor.capture());
        Username saved = usernameCaptor.getValue();
        assertThat(saved.getUsername()).isEqualTo(NORMALIZED_USERNAME);
        assertThat(saved.getRelatedObjectId()).isEqualTo(ACCOUNT_ID);
        assertThat(saved.getRelatedObjectType()).isEqualTo(UsernameRelatedObjectType.ACCOUNT);
    }

    @Test
    void should_throw_exception_when_related_object_already_has_username() {
        when(usernameRepository.countAllByRelatedObjectIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(1L);

        assertThatThrownBy(() -> usernameService.assignUsername(buildInitializeUsernameVo(REQUESTED_USERNAME, Boolean.TRUE)))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(reservedUsernameRepository);
        verify(usernameRepository, never()).save(any(Username.class));
    }

    @Test
    void should_throw_exception_when_username_is_reserved() {
        when(usernameRepository.countAllByRelatedObjectIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(0L);
        when(reservedUsernameRepository.countAllByUsername(TAKEN_USERNAME)).thenReturn(1L);

        assertThatThrownBy(() -> usernameService.assignUsername(buildInitializeUsernameVo(TAKEN_USERNAME, Boolean.TRUE)))
                .isInstanceOf(BusinessException.class);

        verify(usernameRepository, never()).findByUsername(anyString());
        verify(usernameRepository, never()).save(any(Username.class));
    }

    @Test
    void should_throw_username_taken_when_collision_is_not_allowed() {
        when(usernameRepository.countAllByRelatedObjectIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(0L);
        when(reservedUsernameRepository.countAllByUsername(TAKEN_USERNAME)).thenReturn(0L);
        when(usernameRepository.findByUsername(TAKEN_USERNAME)).thenReturn(Optional.of(new Username()));

        assertThatThrownBy(() -> usernameService.assignUsername(buildInitializeUsernameVo(TAKEN_USERNAME, Boolean.FALSE)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("username.taken");

        verify(usernameRepository, never()).save(any(Username.class));
    }

    @Test
    void should_append_number_and_retry_when_username_is_taken_and_collision_is_allowed() {
        when(usernameRepository.countAllByRelatedObjectIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(0L);
        when(reservedUsernameRepository.countAllByUsername(anyString())).thenReturn(0L);
        when(usernameRepository.findByUsername(anyString())).thenAnswer(invocation -> {
            String username = invocation.getArgument(0);
            return TAKEN_USERNAME.equals(username) ? Optional.of(new Username()) : Optional.empty();
        });
        when(usernameRepository.save(any(Username.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(usernameConverter.map(any(Username.class))).thenReturn(new UsernameDto());

        usernameService.assignUsername(buildInitializeUsernameVo(TAKEN_USERNAME, Boolean.TRUE));

        ArgumentCaptor<Username> usernameCaptor = ArgumentCaptor.forClass(Username.class);
        verify(usernameRepository).save(usernameCaptor.capture());
        assertThat(usernameCaptor.getValue().getUsername()).matches(APPENDED_USERNAME_PATTERN);
    }

    private InitializeUsernameVo buildInitializeUsernameVo(String username, Boolean appendRandomStrOnCollision) {
        InitializeUsernameVo initializeUsernameVo = new InitializeUsernameVo();
        initializeUsernameVo.setRelatedObjectId(ACCOUNT_ID);
        initializeUsernameVo.setRelatedObjectType(UsernameRelatedObjectType.ACCOUNT);
        initializeUsernameVo.setUsername(username);
        initializeUsernameVo.setAppendRandomStrOnCollision(appendRandomStrOnCollision);
        return initializeUsernameVo;
    }
}
