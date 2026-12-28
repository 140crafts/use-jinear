import { useProjectRole } from "@/hooks/useProjectRole";
import { useWorkspaceRole } from "@/hooks/useWorkspaceRole";

export const useWorkspaceOwnerOrAdminOrProjectAdmin = ({ workspaceId, projectId }: {
  workspaceId?: string;
  projectId?: string
}) => {
  const workspaceRole = useWorkspaceRole({ workspaceId }) || "";
  const projectRole = useProjectRole({ projectId, workspaceId });
  return ["OWNER", "ADMIN"].indexOf(workspaceRole) != -1 || projectRole == "ADMIN";
};