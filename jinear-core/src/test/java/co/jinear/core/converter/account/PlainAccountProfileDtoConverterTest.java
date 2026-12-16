package co.jinear.core.converter.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.media.MediaDtoConverter;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.account.AccountProfileMedia;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

class PlainAccountProfileDtoConverterTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String EMAIL = "user@jinear.test";
    private static final String USERNAME = "user";
    private static final String TIME_ZONE = "Europe/Istanbul";
    private static final String MEDIA_ID = "media-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final Date CREATED_DATE = new Date(1_767_261_600_000L);
    private static final Date LAST_UPDATED_DATE = new Date(1_767_265_200_000L);

    @Mock
    private MediaDtoConverter mediaDtoConverter;

    private PlainAccountProfileDtoConverter plainAccountProfileDtoConverter;

    @BeforeEach
    void setUp() {
        plainAccountProfileDtoConverter = Mappers.getMapper(PlainAccountProfileDtoConverter.class);
        ReflectionTestUtils.setField(plainAccountProfileDtoConverter, "mediaDtoConverter", mediaDtoConverter);
    }

    @Test
    void should_map_account_entity() {
        Media media = new Media();
        media.setMediaId(MEDIA_ID);
        AccountProfileMedia accountProfileMedia = new AccountProfileMedia();
        accountProfileMedia.setMedia(media);
        Username username = new Username();
        username.setUsername(USERNAME);
        Account account = new Account();
        account.setAccountId(ACCOUNT_ID);
        account.setEmail(EMAIL);
        account.setLocaleType(LocaleType.TR);
        account.setTimeZone(TIME_ZONE);
        account.setUsername(username);
        account.setAccountProfileMedia(accountProfileMedia);
        account.setCreatedDate(CREATED_DATE);
        account.setLastUpdatedDate(LAST_UPDATED_DATE);
        account.setPassiveId(PASSIVE_ID);

        PlainAccountProfileDto plainAccountProfileDto = plainAccountProfileDtoConverter.map(account);

        assertThat(plainAccountProfileDto.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(plainAccountProfileDto.getEmail()).isEqualTo(EMAIL);
        assertThat(plainAccountProfileDto.getUsername()).isEqualTo(USERNAME);
        assertThat(plainAccountProfileDto.getLocaleType()).isEqualTo(LocaleType.TR);
        assertThat(plainAccountProfileDto.getTimeZone()).isEqualTo(TIME_ZONE);
        assertThat(plainAccountProfileDto.getProfilePicture().getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(plainAccountProfileDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(plainAccountProfileDto.getLastUpdatedDate()).isEqualTo(LAST_UPDATED_DATE);
        assertThat(plainAccountProfileDto.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(mediaDtoConverter).afterMap(any(AccessibleMediaDto.class), any(Media.class));
    }

    @Test
    void should_map_account_dto() {
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        accountDto.setEmail(EMAIL);
        accountDto.setUsername(USERNAME);
        accountDto.setLocaleType(LocaleType.TR);
        accountDto.setTimeZone(TIME_ZONE);
        accountDto.setProfilePicture(profilePicture);
        accountDto.setCreatedDate(CREATED_DATE);
        accountDto.setLastUpdatedDate(LAST_UPDATED_DATE);
        accountDto.setPassiveId(PASSIVE_ID);

        PlainAccountProfileDto plainAccountProfileDto = plainAccountProfileDtoConverter.map(accountDto);

        assertThat(plainAccountProfileDto.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(plainAccountProfileDto.getEmail()).isEqualTo(EMAIL);
        assertThat(plainAccountProfileDto.getUsername()).isEqualTo(USERNAME);
        assertThat(plainAccountProfileDto.getLocaleType()).isEqualTo(LocaleType.TR);
        assertThat(plainAccountProfileDto.getTimeZone()).isEqualTo(TIME_ZONE);
        assertThat(plainAccountProfileDto.getProfilePicture()).isSameAs(profilePicture);
        assertThat(plainAccountProfileDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(plainAccountProfileDto.getLastUpdatedDate()).isEqualTo(LAST_UPDATED_DATE);
        assertThat(plainAccountProfileDto.getPassiveId()).isEqualTo(PASSIVE_ID);
    }
}
