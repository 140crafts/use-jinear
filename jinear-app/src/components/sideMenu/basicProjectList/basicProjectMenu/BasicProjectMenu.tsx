import type { ProjectDto, ProjectMemberRoleType, WorkspaceDto } from "@/model/be/jinear-core";
import { hasWorkspaceFilePermissions } from "@/util/permissionHelper";
import React from "react";
import styles from "./BasicProjectMenu.module.css";
import BoardsMenu from "./boardsMenu/BoardsMenu";
import FilesMenu from "./filesMenu/FilesMenu";
import TasksMenu from "./tasksMenu/TasksMenu";
import ProjectTitle from "./projectTitle/ProjectTitle";
import TopicsMenu from "./topicsMenu/TopicsMenu";

interface BasicProjectMenuProps {
  workspace: WorkspaceDto;
  project: ProjectDto;
  role: ProjectMemberRoleType;
}

const BasicProjectMenu: React.FC<BasicProjectMenuProps> = ({ workspace, project, role }) => {
  return (
    <div className={styles.container}>
      <ProjectTitle workspace={workspace} project={project} role={role} />
      <div className="spacer-h-1" />
      <div className={styles.projectActionButtonContainer}>
        <TasksMenu workspace={workspace} project={project} />
        <BoardsMenu workspace={workspace} project={project} />
        <TopicsMenu workspace={workspace} project={project} />
        {hasWorkspaceFilePermissions(workspace) && <FilesMenu workspace={workspace} project={project} />}
      </div>
    </div>
  );
};

export default BasicProjectMenu;
