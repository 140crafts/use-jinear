package co.jinear.core.converter.mcp;

import co.jinear.core.model.mcp.view.McpHttpHeaderView;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class McpPresignedUploadConverter {

    public List<McpHttpHeaderView> signedUploadHeaders(String contentType, long size) {
        return List.of(
                McpHttpHeaderView.of(HttpHeaders.CONTENT_TYPE, contentType),
                McpHttpHeaderView.of(HttpHeaders.CONTENT_LENGTH, String.valueOf(size)));
    }

    public String uploadWindowExpiresAtInUtc(ZonedDateTime uploadWindowExpiresAt) {
        return DateTimeFormatter.ISO_INSTANT.format(uploadWindowExpiresAt.toInstant());
    }
}
