import {type TaskDto } from "@/model/be/jinear-core";
import React from "react";
import Breadcrumb from "../breadcrumb/Breadcrumb";
import BreadcrumbLink from "../breadcrumb/BreadcrumbLink";

interface TaskDetailBreadcrumbProps {
  task: TaskDto;
}

const TaskDetailBreadcrumb: React.FC<TaskDetailBreadcrumbProps> = ({ task }) => {
  const workspaceTitle = task.workspace?.title || "";
  const workspaceUsername = task.workspace?.username || "";
  const projectName = task.project?.name || "";
  const projectUsername = task.project?.username || "";

  return (
    <Breadcrumb>
      <BreadcrumbLink label={workspaceTitle} url={`/${workspaceUsername}`} />
      <BreadcrumbLink label={projectName} url={`/${workspaceUsername}/${projectUsername}`} />
      <BreadcrumbLink
        label={`${task.project?.tag}-${task.projectTagNo}`}
        url={`/${workspaceUsername}/task/${task.project?.tag}-${task.projectTagNo}`}
      />
    </Breadcrumb>
  );
};

export default TaskDetailBreadcrumb;
