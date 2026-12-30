package co.jinear.core.model.request.vcs;

import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString
public class VcsConnectionInitializeRequest extends BaseRequest {

    @NotNull
    private VcsProvider provider;

    @Nullable
    @Size(max = 255)
    private String baseUrl;

    @NotBlank
    @ToString.Exclude
    private String accessToken;
}
