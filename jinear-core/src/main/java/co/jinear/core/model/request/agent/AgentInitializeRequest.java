package co.jinear.core.model.request.agent;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Set;

@Getter
@Setter
@ToString
public class AgentInitializeRequest {

    @NotBlank
    @Size(max = 64)
    private String name;

    @NotEmpty
    private Set<String> scopes;
}
