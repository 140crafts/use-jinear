package co.jinear.core.system.util;

import co.jinear.core.configuration.BaseTest;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URL;

import static org.assertj.core.api.Assertions.assertThat;

class ContentTypeFinderTest extends BaseTest {

    private HttpServer httpServer;

    @BeforeEach
    void setUp() throws IOException {
        httpServer = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        httpServer.createContext("/image", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "image/png");
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        httpServer.createContext("/video", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "video/mp4");
            exchange.getResponseHeaders().add("Content-Length", "2048");
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        httpServer.createContext("/unknown-type", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/x-unknown");
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        httpServer.createContext("/disposition", exchange -> {
            exchange.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"photo.jpg\"");
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        httpServer.createContext("/no-headers", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        httpServer.start();
    }

    @AfterEach
    void tearDown() {
        httpServer.stop(0);
    }

    @ParameterizedTest
    @CsvSource({
            "video/mp4,mp4",
            "video/quicktime,mov",
            "image/jpeg,jpeg",
            "image/png,png",
            "image/gif,gif",
            "image/webp,webp"
    })
    void should_map_known_content_types_to_extensions(String contentType, String extension) {
        assertThat(ContentTypeFinder.getFileExtensionFromContentType(contentType)).isEqualTo(extension);
    }

    @Test
    void should_answer_null_for_an_unknown_content_type() {
        assertThat(ContentTypeFinder.getFileExtensionFromContentType("application/pdf")).isNull();
    }

    @Test
    void should_answer_null_for_a_blank_or_null_content_type() {
        assertThat(ContentTypeFinder.getFileExtensionFromContentType(null)).isNull();
        assertThat(ContentTypeFinder.getFileExtensionFromContentType("")).isNull();
        assertThat(ContentTypeFinder.getFileExtensionFromContentType("   ")).isNull();
    }

    @Test
    void should_find_content_type_and_extension_from_the_head_response() throws Exception {
        UrlContentInfo info = ContentTypeFinder.findUrlContentInfo(url("/image"));

        assertThat(info.getContentType()).isEqualTo("image/png");
        assertThat(info.getFileExtension()).isEqualTo("png");
        assertThat(info.getContentLength()).isZero();
    }

    @Test
    void should_find_the_content_length() throws Exception {
        UrlContentInfo info = ContentTypeFinder.findUrlContentInfo(url("/video"));

        assertThat(info.getContentType()).isEqualTo("video/mp4");
        assertThat(info.getFileExtension()).isEqualTo("mp4");
        assertThat(info.getContentLength()).isEqualTo(2048L);
    }

    @Test
    void should_keep_the_content_type_and_find_no_extension_for_an_unknown_type() throws Exception {
        UrlContentInfo info = ContentTypeFinder.findUrlContentInfo(url("/unknown-type"));

        assertThat(info.getContentType()).isEqualTo("application/x-unknown");
        assertThat(info.getFileExtension()).isNull();
    }

    @Test
    void should_use_the_file_name_of_the_content_disposition_when_there_is_no_content_type() throws Exception {
        UrlContentInfo info = ContentTypeFinder.findUrlContentInfo(url("/disposition"));

        assertThat(info.getContentType()).isEqualTo("image/jpeg");
        assertThat(info.getFileExtension()).isEqualTo("jpg");
    }

    @Test
    void should_answer_empty_values_when_the_response_has_no_headers() throws Exception {
        UrlContentInfo info = ContentTypeFinder.findUrlContentInfo(url("/no-headers"));

        assertThat(info.getContentType()).isNull();
        assertThat(info.getFileExtension()).isNull();
        assertThat(info.getContentLength()).isZero();
    }

    @Test
    void should_answer_null_when_the_server_cannot_be_reached() throws Exception {
        URL unreachable = URI.create("http://" + InetAddress.getLoopbackAddress().getHostAddress() + ":1/none").toURL();

        UrlContentInfo info = ContentTypeFinder.findUrlContentInfo(unreachable);

        assertThat(info).isNull();
    }

    private URL url(String path) throws Exception {
        String host = InetAddress.getLoopbackAddress().getHostAddress();
        return URI.create("http://" + host + ":" + httpServer.getAddress().getPort() + path).toURL();
    }
}
