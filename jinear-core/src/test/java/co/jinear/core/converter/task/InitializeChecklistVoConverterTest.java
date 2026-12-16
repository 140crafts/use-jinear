package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.task.InitializeChecklistRequest;
import co.jinear.core.model.vo.task.InitializeChecklistVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class InitializeChecklistVoConverterTest extends BaseTest {

    private InitializeChecklistVoConverter converter;

    @BeforeEach
    void setUp() {
        converter = Mappers.getMapper(InitializeChecklistVoConverter.class);
    }

    @Test
    void should_map() {
        InitializeChecklistRequest request = new InitializeChecklistRequest();
        request.setTaskId("task-1");
        request.setTitle("Release");
        request.setInitialItemLabel("First");

        InitializeChecklistVo result = converter.convert("owner-1", request);

        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getTitle()).isEqualTo("Release");
        assertThat(result.getInitialItemLabel()).isEqualTo("First");
    }
}
