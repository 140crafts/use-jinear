import { useRetrieveWorkspaceProjectsQuery } from "@/store/api/projectApi";

export const useProjectFromName = (projectUsername?: string, workspaceId?: string) => {
  const { data: projectsResponse } = useRetrieveWorkspaceProjectsQuery(workspaceId || "", {
    skip: workspaceId == null,
  });
  return projectsResponse?.data.find((projectDto) => projectDto.username == projectUsername);
};
