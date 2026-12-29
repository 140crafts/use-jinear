package co.jinear.core.converter.task.quickfilter;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterCriteriaDto;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterCustomFieldFilterDto;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.entity.task.TaskQuickFilter;
import co.jinear.core.model.entity.task.TaskQuickFilterValue;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.task.TaskQuickFilterRelativeTimespan;
import co.jinear.core.model.enumtype.task.TaskQuickFilterType;
import co.jinear.core.model.enumtype.task.TaskQuickFilterValueType;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCustomFieldFilterVo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class TaskQuickFilterValueAndDtoConverterTest extends BaseTest {

    private static final String QUICK_FILTER_ID = "quick-filter-1";

    private final TaskQuickFilterValueConverter taskQuickFilterValueConverter = new TaskQuickFilterValueConverter();
    private final TaskQuickFilterDtoConverter taskQuickFilterDtoConverter = new TaskQuickFilterDtoConverterImpl(new TaskQuickFilterValueDtoConverterImpl());

    @Test
    void should_convert_each_distinct_value_to_one_entity() {
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        criteria.setTopicIds(List.of("topic-1", "topic-1"));
        criteria.setAssigneeIds(List.of("account-1"));
        criteria.setAssigneesIncludeCurrentAccount(true);
        criteria.setOwnersIncludeCurrentAccount(false);

        List<TaskQuickFilterValue> values = taskQuickFilterValueConverter.convertToOneEntityPerValue(QUICK_FILTER_ID, criteria);

        assertThat(values)
                .extracting(TaskQuickFilterValue::getTaskQuickFilterId, TaskQuickFilterValue::getValueType, TaskQuickFilterValue::getTopicId, TaskQuickFilterValue::getAccountId, TaskQuickFilterValue::getIsCurrentAccount)
                .containsExactly(
                        tuple(QUICK_FILTER_ID, TaskQuickFilterValueType.TOPIC, "topic-1", null, false),
                        tuple(QUICK_FILTER_ID, TaskQuickFilterValueType.ASSIGNEE, null, "account-1", false),
                        tuple(QUICK_FILTER_ID, TaskQuickFilterValueType.ASSIGNEE, null, null, true));
    }

    @Test
    void should_return_the_same_criteria_after_they_are_converted_to_entities() {
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        criteria.setTopicIds(List.of("topic-1", "topic-2"));
        criteria.setOwnerIds(List.of("owner-1"));
        criteria.setAssigneeIds(List.of("assignee-1"));
        criteria.setAssigneesIncludeCurrentAccount(true);
        criteria.setCollaboratorIds(List.of("collaborator-1"));
        criteria.setWorkflowStatusIds(List.of("status-1"));
        criteria.setWorkflowStateGroups(List.of(ProjectWorkflowStateGroup.STARTED));
        criteria.setCustomFieldFilters(allCustomFieldFilters());

        List<TaskQuickFilterValue> values = taskQuickFilterValueConverter.convertToOneEntityPerValue(QUICK_FILTER_ID, criteria);
        TaskQuickFilter taskQuickFilter = new TaskQuickFilter();
        taskQuickFilter.setActiveValues(new LinkedHashSet<>(values));
        TaskQuickFilterCriteriaDto convertedCriteria = taskQuickFilterDtoConverter.convert(taskQuickFilter).getCriteria();

        assertThat(convertedCriteria.getTopicIds()).containsExactly("topic-1", "topic-2");
        assertThat(convertedCriteria.getOwnerIds()).containsExactly("owner-1");
        assertThat(convertedCriteria.getOwnersIncludeCurrentAccount()).isFalse();
        assertThat(convertedCriteria.getAssigneeIds()).containsExactly("assignee-1");
        assertThat(convertedCriteria.getAssigneesIncludeCurrentAccount()).isTrue();
        assertThat(convertedCriteria.getCollaboratorIds()).containsExactly("collaborator-1");
        assertThat(convertedCriteria.getCollaboratorsIncludeCurrentAccount()).isFalse();
        assertThat(convertedCriteria.getWorkflowStatusIds()).containsExactly("status-1");
        assertThat(convertedCriteria.getWorkflowStateGroups()).containsExactly(ProjectWorkflowStateGroup.STARTED);
        assertThat(convertedCriteria.getCustomFieldFilters())
                .extracting(TaskQuickFilterCustomFieldFilterDto::getTaskCustomFieldId,
                        TaskQuickFilterCustomFieldFilterDto::getOptionIds,
                        TaskQuickFilterCustomFieldFilterDto::getAccountIds,
                        TaskQuickFilterCustomFieldFilterDto::getAccountsIncludeCurrentAccount,
                        TaskQuickFilterCustomFieldFilterDto::getBooleanValue,
                        TaskQuickFilterCustomFieldFilterDto::getNumberFrom,
                        TaskQuickFilterCustomFieldFilterDto::getNumberTo,
                        TaskQuickFilterCustomFieldFilterDto::getDateFrom,
                        TaskQuickFilterCustomFieldFilterDto::getDateTo)
                .containsExactly(
                        tuple("select", List.of("option-1", "option-2"), List.of(), false, null, null, null, null, null),
                        tuple("member", List.of(), List.of("account-1"), true, null, null, null, null, null),
                        tuple("checkbox", List.of(), List.of(), false, false, null, null, null, null),
                        tuple("number", List.of(), List.of(), false, null, BigDecimal.ONE, BigDecimal.TEN, null, null),
                        tuple("date", List.of(), List.of(), false, null, null, null, LocalDate.of(2026, 12, 1), null));
    }

    @Test
    void should_convert_default_quick_filter_without_a_name() {
        TaskQuickFilter taskQuickFilter = new TaskQuickFilter();
        taskQuickFilter.setTaskQuickFilterId(QUICK_FILTER_ID);
        taskQuickFilter.setQuickFilterType(TaskQuickFilterType.THIS_WEEK);
        taskQuickFilter.setOrder(3);
        List<TaskQuickFilterValue> values = taskQuickFilterValueConverter.convertToOneEntityPerValue(QUICK_FILTER_ID, TaskQuickFilterType.THIS_WEEK);
        taskQuickFilter.setActiveValues(new LinkedHashSet<>(values));

        TaskQuickFilterDto taskQuickFilterDto = taskQuickFilterDtoConverter.convert(taskQuickFilter);

        assertThat(taskQuickFilterDto.getTaskQuickFilterId()).isEqualTo(QUICK_FILTER_ID);
        assertThat(taskQuickFilterDto.getName()).isNull();
        assertThat(taskQuickFilterDto.getQuickFilterType()).isEqualTo(TaskQuickFilterType.THIS_WEEK);
        assertThat(taskQuickFilterDto.getOrder()).isEqualTo(3);
        assertThat(taskQuickFilterDto.getCriteria().getRelativeTimespan()).isEqualTo(TaskQuickFilterRelativeTimespan.THIS_WEEK);
        assertThat(taskQuickFilterDto.getCriteria().getCustomFieldFilters()).isEmpty();
    }

    @Test
    void should_read_a_type_that_this_version_does_not_know_as_null() {
        assertThat(new TaskQuickFilterTypeConverter().convertToEntityAttribute(99)).isNull();
        assertThat(new TaskQuickFilterTypeConverter().convertToEntityAttribute(0)).isEqualTo(TaskQuickFilterType.USER_DEFINED);
        assertThat(new TaskQuickFilterTypeConverter().convertToDatabaseColumn(TaskQuickFilterType.ARCHIVED)).isEqualTo(6);
        assertThat(new TaskQuickFilterRelativeTimespanConverter().convertToEntityAttribute(99)).isNull();
        assertThat(new TaskQuickFilterRelativeTimespanConverter().convertToEntityAttribute(null)).isNull();
        assertThat(new TaskQuickFilterRelativeTimespanConverter().convertToEntityAttribute(1)).isEqualTo(TaskQuickFilterRelativeTimespan.THIS_MONTH);
        assertThat(new TaskQuickFilterRelativeTimespanConverter().convertToDatabaseColumn(TaskQuickFilterRelativeTimespan.THIS_WEEK)).isZero();
        assertThat(new TaskQuickFilterRelativeTimespanConverter().convertToDatabaseColumn(null)).isNull();
        assertThat(new TaskQuickFilterValueTypeConverter().convertToEntityAttribute(99)).isNull();
        assertThat(new TaskQuickFilterValueTypeConverter().convertToEntityAttribute(0)).isEqualTo(TaskQuickFilterValueType.TOPIC);
        assertThat(new TaskQuickFilterValueTypeConverter().convertToDatabaseColumn(null)).isNull();
    }

    private List<TaskQuickFilterCustomFieldFilterVo> allCustomFieldFilters() {
        TaskQuickFilterCustomFieldFilterVo selectFilter = customFieldFilter("select");
        selectFilter.setOptionIds(List.of("option-1", "option-2"));
        TaskQuickFilterCustomFieldFilterVo memberFilter = customFieldFilter("member");
        memberFilter.setAccountIds(List.of("account-1"));
        memberFilter.setAccountsIncludeCurrentAccount(true);
        TaskQuickFilterCustomFieldFilterVo checkboxFilter = customFieldFilter("checkbox");
        checkboxFilter.setBooleanValue(false);
        TaskQuickFilterCustomFieldFilterVo numberFilter = customFieldFilter("number");
        numberFilter.setNumberFrom(BigDecimal.ONE);
        numberFilter.setNumberTo(BigDecimal.TEN);
        TaskQuickFilterCustomFieldFilterVo dateFilter = customFieldFilter("date");
        dateFilter.setDateFrom(LocalDate.of(2026, 12, 1));
        return List.of(selectFilter, memberFilter, checkboxFilter, numberFilter, dateFilter);
    }

    private TaskQuickFilterCustomFieldFilterVo customFieldFilter(String taskCustomFieldId) {
        TaskQuickFilterCustomFieldFilterVo customFieldFilter = new TaskQuickFilterCustomFieldFilterVo();
        customFieldFilter.setTaskCustomFieldId(taskCustomFieldId);
        return customFieldFilter;
    }
}
