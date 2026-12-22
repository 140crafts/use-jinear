package co.jinear.core.converter.mcp;

import org.springframework.stereotype.Component;

import java.net.URLConnection;
import java.util.Objects;

@Component
public class McpFileContentTypeConverter {

    public String declaredOrGuessedContentType(String declaredContentType, String fileName, String fallbackContentType) {
        if (Objects.nonNull(declaredContentType) && !declaredContentType.isBlank()) {
            return declaredContentType;
        }
        String guessedContentType = URLConnection.guessContentTypeFromName(fileName);
        if (Objects.nonNull(guessedContentType)) {
            return guessedContentType;
        }
        return fallbackContentType;
    }
}
