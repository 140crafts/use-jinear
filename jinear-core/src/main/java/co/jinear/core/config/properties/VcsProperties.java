package co.jinear.core.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

@Getter
@Setter
@Configuration
@PropertySource("classpath:application.properties")
public class VcsProperties {

    @Value("${jinear.vcs.private-network-access-enabled:false}")
    private Boolean privateNetworkAccessEnabled = Boolean.FALSE;

    public boolean isPrivateNetworkAccessAllowed() {
        return Boolean.TRUE.equals(privateNetworkAccessEnabled);
    }
}
