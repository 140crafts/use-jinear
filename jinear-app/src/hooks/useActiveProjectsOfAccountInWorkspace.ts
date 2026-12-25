import {useRetrieveMembershipsQuery} from "@/store/api/projectMemberApi";
import {useMemo} from "react";

export const useActiveProjectsOfAccountInWorkspace = (workspaceId?: string) => {
    const {currentData: membershipsResponse} = useRetrieveMembershipsQuery(
        {workspaceId: workspaceId || ""},
        {skip: workspaceId == null || workspaceId == ""}
    );
    return useMemo(
        () => membershipsResponse?.data
            .map((membership) => membership.project)
            .filter((project) => project.projectState == "ACTIVE"),
        [membershipsResponse]
    );
};
