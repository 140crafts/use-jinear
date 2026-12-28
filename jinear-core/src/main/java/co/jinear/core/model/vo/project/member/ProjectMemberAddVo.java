package co.jinear.core.model.vo.project.member;

import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import lombok.*;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class ProjectMemberAddVo {
    private String accountId;
    private String projectId;
    private ProjectMemberRoleType role;
}
