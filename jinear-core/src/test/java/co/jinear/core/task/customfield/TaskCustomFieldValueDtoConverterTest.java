package co.jinear.core.task.customfield;

import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldDtoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldValueDtoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldValueDtoConverterImpl;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.task.TaskCustomField;
import co.jinear.core.model.entity.task.TaskCustomFieldValue;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mockito;

import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TaskCustomFieldValueDtoConverterTest {

    private static final Date SAME_MILLISECOND = new Date();

    private final TaskCustomFieldValueDtoConverter converter = new TaskCustomFieldValueDtoConverterImpl(
            Mappers.getMapper(TaskCustomFieldDtoConverter.class),
            Mockito.mock(PlainAccountProfileDtoConverter.class));

    private final TaskCustomField reviewers = memberField();

    private TaskCustomField memberField() {
        TaskCustomField taskCustomField = new TaskCustomField();
        taskCustomField.setTaskCustomFieldId("reviewers");
        taskCustomField.setFieldType(TaskCustomFieldType.MEMBER);
        taskCustomField.setOrder(0);
        return taskCustomField;
    }

    private TaskCustomFieldValue memberValue(String accountId, String username) {
        Username usernameOfAccount = new Username();
        usernameOfAccount.setUsername(username);
        Account account = new Account();
        account.setUsername(usernameOfAccount);
        TaskCustomFieldValue taskCustomFieldValue = new TaskCustomFieldValue();
        taskCustomFieldValue.setTaskCustomFieldId(reviewers.getTaskCustomFieldId());
        taskCustomFieldValue.setTaskCustomField(reviewers);
        taskCustomFieldValue.setAccountId(accountId);
        taskCustomFieldValue.setAccount(account);
        taskCustomFieldValue.setCreatedDate(SAME_MILLISECOND);
        return taskCustomFieldValue;
    }

    private List<String> accountIdsInDisplayOrder(TaskCustomFieldValue... valuesInCreationOrder) {
        List<TaskCustomFieldWithValuesDto> fieldsWithValues = converter.groupActiveValuesByFieldInDisplayOrder(new LinkedHashSet<>(List.of(valuesInCreationOrder)));
        return fieldsWithValues.getFirst().getValues().stream()
                .map(TaskCustomFieldValueDto::getAccountId)
                .toList();
    }

    @Test
    void membersSavedInTheSameMillisecondAreInUsernameOrderWhateverTheCreationOrder() {
        TaskCustomFieldValue bob = memberValue("account-1", "bob");
        TaskCustomFieldValue alice = memberValue("account-2", "alice");

        assertThat(accountIdsInDisplayOrder(bob, alice)).containsExactly("account-2", "account-1");
        assertThat(accountIdsInDisplayOrder(alice, bob)).containsExactly("account-2", "account-1");
    }

    @Test
    void aMemberWithoutAnAccountRowComesLastInAccountIdOrder() {
        TaskCustomFieldValue alice = memberValue("account-3", "alice");
        TaskCustomFieldValue removedB = memberValue("account-2", null);
        TaskCustomFieldValue removedA = memberValue("account-1", null);
        removedA.setAccount(null);

        assertThat(accountIdsInDisplayOrder(removedB, alice, removedA)).containsExactly("account-3", "account-1", "account-2");
    }
}
