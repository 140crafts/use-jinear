package co.jinear.core.model.dto.project.member;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

// The star and the order are private to the member. Never put them on ProjectMemberDto, because other members can read that one.
@Getter
@Setter
@ToString(callSuper = true)
public class CurrentAccountProjectMembershipDto extends ProjectMemberDto {

    private Boolean isStarred;
    private Integer order;
}
