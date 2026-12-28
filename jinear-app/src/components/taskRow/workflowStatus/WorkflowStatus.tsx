import Button, { ButtonVariants } from "@/components/button";
import { useOpenTaskActionMenu } from "@/components/taskActionMenu/useOpenTaskActionMenu";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import type { TaskDto } from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import cn from "classnames";
import styles from "./WorkflowStatus.module.css";

interface WorkflowStatusProps {
  task: TaskDto;
  buttonVariant?: string;
  readOnly?: boolean;
}

const WorkflowStatus: React.FC<WorkflowStatusProps> = ({ task, buttonVariant, readOnly = false }) => {
  const { t } = useTranslation();
  const openWorkflowStatusMenu = useOpenTaskActionMenu(task, "workflowStatus");

  const icon = <div className={styles.iconContainer}><WorkflowStatusIcon workflowStatus={task.workflowStatus} size={17} /></div>;

  if (readOnly) {
    return <div className={cn(styles.container, styles.readOnly)}>{icon}</div>;
  }

  return (
    <Button
      onClick={openWorkflowStatusMenu}
      variant={buttonVariant ? buttonVariant : ButtonVariants.filled}
      className={styles.container}
      data-tooltip={t("taskDetailChangeWorkflowStatusTooltip")}
      aria-label={t("taskDetailChangeWorkflowStatusTooltip")}
      aria-haspopup="menu"
    >
      {icon}
    </Button>
  );
};

export default WorkflowStatus;
