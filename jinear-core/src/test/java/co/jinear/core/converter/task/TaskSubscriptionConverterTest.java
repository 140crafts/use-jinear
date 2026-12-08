package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.DetailedTaskSubscriptionDto;
import co.jinear.core.model.dto.task.TaskSubscriptionDto;
import co.jinear.core.model.entity.task.TaskSubscription;
import co.jinear.core.model.response.task.TaskSubscriptionResponse;
import co.jinear.core.model.vo.task.TaskSubscriptionInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class TaskSubscriptionConverterTest extends BaseTest {

    private static final String SUBSCRIPTION_ID = "subscription-1";
    private static final String TASK_ID = "task-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final Date CREATED_DATE = new Date(1_765_000_000_000L);
    private static final Date LAST_UPDATED_DATE = new Date(1_765_100_000_000L);

    private TaskSubscriptionConverter taskSubscriptionConverter;

    @BeforeEach
    void setUp() {
        taskSubscriptionConverter = Mappers.getMapper(TaskSubscriptionConverter.class);
    }

    @Test
    void should_map_initialize_vo_to_entity() {
        TaskSubscriptionInitializeVo taskSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        taskSubscriptionInitializeVo.setAccountId(ACCOUNT_ID);
        taskSubscriptionInitializeVo.setTaskId(TASK_ID);

        TaskSubscription taskSubscription = taskSubscriptionConverter.map(taskSubscriptionInitializeVo);

        assertThat(taskSubscription.getTaskSubscriptionId()).isNull();
        assertThat(taskSubscription.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(taskSubscription.getTaskId()).isEqualTo(TASK_ID);
    }

    @Test
    void should_map_entity_to_dto() {
        TaskSubscription taskSubscription = buildSubscription();

        TaskSubscriptionDto taskSubscriptionDto = taskSubscriptionConverter.map(taskSubscription);

        assertThat(taskSubscriptionDto.getTaskSubscriptionId()).isEqualTo(SUBSCRIPTION_ID);
        assertThat(taskSubscriptionDto.getTaskId()).isEqualTo(TASK_ID);
        assertThat(taskSubscriptionDto.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(taskSubscriptionDto.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(taskSubscriptionDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(taskSubscriptionDto.getLastUpdatedDate()).isEqualTo(LAST_UPDATED_DATE);
        assertThat(taskSubscriptionDto.getPlainAccountProfileDto()).isNull();
    }

    @Test
    void should_map_entity_to_detailed_dto() {
        TaskSubscription taskSubscription = buildSubscription();

        DetailedTaskSubscriptionDto detailedTaskSubscriptionDto = taskSubscriptionConverter.mapDetailed(taskSubscription);

        assertThat(detailedTaskSubscriptionDto.getTaskSubscriptionId()).isEqualTo(SUBSCRIPTION_ID);
        assertThat(detailedTaskSubscriptionDto.getTaskId()).isEqualTo(TASK_ID);
        assertThat(detailedTaskSubscriptionDto.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(detailedTaskSubscriptionDto.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(detailedTaskSubscriptionDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(detailedTaskSubscriptionDto.getLastUpdatedDate()).isEqualTo(LAST_UPDATED_DATE);
        assertThat(detailedTaskSubscriptionDto.getAccountDto()).isNull();
    }

    @Test
    void should_map_account_and_task_ids_to_initialize_vo() {
        TaskSubscriptionInitializeVo taskSubscriptionInitializeVo = taskSubscriptionConverter.map(ACCOUNT_ID, TASK_ID);

        assertThat(taskSubscriptionInitializeVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(taskSubscriptionInitializeVo.getTaskId()).isEqualTo(TASK_ID);
    }

    @Test
    void should_map_dto_to_response() {
        TaskSubscriptionDto taskSubscriptionDto = new TaskSubscriptionDto();

        TaskSubscriptionResponse taskSubscriptionResponse = taskSubscriptionConverter.map(taskSubscriptionDto);

        assertThat(taskSubscriptionResponse.getTaskSubscriptionDto()).isSameAs(taskSubscriptionDto);
    }

    private TaskSubscription buildSubscription() {
        TaskSubscription taskSubscription = new TaskSubscription();
        taskSubscription.setTaskSubscriptionId(SUBSCRIPTION_ID);
        taskSubscription.setTaskId(TASK_ID);
        taskSubscription.setAccountId(ACCOUNT_ID);
        taskSubscription.setPassiveId(PASSIVE_ID);
        taskSubscription.setCreatedDate(CREATED_DATE);
        taskSubscription.setLastUpdatedDate(LAST_UPDATED_DATE);
        return taskSubscription;
    }
}
