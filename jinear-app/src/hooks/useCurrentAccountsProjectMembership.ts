import { useRetrieveMembershipsQuery } from "@/api/projectMemberApi";

export const useCurrentAccountsProjectMembership = (vo: { workspaceId?: string; projectId?: string }) => {
  const { projectId, workspaceId } = vo;
  const { data: membershipsResponse } = useRetrieveMembershipsQuery(
    { workspaceId: workspaceId || "" },
    {
      skip: workspaceId == null
    }
  );
  return workspaceId && projectId && membershipsResponse
    ? membershipsResponse?.data?.find((member) => member.projectId == projectId)
    : undefined;
};