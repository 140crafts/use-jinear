package co.jinear.core.system.util.payment;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.service.client.paymentprocessor.model.dto.PassthroughDetailDto;
import co.jinear.core.service.client.paymentprocessor.model.enumtype.PassthroughType;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PassthroughHelperTest extends BaseTest {

    @Test
    void should_retrieve_the_value_of_the_requested_type() {
        Set<PassthroughDetailDto> details = Set.of(
                detail(PassthroughType.ACCOUNT_ID, "account-1"),
                detail(PassthroughType.WORKSPACE_ID, "workspace-1")
        );

        assertThat(PassthroughHelper.retrievePassthroughValue(details, PassthroughType.ACCOUNT_ID)).isEqualTo("account-1");
        assertThat(PassthroughHelper.retrievePassthroughValue(details, PassthroughType.WORKSPACE_ID)).isEqualTo("workspace-1");
    }

    @Test
    void should_throw_business_exception_when_the_type_is_missing() {
        Set<PassthroughDetailDto> details = Set.of(detail(PassthroughType.ACCOUNT_ID, "account-1"));

        assertThatThrownBy(() -> PassthroughHelper.retrievePassthroughValue(details, PassthroughType.WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_throw_business_exception_when_there_are_no_details() {
        assertThatThrownBy(() -> PassthroughHelper.retrievePassthroughValue(Set.of(), PassthroughType.ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);
    }

    private PassthroughDetailDto detail(PassthroughType passthroughType, String detailValue) {
        PassthroughDetailDto passthroughDetailDto = new PassthroughDetailDto();
        passthroughDetailDto.setPassthroughType(passthroughType);
        passthroughDetailDto.setDetailValue(detailValue);
        return passthroughDetailDto;
    }
}
