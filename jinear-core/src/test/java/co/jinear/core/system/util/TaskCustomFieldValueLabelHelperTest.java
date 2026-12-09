package co.jinear.core.system.util;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class TaskCustomFieldValueLabelHelperTest extends BaseTest {

    @Test
    void should_prefer_the_option_id_over_the_account_id() {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setOptionId("option-1");
        value.setAccountId("account-1");

        assertThat(TaskCustomFieldValueLabelHelper.optionIdOrAccountIdOf(value)).isEqualTo("option-1");
    }

    @Test
    void should_fall_back_to_the_account_id() {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setAccountId("account-1");

        assertThat(TaskCustomFieldValueLabelHelper.optionIdOrAccountIdOf(value)).isEqualTo("account-1");
    }

    @Test
    void should_answer_null_when_no_option_and_no_account_is_set() {
        assertThat(TaskCustomFieldValueLabelHelper.optionIdOrAccountIdOf(new TaskCustomFieldValueDto())).isNull();
    }

    @Test
    void should_label_an_option_value_with_the_option_label() {
        TaskCustomFieldOptionDto option = new TaskCustomFieldOptionDto();
        option.setLabel("High");
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setOptionId("option-1");
        value.setOption(option);
        value.setTextValue("ignored");

        assertThat(TaskCustomFieldValueLabelHelper.labelOf(value)).isEqualTo("High");
    }

    @Test
    void should_label_an_option_value_without_a_loaded_option_with_null() {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setOptionId("option-1");
        value.setTextValue("ignored");

        assertThat(TaskCustomFieldValueLabelHelper.labelOf(value)).isNull();
    }

    @Test
    void should_label_an_account_value_with_the_username() {
        PlainAccountProfileDto account = new PlainAccountProfileDto();
        account.setUsername("jane");
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setAccountId("account-1");
        value.setAccount(account);

        assertThat(TaskCustomFieldValueLabelHelper.labelOf(value)).isEqualTo("jane");
    }

    @Test
    void should_label_an_account_value_without_a_loaded_account_with_null() {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setAccountId("account-1");

        assertThat(TaskCustomFieldValueLabelHelper.labelOf(value)).isNull();
    }

    @Test
    void should_label_a_number_without_trailing_zeros_or_exponent() {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setNumberValue(new BigDecimal("12.500"));

        assertThat(TaskCustomFieldValueLabelHelper.labelOf(value)).isEqualTo("12.5");
    }

    @Test
    void should_label_a_whole_number_in_plain_notation() {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setNumberValue(new BigDecimal("1000"));

        assertThat(TaskCustomFieldValueLabelHelper.labelOf(value)).isEqualTo("1000");
    }

    @Test
    void should_label_a_date_in_iso_format() {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setDateValue(LocalDate.of(2026, 3, 9));

        assertThat(TaskCustomFieldValueLabelHelper.labelOf(value)).isEqualTo("2026-03-09");
    }

    @Test
    void should_label_a_boolean_as_text() {
        TaskCustomFieldValueDto trueValue = new TaskCustomFieldValueDto();
        trueValue.setBooleanValue(Boolean.TRUE);
        TaskCustomFieldValueDto falseValue = new TaskCustomFieldValueDto();
        falseValue.setBooleanValue(Boolean.FALSE);

        assertThat(TaskCustomFieldValueLabelHelper.labelOf(trueValue)).isEqualTo("true");
        assertThat(TaskCustomFieldValueLabelHelper.labelOf(falseValue)).isEqualTo("false");
    }

    @Test
    void should_label_a_text_value_with_the_text() {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setTextValue("free text");

        assertThat(TaskCustomFieldValueLabelHelper.labelOf(value)).isEqualTo("free text");
    }

    @Test
    void should_label_an_empty_value_with_null() {
        assertThat(TaskCustomFieldValueLabelHelper.labelOf(new TaskCustomFieldValueDto())).isNull();
    }

    @Test
    void should_tell_that_an_option_is_deleted_when_it_has_a_passive_id() {
        TaskCustomFieldOptionDto option = new TaskCustomFieldOptionDto();
        option.setPassiveId("passive-1");
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setOption(option);

        assertThat(TaskCustomFieldValueLabelHelper.isOptionDeleted(value)).isTrue();
    }

    @Test
    void should_tell_that_an_option_is_not_deleted_without_a_passive_id() {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setOption(new TaskCustomFieldOptionDto());

        assertThat(TaskCustomFieldValueLabelHelper.isOptionDeleted(value)).isFalse();
    }

    @Test
    void should_tell_that_a_value_without_an_option_has_no_deleted_option() {
        assertThat(TaskCustomFieldValueLabelHelper.isOptionDeleted(new TaskCustomFieldValueDto())).isFalse();
    }
}
