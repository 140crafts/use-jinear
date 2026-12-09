package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TaskBoardStateTypeConverterTest extends BaseTest {

    private final TaskBoardStateTypeConverter converter = new TaskBoardStateTypeConverter();

    @Test
    void should_convert_open_to_zero() {
        Integer openDatabaseValue = converter.convertToDatabaseColumn(TaskBoardStateType.OPEN);

        assertThat(openDatabaseValue).isEqualTo(0);
    }

    @Test
    void should_convert_closed_to_one() {
        Integer closedDatabaseValue = converter.convertToDatabaseColumn(TaskBoardStateType.CLOSED);

        assertThat(closedDatabaseValue).isEqualTo(1);
    }

    @Test
    void should_convert_null_to_null_column() {
        Integer databaseValueOfNullState = converter.convertToDatabaseColumn(null);

        assertThat(databaseValueOfNullState).isNull();
    }

    @Test
    void should_convert_zero_to_open() {
        TaskBoardStateType openState = converter.convertToEntityAttribute(0);

        assertThat(openState).isEqualTo(TaskBoardStateType.OPEN);
    }

    @Test
    void should_convert_one_to_closed() {
        TaskBoardStateType closedState = converter.convertToEntityAttribute(1);

        assertThat(closedState).isEqualTo(TaskBoardStateType.CLOSED);
    }

    @Test
    void should_convert_unknown_value_to_null() {
        TaskBoardStateType stateOfUnknownValue = converter.convertToEntityAttribute(99);

        assertThat(stateOfUnknownValue).isNull();
    }
}
