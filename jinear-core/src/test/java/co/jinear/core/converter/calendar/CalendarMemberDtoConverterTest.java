package co.jinear.core.converter.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.account.AccountRoleDto;
import co.jinear.core.model.dto.calendar.CalendarDto;
import co.jinear.core.model.dto.calendar.CalendarMemberDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.account.AccountRole;
import co.jinear.core.model.entity.calendar.Calendar;
import co.jinear.core.model.entity.calendar.CalendarMember;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class CalendarMemberDtoConverterTest extends BaseTest {

    private static final String CALENDAR_MEMBER_ID = "calendar-member-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String CALENDAR_ID = "calendar-1";
    private static final String USERNAME = "jane";
    private static final String EMAIL = "jane@jinear.test";
    private static final String TIME_ZONE = "Europe/Istanbul";

    @Mock
    private CalendarDtoConverter calendarDtoConverter;

    private CalendarMemberDtoConverter calendarMemberDtoConverter;

    @BeforeEach
    void setUp() {
        calendarMemberDtoConverter = new CalendarMemberDtoConverterImpl(calendarDtoConverter);
    }

    @Test
    void should_map_member_with_account_username_roles_and_calendar() {
        Calendar calendar = new Calendar();
        CalendarDto calendarDto = new CalendarDto();
        Account account = account();
        CalendarMember calendarMember = new CalendarMember();
        calendarMember.setCalendarMemberId(CALENDAR_MEMBER_ID);
        calendarMember.setAccountId(ACCOUNT_ID);
        calendarMember.setWorkspaceId(WORKSPACE_ID);
        calendarMember.setCalendarId(CALENDAR_ID);
        calendarMember.setAccount(account);
        calendarMember.setCalendar(calendar);
        when(calendarDtoConverter.convert(calendar)).thenReturn(calendarDto);

        CalendarMemberDto result = calendarMemberDtoConverter.convert(calendarMember);

        assertThat(result.getCalendarMemberId()).isEqualTo(CALENDAR_MEMBER_ID);
        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getCalendarId()).isEqualTo(CALENDAR_ID);
        assertThat(result.getCalendar()).isSameAs(calendarDto);
        AccountDto accountDto = result.getAccount();
        assertThat(accountDto.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(accountDto.getEmail()).isEqualTo(EMAIL);
        assertThat(accountDto.getEmailConfirmed()).isTrue();
        assertThat(accountDto.getLocaleType()).isEqualTo(LocaleType.EN);
        assertThat(accountDto.getTimeZone()).isEqualTo(TIME_ZONE);
        assertThat(accountDto.getGhost()).isFalse();
        assertThat(accountDto.getUsername()).isEqualTo(USERNAME);
        assertThat(accountDto.getRoles()).extracting(AccountRoleDto::getRole).containsExactly(RoleType.USER);
    }

    @Test
    void should_map_member_without_account_username_when_account_has_none() {
        Account account = new Account();
        account.setAccountId(ACCOUNT_ID);
        CalendarMember calendarMember = new CalendarMember();
        calendarMember.setAccount(account);

        CalendarMemberDto result = calendarMemberDtoConverter.convert(calendarMember);

        assertThat(result.getAccount().getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getAccount().getUsername()).isNull();
        assertThat(result.getCalendar()).isNull();
    }

    @Test
    void should_map_null_member_to_null() {
        CalendarMemberDto result = calendarMemberDtoConverter.convert(null);

        assertThat(result).isNull();
    }

    private Account account() {
        Username username = new Username();
        username.setUsername(USERNAME);
        AccountRole accountRole = new AccountRole();
        accountRole.setRole(RoleType.USER);
        Account account = new Account();
        account.setAccountId(ACCOUNT_ID);
        account.setEmail(EMAIL);
        account.setEmailConfirmed(Boolean.TRUE);
        account.setLocaleType(LocaleType.EN);
        account.setTimeZone(TIME_ZONE);
        account.setGhost(Boolean.FALSE);
        account.setUsername(username);
        account.setRoles(Set.of(accountRole));
        return account;
    }
}
