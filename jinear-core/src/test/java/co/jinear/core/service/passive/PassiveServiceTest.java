package co.jinear.core.service.passive;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.passive.Passive;
import co.jinear.core.model.enumtype.passive.PassiveReason;
import co.jinear.core.model.vo.passive.CreatePassiveVo;
import co.jinear.core.repository.PassiveRepository;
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

class PassiveServiceTest extends BaseTest {

    private static final String PASSIVE_ID = "passive-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String RELATED_OBJECT_ID = "object-1";

    @Mock
    private PassiveRepository passiveRepository;

    private PassiveService passiveService;

    @BeforeEach
    void setUp() {
        passiveService = new PassiveService(passiveRepository);
    }

    @Test
    void should_create_passive_with_all_given_fields() {
        givenSaveAssignsId();
        CreatePassiveVo createPassiveVo = CreatePassiveVo.builder()
                .responsibleAccountId(ACCOUNT_ID)
                .relatedObjectId(RELATED_OBJECT_ID)
                .reason("reason")
                .reasonType(PassiveReason.USER_ACTION)
                .reasonSubtype(PassiveReason.SYSTEM)
                .build();

        String passiveId = passiveService.createPassive(createPassiveVo);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        Passive saved = captureSavedPassive();
        assertThat(saved.getResponsibleAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(saved.getRelatedObjectId()).isEqualTo(RELATED_OBJECT_ID);
        assertThat(saved.getReason()).isEqualTo("reason");
        assertThat(saved.getReasonType()).isEqualTo(PassiveReason.USER_ACTION);
        assertThat(saved.getReasonSubtype()).isEqualTo(PassiveReason.SYSTEM);
    }

    @Test
    void should_create_user_action_passive_of_account() {
        givenSaveAssignsId();

        String passiveId = passiveService.createUserActionPassive(ACCOUNT_ID);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertPassive(captureSavedPassive(), ACCOUNT_ID, PassiveReason.USER_ACTION);
    }

    @Test
    void should_create_user_action_passive_without_account() {
        givenSaveAssignsId();

        passiveService.createUserActionPassive();

        assertPassive(captureSavedPassive(), null, PassiveReason.USER_ACTION);
    }

    @Test
    void should_create_system_action_passive_of_account() {
        givenSaveAssignsId();

        passiveService.createSystemActionPassive(ACCOUNT_ID);

        assertPassive(captureSavedPassive(), ACCOUNT_ID, PassiveReason.SYSTEM);
    }

    @Test
    void should_create_system_action_passive_without_account() {
        givenSaveAssignsId();

        passiveService.createSystemActionPassive();

        assertPassive(captureSavedPassive(), null, PassiveReason.SYSTEM);
    }

    @Test
    void should_assign_ownership_of_existing_passive() {
        Passive passive = new Passive();
        passive.setPassiveId(PASSIVE_ID);
        when(passiveRepository.findByPassiveId(PASSIVE_ID)).thenReturn(Optional.of(passive));

        passiveService.assignOwnership(PASSIVE_ID, ACCOUNT_ID);

        assertThat(passive.getResponsibleAccountId()).isEqualTo(ACCOUNT_ID);
        verify(passiveRepository).save(passive);
    }

    @Test
    void should_throw_not_found_when_passive_to_own_does_not_exist() {
        when(passiveRepository.findByPassiveId(PASSIVE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> passiveService.assignOwnership(PASSIVE_ID, ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        verify(passiveRepository, never()).save(any(Passive.class));
    }

    private void givenSaveAssignsId() {
        when(passiveRepository.save(any(Passive.class))).thenAnswer(invocation -> {
            Passive passive = invocation.getArgument(0);
            passive.setPassiveId(PASSIVE_ID);
            return passive;
        });
    }

    private Passive captureSavedPassive() {
        ArgumentCaptor<Passive> passiveCaptor = ArgumentCaptor.forClass(Passive.class);
        verify(passiveRepository).save(passiveCaptor.capture());
        return passiveCaptor.getValue();
    }

    private void assertPassive(Passive passive, String responsibleAccountId, PassiveReason passiveReason) {
        assertThat(passive.getResponsibleAccountId()).isEqualTo(responsibleAccountId);
        assertThat(passive.getReason()).isEqualTo(passiveReason.name());
        assertThat(passive.getReasonType()).isEqualTo(passiveReason);
        assertThat(passive.getReasonSubtype()).isNull();
    }
}
