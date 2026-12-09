package co.jinear.core.system;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.assertj.core.api.Assertions.assertThat;

class FileStorageUtilsTest extends BaseTest {

    @Test
    void should_generate_a_path_with_the_original_name() {
        String path = FileStorageUtils.generatePath(MediaOwnerType.TASK, "task-1", FileType.TASK_FILE, "key-1", "report.pdf");

        String expected = String.join(File.separator, "FILE_STORAGE", "TASK", "task-1", "TASK_FILE", "key-1", "report.pdf");
        assertThat(path).isEqualTo(expected);
    }

    @Test
    void should_generate_a_path_without_the_original_name_when_it_is_null() {
        String path = FileStorageUtils.generatePath(MediaOwnerType.USER, "account-1", FileType.PROFILE_PIC, "key-1", null);

        String expected = String.join(File.separator, "FILE_STORAGE", "USER", "account-1", "PROFILE_PIC", "key-1");
        assertThat(path).isEqualTo(expected);
    }
}
