package co.jinear.core.controller.richtext;

import co.jinear.core.manager.richtext.RichTextImageManager;
import co.jinear.core.model.response.richtext.RichTextTaskImageUploadResponse;
import co.jinear.core.model.response.richtext.RichTextTempImageResponse;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Slf4j
@RestController
@RequestMapping(value = "/v1/rich-text/image")
@RequiredArgsConstructor
public class RichTextImageController {

    private final RichTextImageManager richTextImageManager;

    @PostMapping(value = "/{workspaceId}/upload", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public RichTextTempImageResponse upload(@PathVariable String workspaceId,
                                            MultipartFile file) {
        return richTextImageManager.upload(workspaceId, file);
    }

    @PostMapping(value = "/{workspaceId}/upload/task-image", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public RichTextTaskImageUploadResponse uploadTaskImage(@PathVariable String workspaceId,
                                                           @RequestParam("file") MultipartFile file) {
        return richTextImageManager.uploadTaskImage(workspaceId, file);
    }

    @GetMapping(value = "/task-image/{mediaId}")
    @ResponseStatus(HttpStatus.OK)
    public void downloadTaskImage(@PathVariable String mediaId,
                                  HttpServletResponse response) throws IOException {
        richTextImageManager.downloadTaskImage(response, mediaId);
    }
}
