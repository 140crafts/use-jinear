import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import PrefilteredPaginatedTaskList from "../taskLists/prefilteredPaginatedTaskList/PrefilteredPaginatedTaskList";
import styles from "./ProjectLongLastingTasks.module.css";

interface ProjectLongLastingTasksProps {
  workspaceId: string;
  projectId: string;
  className?: string;
}

const ProjectLongLastingTasks: React.FC<ProjectLongLastingTasksProps> = ({ workspaceId, projectId, className }) => {
  const { t } = useTranslation();
  return (
    <div className={cn(styles.container, className)}>
      <span>{t("projectLongLastingTasksTitle")}</span>
      <PrefilteredPaginatedTaskList
        id={`ProjectLongLastingTasks`}
        filter={{
          workspaceId: workspaceId,
          projectIdList: [projectId],
          workflowStateGroups: ["BACKLOG", "NOT_STARTED", "STARTED"],
          sort: "IDATE_ASC",
          size: 12,
        }}
        containerClassName={styles.taskList}
        contentContainerClassName={styles.taskListContent}
      />
    </div>
  );
};

export default ProjectLongLastingTasks;
