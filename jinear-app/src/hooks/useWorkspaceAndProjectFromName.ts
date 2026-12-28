import { useProjectFromName } from "./useProjectFromName";
import { useWorkspaceFromName } from "./useWorkspaceFromName";

export const useWorkspaceAndProjectFromName = (workspaceName?: string, projectUsername?: string) => {
  const workspace = useWorkspaceFromName(workspaceName);
  const project = useProjectFromName(projectUsername, workspace?.workspaceId);
  return { workspace, project };
};
