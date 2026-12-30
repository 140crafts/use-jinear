package co.jinear.core.model.entity.vcs;

import co.jinear.core.converter.vcs.VcsProviderConverter;
import co.jinear.core.converter.vcs.VcsTokenWriteAccessConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.GenericGenerator;

@Getter
@Setter
@Entity
@DynamicUpdate
@Table(name = "vcs_connection")
public class VcsConnection extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(name = "ULID", strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "vcs_connection_id")
    private String vcsConnectionId;

    @Column(name = "workspace_id")
    private String workspaceId;

    @Convert(converter = VcsProviderConverter.class)
    @Column(name = "provider")
    private VcsProvider provider;

    @Column(name = "base_url")
    private String baseUrl;

    @Column(name = "encrypted_access_token", length = 2048)
    private String encryptedAccessToken;

    @Convert(converter = VcsTokenWriteAccessConverter.class)
    @Column(name = "token_write_access")
    private VcsTokenWriteAccess tokenWriteAccess;
}
