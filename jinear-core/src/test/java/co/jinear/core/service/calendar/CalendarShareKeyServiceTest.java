package co.jinear.core.service.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.calendar.CalendarShareKeyDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.calendar.CalendarShareKeyDto;
import co.jinear.core.model.entity.calendar.CalendarShareKey;
import co.jinear.core.repository.calendar.CalendarShareKeyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CalendarShareKeyServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String SHAREABLE_KEY = "key-1";

    @Mock
    private CalendarShareKeyRepository calendarShareKeyRepository;
    @Mock
    private CalendarShareKeyDtoConverter calendarShareKeyDtoConverter;

    private CalendarShareKeyService calendarShareKeyService;

    @BeforeEach
    void setUp() {
        calendarShareKeyService = new CalendarShareKeyService(calendarShareKeyRepository, calendarShareKeyDtoConverter);
    }

    @Test
    void should_retrieve_share_key_by_its_value() {
        CalendarShareKey calendarShareKey = new CalendarShareKey();
        CalendarShareKeyDto dto = new CalendarShareKeyDto();
        when(calendarShareKeyRepository.findByShareableKeyAndPassiveIdIsNull(SHAREABLE_KEY)).thenReturn(Optional.of(calendarShareKey));
        when(calendarShareKeyDtoConverter.convert(calendarShareKey)).thenReturn(dto);

        CalendarShareKeyDto result = calendarShareKeyService.retrieveShareableKey(SHAREABLE_KEY);

        assertThat(result).isSameAs(dto);
    }

    @Test
    void should_throw_exception_when_share_key_value_is_unknown() {
        when(calendarShareKeyRepository.findByShareableKeyAndPassiveIdIsNull(SHAREABLE_KEY)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> calendarShareKeyService.retrieveShareableKey(SHAREABLE_KEY))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_existing_share_key_of_account_and_workspace_without_creating_one() {
        CalendarShareKey calendarShareKey = new CalendarShareKey();
        CalendarShareKeyDto dto = new CalendarShareKeyDto();
        when(calendarShareKeyRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(calendarShareKey));
        when(calendarShareKeyDtoConverter.convert(calendarShareKey)).thenReturn(dto);

        CalendarShareKeyDto result = calendarShareKeyService.retrieveShareableKey(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).isSameAs(dto);
        verify(calendarShareKeyRepository, never()).save(any(CalendarShareKey.class));
    }

    @Test
    void should_create_share_key_with_random_value_when_account_has_none() {
        CalendarShareKey saved = new CalendarShareKey();
        CalendarShareKeyDto dto = new CalendarShareKeyDto();
        when(calendarShareKeyRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());
        when(calendarShareKeyRepository.save(any(CalendarShareKey.class))).thenReturn(saved);
        when(calendarShareKeyDtoConverter.convert(saved)).thenReturn(dto);

        CalendarShareKeyDto result = calendarShareKeyService.retrieveShareableKey(ACCOUNT_ID, WORKSPACE_ID);

        ArgumentCaptor<CalendarShareKey> captor = ArgumentCaptor.forClass(CalendarShareKey.class);
        verify(calendarShareKeyRepository).save(captor.capture());
        assertThat(result).isSameAs(dto);
        assertThat(captor.getValue().getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(captor.getValue().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(captor.getValue().getShareableKey()).isNotBlank();
    }

    @Test
    void should_replace_share_key_value_on_refresh() {
        CalendarShareKey calendarShareKey = new CalendarShareKey();
        calendarShareKey.setShareableKey(SHAREABLE_KEY);
        when(calendarShareKeyRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(calendarShareKey));

        calendarShareKeyService.refreshShareableKey(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(calendarShareKey.getShareableKey()).isNotBlank().isNotEqualTo(SHAREABLE_KEY);
        verify(calendarShareKeyRepository).save(calendarShareKey);
    }

    @Test
    void should_throw_exception_on_refresh_when_account_has_no_share_key() {
        when(calendarShareKeyRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> calendarShareKeyService.refreshShareableKey(ACCOUNT_ID, WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);

        verify(calendarShareKeyRepository, never()).save(any(CalendarShareKey.class));
    }
}
