package co.jinear.core.model.request.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.List;

@Getter
@Setter
@ToString
public class TaskInitializeChecklistRequest {

    @NotBlank
    @Size(max = 255)
    private String title;

    @Nullable
    private List<@NotBlank String> itemLabels;
}
