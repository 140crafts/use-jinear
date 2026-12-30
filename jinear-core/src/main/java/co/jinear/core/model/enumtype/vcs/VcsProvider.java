package co.jinear.core.model.enumtype.vcs;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum VcsProvider {
    GITHUB(0, "https://github.com"),
    GITLAB(1, "https://gitlab.com");

    private final int value;
    private final String hostedBaseUrl;
}
