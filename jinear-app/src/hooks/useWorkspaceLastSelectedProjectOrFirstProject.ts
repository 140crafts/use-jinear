import {useRetrieveMembershipsQuery} from "@/store/api/projectMemberApi";
import {useTypedSelector} from "@/store";
import {selectLastSelectedProjectIdOfWorkspace} from "@/store/slice/displayPreferenceSlice";
import {findActiveProjectWithIdOrFirstProject} from "@/util/projectHelper";

export const useWorkspaceLastSelectedProjectOrFirstProject = (workspaceId?: string) => {
    const {currentData: membershipsResponse} = useRetrieveMembershipsQuery(
        {workspaceId: workspaceId || ""},
        {skip: !workspaceId}
    );
    const lastSelectedProjectId = useTypedSelector(selectLastSelectedProjectIdOfWorkspace(workspaceId));
    const projectsOfMemberships = membershipsResponse?.data?.map((projectMemberDto) => projectMemberDto.project);

    return findActiveProjectWithIdOrFirstProject(projectsOfMemberships, lastSelectedProjectId);
};
