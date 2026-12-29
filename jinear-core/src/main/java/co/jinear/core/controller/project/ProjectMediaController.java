package co.jinear.core.controller.project;

import co.jinear.core.manager.project.ProjectMediaManager;
import co.jinear.core.model.response.BaseResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/project/media")
public class ProjectMediaController {

    private final ProjectMediaManager projectMediaManager;

    @PostMapping(value = "/{projectId}/profile-picture", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse changeProjectProfilePicture(@PathVariable String projectId,
                                                    @RequestParam("file") MultipartFile file) {
        return projectMediaManager.changeProjectProfilePicture(projectId, file);
    }

    @DeleteMapping("/{projectId}/profile-picture")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse removeProjectProfilePicture(@PathVariable String projectId) {
        return projectMediaManager.removeProjectProfilePicture(projectId);
    }

    @PostMapping(value = "/{projectId}/cover-image", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse changeProjectCoverImage(@PathVariable String projectId,
                                                @RequestParam("file") MultipartFile file) {
        return projectMediaManager.changeProjectCoverImage(projectId, file);
    }

    @DeleteMapping("/{projectId}/cover-image")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse removeProjectCoverImage(@PathVariable String projectId) {
        return projectMediaManager.removeProjectCoverImage(projectId);
    }
}
