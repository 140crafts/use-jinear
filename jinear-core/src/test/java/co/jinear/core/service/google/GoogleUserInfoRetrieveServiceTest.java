package co.jinear.core.service.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.google.GoogleUserInfo;
import co.jinear.core.repository.GoogleUserInfoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class GoogleUserInfoRetrieveServiceTest extends BaseTest {

    private static final String SUB = "google-sub";
    private static final String EMAIL = "user@jinear.test";

    @Mock
    private GoogleUserInfoRepository googleUserInfoRepository;

    private GoogleUserInfoRetrieveService googleUserInfoRetrieveService;

    @BeforeEach
    void setUp() {
        googleUserInfoRetrieveService = new GoogleUserInfoRetrieveService(googleUserInfoRepository);
    }

    @Test
    void should_return_the_active_user_info_for_sub_and_email() {
        GoogleUserInfo googleUserInfo = new GoogleUserInfo();
        when(googleUserInfoRepository.findBySubAndEmailAndPassiveIdIsNull(SUB, EMAIL)).thenReturn(Optional.of(googleUserInfo));

        Optional<GoogleUserInfo> result = googleUserInfoRetrieveService.retrieveEntity(SUB, EMAIL);

        assertThat(result).containsSame(googleUserInfo);
    }

    @Test
    void should_return_empty_when_no_active_user_info_exists() {
        when(googleUserInfoRepository.findBySubAndEmailAndPassiveIdIsNull(SUB, EMAIL)).thenReturn(Optional.empty());

        Optional<GoogleUserInfo> result = googleUserInfoRetrieveService.retrieveEntity(SUB, EMAIL);

        assertThat(result).isEmpty();
    }
}
