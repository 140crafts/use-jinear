package co.jinear.core.converter.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NotebookVisibilityTypeConverterTest extends BaseTest {

    private NotebookVisibilityTypeConverter notebookVisibilityTypeConverter;

    @BeforeEach
    void setUp() {
        notebookVisibilityTypeConverter = new NotebookVisibilityTypeConverter();
    }

    @Test
    void should_store_each_visibility_as_its_value() {
        Integer privateValue = notebookVisibilityTypeConverter.convertToDatabaseColumn(NotebookVisibilityType.PRIVATE);
        Integer sharedValue = notebookVisibilityTypeConverter.convertToDatabaseColumn(NotebookVisibilityType.SHARED);
        Integer publicValue = notebookVisibilityTypeConverter.convertToDatabaseColumn(NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE);

        assertThat(privateValue).isZero();
        assertThat(sharedValue).isEqualTo(1);
        assertThat(publicValue).isEqualTo(2);
    }

    @Test
    void should_store_missing_visibility_as_private() {
        Integer value = notebookVisibilityTypeConverter.convertToDatabaseColumn(null);

        assertThat(value).isZero();
    }

    @Test
    void should_read_each_value_as_its_visibility() {
        NotebookVisibilityType privateVisibility = notebookVisibilityTypeConverter.convertToEntityAttribute(0);
        NotebookVisibilityType sharedVisibility = notebookVisibilityTypeConverter.convertToEntityAttribute(1);
        NotebookVisibilityType publicVisibility = notebookVisibilityTypeConverter.convertToEntityAttribute(2);

        assertThat(privateVisibility).isEqualTo(NotebookVisibilityType.PRIVATE);
        assertThat(sharedVisibility).isEqualTo(NotebookVisibilityType.SHARED);
        assertThat(publicVisibility).isEqualTo(NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE);
    }

    @Test
    void should_read_missing_or_unknown_value_as_private() {
        NotebookVisibilityType missingVisibility = notebookVisibilityTypeConverter.convertToEntityAttribute(null);
        NotebookVisibilityType unknownVisibility = notebookVisibilityTypeConverter.convertToEntityAttribute(9);

        assertThat(missingVisibility).isEqualTo(NotebookVisibilityType.PRIVATE);
        assertThat(unknownVisibility).isEqualTo(NotebookVisibilityType.PRIVATE);
    }
}
