package co.jinear.core.system.util;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;

class ByteArrayMultipartFileTest extends BaseTest {

    private static final byte[] CONTENT = "hello".getBytes(StandardCharsets.UTF_8);

    @Test
    void should_expose_the_given_metadata_and_content() throws IOException {
        ByteArrayMultipartFile file = new ByteArrayMultipartFile("file", "hello.txt", "text/plain", CONTENT);

        assertThat(file.getName()).isEqualTo("file");
        assertThat(file.getOriginalFilename()).isEqualTo("hello.txt");
        assertThat(file.getContentType()).isEqualTo("text/plain");
        assertThat(file.getSize()).isEqualTo(5L);
        assertThat(file.isEmpty()).isFalse();
        assertThat(file.getBytes()).isEqualTo(CONTENT);
        assertThat(file.getInputStream().readAllBytes()).isEqualTo(CONTENT);
    }

    @Test
    void should_tell_that_a_file_without_bytes_is_empty() {
        ByteArrayMultipartFile file = new ByteArrayMultipartFile("file", "empty.txt", "text/plain", new byte[0]);

        assertThat(file.isEmpty()).isTrue();
        assertThat(file.getSize()).isZero();
    }

    @Test
    void should_transfer_the_bytes_to_a_file(@TempDir File directory) throws IOException {
        ByteArrayMultipartFile file = new ByteArrayMultipartFile("file", "hello.txt", "text/plain", CONTENT);
        File target = new File(directory, "target.txt");

        file.transferTo(target);

        assertThat(Files.readAllBytes(target.toPath())).isEqualTo(CONTENT);
    }
}
