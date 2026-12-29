package co.jinear.core.converter.task.quickfilter;

import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterCriteriaRequest;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterInitializeRequest;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldFilterVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCustomFieldFilterVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterInitializeVo;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

import java.util.List;
import java.util.stream.Stream;

@Mapper(componentModel = "spring")
public interface TaskQuickFilterVoConverter {

    TaskQuickFilterInitializeVo map(TaskQuickFilterInitializeRequest taskQuickFilterInitializeRequest, String workspaceId, String projectId);

    TaskQuickFilterCriteriaVo map(TaskQuickFilterCriteriaRequest taskQuickFilterCriteriaRequest);

    TaskCustomFieldFilterVo mapToFilterAsUsedByAccount(TaskQuickFilterCustomFieldFilterVo customFieldFilter, String accountId);

    @AfterMapping
    default void addAccountWhenIncluded(@MappingTarget TaskCustomFieldFilterVo filterAsUsedByAccount, TaskQuickFilterCustomFieldFilterVo customFieldFilter, String accountId) {
        if (Boolean.TRUE.equals(customFieldFilter.getAccountsIncludeCurrentAccount())) {
            Stream<String> pickedAccountIds = Stream.ofNullable(customFieldFilter.getAccountIds()).flatMap(List::stream);
            List<String> accountIds = Stream.concat(pickedAccountIds, Stream.of(accountId)).toList();
            filterAsUsedByAccount.setAccountIds(accountIds);
        }
    }
}
