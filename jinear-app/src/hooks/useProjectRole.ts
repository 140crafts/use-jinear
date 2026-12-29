import { useRetrieveMembershipsQuery } from "@/store/api/projectMemberApi";

export const useProjectRole = (vo: { workspaceId?: string; projectId?: string }) => {
  const { projectId, workspaceId } = vo;
  const { data: membershipsResponse } = useRetrieveMembershipsQuery(
    { workspaceId: workspaceId || "" },
    {
      skip: workspaceId == null,
    }
  );

  return workspaceId && projectId && membershipsResponse
    ? membershipsResponse?.data?.find((member) => member.projectId == projectId)?.role
    : undefined;
};
