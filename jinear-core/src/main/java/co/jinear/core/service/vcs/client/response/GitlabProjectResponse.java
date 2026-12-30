package co.jinear.core.service.vcs.client.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class GitlabProjectResponse {

    @JsonProperty("path_with_namespace")
    private String pathWithNamespace;
}
