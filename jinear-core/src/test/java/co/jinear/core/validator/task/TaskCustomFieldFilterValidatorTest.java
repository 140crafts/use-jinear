package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldFilterVo;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class TaskCustomFieldFilterValidatorTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;

    private TaskCustomFieldFilterValidator taskCustomFieldFilterValidator;

    @BeforeEach
    void setUp() {
        taskCustomFieldFilterValidator = new TaskCustomFieldFilterValidator(taskCustomFieldRetrieveService);
        List<TaskCustomFieldDto> fields = List.of(
                field(TaskCustomFieldType.TEXT),
                field(TaskCustomFieldType.NUMBER),
                field(TaskCustomFieldType.SELECT),
                field(TaskCustomFieldType.MEMBER),
                field(TaskCustomFieldType.DATE),
                field(TaskCustomFieldType.CHECKBOX));
        lenient().when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID)).thenReturn(fields);
    }

    @Test
    void should_not_read_fields_when_there_is_no_custom_field_filter() {
        assertThatCode(() -> validate(null)).doesNotThrowAnyException();
        assertThatCode(() -> validate(List.of())).doesNotThrowAnyException();

        verifyNoInteractions(taskCustomFieldRetrieveService);
    }

    @Test
    void should_accept_one_filter_of_each_supported_type() {
        TaskCustomFieldFilterVo checkboxFilter = filter(TaskCustomFieldType.CHECKBOX);
        checkboxFilter.setBooleanValue(false);
        TaskCustomFieldFilterVo numberFilter = filter(TaskCustomFieldType.NUMBER);
        numberFilter.setNumberFrom(BigDecimal.ONE);
        numberFilter.setNumberTo(BigDecimal.ONE);
        TaskCustomFieldFilterVo dateFilter = filter(TaskCustomFieldType.DATE);
        dateFilter.setDateTo(LocalDate.of(2026, 12, 31));
        List<TaskCustomFieldFilterVo> filters = List.of(selectFilter(), memberFilter(), checkboxFilter, numberFilter, dateFilter);

        assertThatCode(() -> validate(filters)).doesNotThrowAnyException();
    }

    @Test
    void should_look_only_at_workspace_fields_when_no_single_project_is_given() {
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceFieldsOnly(WORKSPACE_ID)).thenReturn(List.of());
        List<TaskCustomFieldFilterVo> filters = List.of(selectFilter());

        assertThatThrownBy(() -> taskCustomFieldFilterValidator.validateFieldsAreAvailableAndFiltersMatchFieldTypes(filters, WORKSPACE_ID, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.filter.field-not-available");

        verify(taskCustomFieldRetrieveService).retrieveCustomFieldsWorkspaceFieldsOnly(WORKSPACE_ID);
        verifyNoMoreInteractions(taskCustomFieldRetrieveService);
    }

    @Test
    void should_refuse_unknown_field() {
        TaskCustomFieldFilterVo filter = selectFilter();
        filter.setTaskCustomFieldId("deleted-field");

        assertRefusedWith(List.of(filter), "task.custom-field.filter.field-not-available");
    }

    @Test
    void should_refuse_same_field_twice() {
        assertRefusedWith(List.of(selectFilter(), selectFilter()), "task.custom-field.value.duplicate-field");
    }

    @Test
    void should_refuse_text_field() {
        assertRefusedWith(List.of(filter(TaskCustomFieldType.TEXT)), "task.custom-field.filter.type-not-supported");
    }

    @ParameterizedTest
    @EnumSource(value = TaskCustomFieldType.class, names = "TEXT", mode = EnumSource.Mode.EXCLUDE)
    void should_refuse_filter_without_a_value(TaskCustomFieldType fieldType) {
        TaskCustomFieldFilterVo filter = filter(fieldType);
        filter.setOptionIds(List.of());
        filter.setAccountIds(List.of());

        assertRefusedWith(List.of(filter), "task.custom-field.filter.missing");
    }

    @Test
    void should_refuse_filter_of_another_type() {
        TaskCustomFieldFilterVo filter = filter(TaskCustomFieldType.SELECT);
        filter.setBooleanValue(true);

        assertRefusedWith(List.of(filter), "task.custom-field.filter.not-for-type");
    }

    @Test
    void should_refuse_filter_that_also_has_a_value_of_another_type() {
        TaskCustomFieldFilterVo filter = selectFilter();
        filter.setNumberFrom(BigDecimal.TEN);

        assertRefusedWith(List.of(filter), "task.custom-field.filter.not-for-type");
    }

    @Test
    void should_refuse_reversed_ranges() {
        TaskCustomFieldFilterVo numberFilter = filter(TaskCustomFieldType.NUMBER);
        numberFilter.setNumberFrom(BigDecimal.TEN);
        numberFilter.setNumberTo(BigDecimal.ONE);
        TaskCustomFieldFilterVo dateFilter = filter(TaskCustomFieldType.DATE);
        dateFilter.setDateFrom(LocalDate.of(2026, 12, 31));
        dateFilter.setDateTo(LocalDate.of(2026, 12, 30));

        assertRefusedWith(List.of(numberFilter), "task.custom-field.filter.from-after-to");
        assertRefusedWith(List.of(dateFilter), "task.custom-field.filter.from-after-to");
    }

    private void validate(List<TaskCustomFieldFilterVo> filters) {
        taskCustomFieldFilterValidator.validateFieldsAreAvailableAndFiltersMatchFieldTypes(filters, WORKSPACE_ID, PROJECT_ID);
    }

    private void assertRefusedWith(List<TaskCustomFieldFilterVo> filters, String messageKey) {
        assertThatThrownBy(() -> validate(filters))
                .isInstanceOf(BusinessException.class)
                .hasMessage(messageKey);
    }

    private TaskCustomFieldFilterVo selectFilter() {
        TaskCustomFieldFilterVo filter = filter(TaskCustomFieldType.SELECT);
        filter.setOptionIds(List.of("option-1", "option-2"));
        return filter;
    }

    private TaskCustomFieldFilterVo memberFilter() {
        TaskCustomFieldFilterVo filter = filter(TaskCustomFieldType.MEMBER);
        filter.setAccountIds(List.of("account-1"));
        return filter;
    }

    private TaskCustomFieldFilterVo filter(TaskCustomFieldType fieldType) {
        TaskCustomFieldFilterVo filter = new TaskCustomFieldFilterVo();
        filter.setTaskCustomFieldId(fieldType.name());
        return filter;
    }

    private TaskCustomFieldDto field(TaskCustomFieldType fieldType) {
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId(fieldType.name());
        field.setName(fieldType.name());
        field.setFieldType(fieldType);
        return field;
    }
}
