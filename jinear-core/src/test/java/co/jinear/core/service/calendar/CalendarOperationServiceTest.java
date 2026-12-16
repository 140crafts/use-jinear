package co.jinear.core.service.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.calendar.Calendar;
import co.jinear.core.model.vo.calendar.AddCalendarMemberVo;
import co.jinear.core.model.vo.calendar.InitializeCalendarVo;
import co.jinear.core.repository.calendar.CalendarRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CalendarOperationServiceTest extends BaseTest {

    private static final String CALENDAR_ID = "calendar-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String INITIALIZED_BY = "account-1";
    private static final String INTEGRATION_INFO_ID = "integration-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private CalendarRepository calendarRepository;
    @Mock
    private CalendarMemberOperationService calendarMemberOperationService;
    @Mock
    private CalendarRetrieveService calendarRetrieveService;
    @Mock
    private PassiveService passiveService;

    private CalendarOperationService calendarOperationService;

    @BeforeEach
    void setUp() {
        calendarOperationService = new CalendarOperationService(
                calendarRepository,
                calendarMemberOperationService,
                calendarRetrieveService,
                passiveService
        );
    }

    @Test
    void should_save_calendar_and_add_its_initializer_as_first_member() {
        InitializeCalendarVo vo = new InitializeCalendarVo();
        vo.setWorkspaceId(WORKSPACE_ID);
        vo.setInitializedBy(INITIALIZED_BY);
        vo.setIntegrationInfoId(INTEGRATION_INFO_ID);
        vo.setName("Google calendar");
        Calendar saved = new Calendar();
        saved.setCalendarId(CALENDAR_ID);
        saved.setWorkspaceId(WORKSPACE_ID);
        saved.setInitializedBy(INITIALIZED_BY);
        when(calendarRepository.save(any(Calendar.class))).thenReturn(saved);

        calendarOperationService.initializeCalendar(vo);

        ArgumentCaptor<Calendar> calendarCaptor = ArgumentCaptor.forClass(Calendar.class);
        ArgumentCaptor<AddCalendarMemberVo> memberCaptor = ArgumentCaptor.forClass(AddCalendarMemberVo.class);
        InOrder inOrder = inOrder(calendarRepository, calendarMemberOperationService);
        inOrder.verify(calendarRepository).save(calendarCaptor.capture());
        inOrder.verify(calendarMemberOperationService).addCalendarMember(memberCaptor.capture());
        assertThat(calendarCaptor.getValue().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(calendarCaptor.getValue().getInitializedBy()).isEqualTo(INITIALIZED_BY);
        assertThat(calendarCaptor.getValue().getIntegrationInfoId()).isEqualTo(INTEGRATION_INFO_ID);
        assertThat(calendarCaptor.getValue().getName()).isEqualTo("Google calendar");
        assertThat(memberCaptor.getValue().getAccountId()).isEqualTo(INITIALIZED_BY);
        assertThat(memberCaptor.getValue().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(memberCaptor.getValue().getCalendarId()).isEqualTo(CALENDAR_ID);
    }

    @Test
    void should_set_passive_id_on_calendar_and_return_it() {
        Calendar calendar = new Calendar();
        when(calendarRetrieveService.retrieveEntity(CALENDAR_ID)).thenReturn(calendar);
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        String result = calendarOperationService.passivizeCalendar(CALENDAR_ID);

        assertThat(result).isEqualTo(PASSIVE_ID);
        assertThat(calendar.getPassiveId()).isEqualTo(PASSIVE_ID);
    }

    @Test
    void should_not_create_passive_when_calendar_is_not_found() {
        when(calendarRetrieveService.retrieveEntity(CALENDAR_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> calendarOperationService.passivizeCalendar(CALENDAR_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(passiveService);
    }
}
