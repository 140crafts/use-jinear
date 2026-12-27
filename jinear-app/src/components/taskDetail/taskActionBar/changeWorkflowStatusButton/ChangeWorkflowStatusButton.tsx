import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import { useOpenTaskActionMenu } from "@/components/taskActionMenu/useOpenTaskActionMenu";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { useTask } from "../../context/TaskDetailContext";

interface ChangeWorkflowStatusButtonProps {
  className: string;
}

const ChangeWorkflowStatusButton: React.FC<ChangeWorkflowStatusButtonProps> = ({ className }) => {
  const task = useTask();
  const openMenu = useOpenTaskActionMenu(task, "workflowStatus");
  const { t } = useTranslation();

  return (
    <Button
      onClick={openMenu}
      aria-haspopup="menu"
      variant={ButtonVariants.outline}
      heightVariant={ButtonHeight.short}
      className={className}
      data-tooltip-right={t("taskDetailChangeWorkflowStatusTooltip")}
    >
      <WorkflowStatusIcon workflowStatus={task.workflowStatus} size={20} />
      {task.workflowStatus.name}
    </Button>
  );
};

export default ChangeWorkflowStatusButton;
