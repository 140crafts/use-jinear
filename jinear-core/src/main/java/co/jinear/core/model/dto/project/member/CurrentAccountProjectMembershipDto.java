package co.jinear.core.model.dto.project.member;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(callSuper = true)
public class CurrentAccountProjectMembershipDto extends ProjectMemberDto {

    private Boolean isStarred;
    private Integer order;
}
