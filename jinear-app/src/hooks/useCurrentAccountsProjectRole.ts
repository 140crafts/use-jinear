import { useRetrieveMembershipsQuery } from "@/store/api/projectMemberApi";

export const useCurrentAccountsProjectRole = (vo: { workspaceId?: string; projectId?: string }) => {
  const { data: membershipsResponse } = useRetrieveMembershipsQuery(
    { workspaceId: vo.workspaceId || "" },
    { skip: vo.workspaceId == null }
  );
  return membershipsResponse?.data.find((projectMember) => projectMember.projectId == vo.projectId)?.role;
};

export const useCurrentAccountsProjectRoleIsAdmin = (vo: { workspaceId?: string; projectId?: string }) => {
  const role = useCurrentAccountsProjectRole(vo);
  return role == "ADMIN";
};
