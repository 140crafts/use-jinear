package co.jinear.core.service.management;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.management.InstanceFlag;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.repository.management.InstanceFlagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InstanceFlagServiceTest extends BaseTest {

    @Mock
    private InstanceFlagRepository instanceFlagRepository;

    private InstanceFlagService instanceFlagService;

    @BeforeEach
    void setUp() {
        instanceFlagService = new InstanceFlagService(instanceFlagRepository);
    }

    @Test
    void should_retrieve_all_flags_parsed_by_their_type() {
        InstanceFlag mcpFlag = flag(InstanceFlagType.MCP_SERVER, "true");
        InstanceFlag forgotPasswordFlag = flag(InstanceFlagType.FORGOT_PASSWORD, "false");
        when(instanceFlagRepository.findAllByPassiveIdIsNullOrderByInstanceFlagId()).thenReturn(List.of(mcpFlag, forgotPasswordFlag));

        Map<InstanceFlagType, Object> flags = instanceFlagService.retrieveAll();

        assertThat(flags).containsExactlyInAnyOrderEntriesOf(Map.of(InstanceFlagType.MCP_SERVER, Boolean.TRUE, InstanceFlagType.FORGOT_PASSWORD, Boolean.FALSE));
    }

    @Test
    void should_skip_a_stored_flag_with_an_unknown_type() {
        InstanceFlag unknownFlag = flag(null, "true");
        InstanceFlag mcpFlag = flag(InstanceFlagType.MCP_SERVER, "true");
        when(instanceFlagRepository.findAllByPassiveIdIsNullOrderByInstanceFlagId()).thenReturn(List.of(unknownFlag, mcpFlag));

        Map<InstanceFlagType, Object> flags = instanceFlagService.retrieveAll();

        assertThat(flags).containsOnlyKeys(InstanceFlagType.MCP_SERVER);
    }

    @Test
    void should_retrieve_no_flags_when_none_is_stored() {
        when(instanceFlagRepository.findAllByPassiveIdIsNullOrderByInstanceFlagId()).thenReturn(List.of());

        Map<InstanceFlagType, Object> flags = instanceFlagService.retrieveAll();

        assertThat(flags).isEmpty();
    }

    @Test
    void should_store_the_formatted_value_when_setting_a_flag() {
        InstanceFlag mcpFlag = flag(InstanceFlagType.MCP_SERVER, "false");
        when(instanceFlagRepository.findFirstByFlagType(InstanceFlagType.MCP_SERVER)).thenReturn(Optional.of(mcpFlag));

        instanceFlagService.set(InstanceFlagType.MCP_SERVER, Boolean.TRUE);

        ArgumentCaptor<InstanceFlag> captor = ArgumentCaptor.forClass(InstanceFlag.class);
        verify(instanceFlagRepository).save(captor.capture());
        assertThat(captor.getValue()).isSameAs(mcpFlag);
        assertThat(captor.getValue().getFlagValue()).isEqualTo("true");
    }

    @Test
    void should_not_store_a_value_of_the_wrong_type() {
        InstanceFlag mcpFlag = flag(InstanceFlagType.MCP_SERVER, "false");
        when(instanceFlagRepository.findFirstByFlagType(InstanceFlagType.MCP_SERVER)).thenReturn(Optional.of(mcpFlag));

        assertThatThrownBy(() -> instanceFlagService.set(InstanceFlagType.MCP_SERVER, "yes"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("common.error.system.validation-fail");

        verify(instanceFlagRepository, never()).save(any(InstanceFlag.class));
        assertThat(mcpFlag.getFlagValue()).isEqualTo("false");
    }

    @Test
    void should_not_set_a_flag_that_is_not_stored() {
        when(instanceFlagRepository.findFirstByFlagType(InstanceFlagType.MCP_SERVER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> instanceFlagService.set(InstanceFlagType.MCP_SERVER, Boolean.TRUE))
                .isInstanceOf(NotFoundException.class);

        verify(instanceFlagRepository, never()).save(any(InstanceFlag.class));
    }

    @Test
    void should_report_a_flag_as_enabled_when_its_value_is_true() {
        InstanceFlag mcpFlag = flag(InstanceFlagType.MCP_SERVER, "true");
        when(instanceFlagRepository.findFirstByFlagType(InstanceFlagType.MCP_SERVER)).thenReturn(Optional.of(mcpFlag));

        boolean enabled = instanceFlagService.isEnabled(InstanceFlagType.MCP_SERVER);

        assertThat(enabled).isTrue();
    }

    @Test
    void should_report_a_flag_as_disabled_when_its_value_is_false() {
        InstanceFlag mcpFlag = flag(InstanceFlagType.MCP_SERVER, "false");
        when(instanceFlagRepository.findFirstByFlagType(InstanceFlagType.MCP_SERVER)).thenReturn(Optional.of(mcpFlag));

        boolean enabled = instanceFlagService.isEnabled(InstanceFlagType.MCP_SERVER);

        assertThat(enabled).isFalse();
    }

    @Test
    void should_report_a_flag_as_disabled_when_it_is_not_stored() {
        when(instanceFlagRepository.findFirstByFlagType(InstanceFlagType.MCP_SERVER)).thenReturn(Optional.empty());

        boolean enabled = instanceFlagService.isEnabled(InstanceFlagType.MCP_SERVER);

        assertThat(enabled).isFalse();
    }

    @Test
    void should_accept_a_value_that_matches_the_stored_value() {
        InstanceFlag mcpFlag = flag(InstanceFlagType.MCP_SERVER, "TRUE");
        when(instanceFlagRepository.findFirstByFlagType(InstanceFlagType.MCP_SERVER)).thenReturn(Optional.of(mcpFlag));

        instanceFlagService.validateFlagValueMatches(InstanceFlagType.MCP_SERVER, Boolean.TRUE);
    }

    @Test
    void should_refuse_a_value_that_differs_from_the_stored_value() {
        InstanceFlag mcpFlag = flag(InstanceFlagType.MCP_SERVER, "false");
        when(instanceFlagRepository.findFirstByFlagType(InstanceFlagType.MCP_SERVER)).thenReturn(Optional.of(mcpFlag));

        assertThatThrownBy(() -> instanceFlagService.validateFlagValueMatches(InstanceFlagType.MCP_SERVER, Boolean.TRUE))
                .isInstanceOf(BusinessException.class)
                .hasMessage("common.error.system.validation-fail");
    }

    @Test
    void should_refuse_to_validate_a_value_of_the_wrong_type() {
        InstanceFlag mcpFlag = flag(InstanceFlagType.MCP_SERVER, "false");
        when(instanceFlagRepository.findFirstByFlagType(InstanceFlagType.MCP_SERVER)).thenReturn(Optional.of(mcpFlag));

        assertThatThrownBy(() -> instanceFlagService.validateFlagValueMatches(InstanceFlagType.MCP_SERVER, "false"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_not_validate_a_flag_that_is_not_stored() {
        when(instanceFlagRepository.findFirstByFlagType(InstanceFlagType.MCP_SERVER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> instanceFlagService.validateFlagValueMatches(InstanceFlagType.MCP_SERVER, Boolean.TRUE))
                .isInstanceOf(NotFoundException.class);
    }

    private InstanceFlag flag(InstanceFlagType instanceFlagType, String flagValue) {
        InstanceFlag instanceFlag = new InstanceFlag();
        instanceFlag.setFlagType(instanceFlagType);
        instanceFlag.setFlagValue(flagValue);
        return instanceFlag;
    }
}
