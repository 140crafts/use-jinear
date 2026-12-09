package co.jinear.core.service.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.notification.NotificationTargetDtoConverter;
import co.jinear.core.model.dto.notification.NotificationTargetDto;
import co.jinear.core.model.entity.notification.NotificationTarget;
import co.jinear.core.repository.NotificationTargetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class NotificationTargetRetrieveServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String EXTERNAL_TARGET_ID = "token-1";

    @Mock
    private NotificationTargetRepository notificationTargetRepository;
    @Mock
    private NotificationTargetDtoConverter notificationTargetDtoConverter;

    private NotificationTargetRetrieveService notificationTargetRetrieveService;

    @BeforeEach
    void setUp() {
        notificationTargetRetrieveService = new NotificationTargetRetrieveService(notificationTargetRepository, notificationTargetDtoConverter);
    }

    @Test
    void should_retrieve_latest_active_target_of_the_session() {
        NotificationTarget notificationTarget = new NotificationTarget();
        when(notificationTargetRepository.findFirstBySessionInfoIdAndPassiveIdIsNullOrderByCreatedDateDesc(SESSION_ID)).thenReturn(Optional.of(notificationTarget));

        Optional<NotificationTarget> result = notificationTargetRetrieveService.retrieveEntityBySessionId(SESSION_ID);

        assertThat(result).containsSame(notificationTarget);
    }

    @Test
    void should_retrieve_empty_when_session_has_no_target() {
        when(notificationTargetRepository.findFirstBySessionInfoIdAndPassiveIdIsNullOrderByCreatedDateDesc(SESSION_ID)).thenReturn(Optional.empty());

        Optional<NotificationTarget> result = notificationTargetRetrieveService.retrieveEntityBySessionId(SESSION_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_retrieve_target_by_session_and_external_target_id() {
        NotificationTarget notificationTarget = new NotificationTarget();
        when(notificationTargetRepository.findFirstBySessionInfoIdAndExternalTargetIdAndPassiveIdIsNull(SESSION_ID, EXTERNAL_TARGET_ID)).thenReturn(Optional.of(notificationTarget));

        Optional<NotificationTarget> result = notificationTargetRetrieveService.retrieveEntityBySessionIdAndExternalTargetId(SESSION_ID, EXTERNAL_TARGET_ID);

        assertThat(result).containsSame(notificationTarget);
    }

    @Test
    void should_retrieve_the_five_latest_active_targets_of_the_account() {
        NotificationTarget notificationTarget = new NotificationTarget();
        NotificationTargetDto targetDto = new NotificationTargetDto();
        when(notificationTargetRepository.findAllByAccountIdAndPassiveIdIsNullOrderByCreatedDateDesc(ACCOUNT_ID, PageRequest.of(0, 5))).thenReturn(List.of(notificationTarget));
        when(notificationTargetDtoConverter.convert(notificationTarget)).thenReturn(targetDto);

        List<NotificationTargetDto> result = notificationTargetRetrieveService.retrieveLatestAccountTargets(ACCOUNT_ID);

        assertThat(result).containsExactly(targetDto);
    }
}
