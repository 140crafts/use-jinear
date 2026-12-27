import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import { anchorOfTrigger } from "@/components/dropdownMenu/DropdownMenuPanel";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import { popTaskWorkflowStatusMenu } from "@/store/slice/modalSlice";
import { useAppDispatch } from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { useTask } from "../../context/TaskDetailContext";

interface ChangeWorkflowStatusButtonProps {
  className: string;
}

const ChangeWorkflowStatusButton: React.FC<ChangeWorkflowStatusButtonProps> = ({ className }) => {
  const task = useTask();
  const { t } = useTranslation();
  const dispatch = useAppDispatch();

  const openWorkflowStatusMenu = (event: React.MouseEvent<HTMLElement>) => {
    dispatch(popTaskWorkflowStatusMenu({ visible: true, task, anchor: anchorOfTrigger(event.currentTarget) }));
  };

  return (
    <Button
      onClick={openWorkflowStatusMenu}
      variant={ButtonVariants.outline}
      heightVariant={ButtonHeight.short}
      className={className}
      data-tooltip-right={t("taskDetailChangeWorkflowStatusTooltip")}
      aria-haspopup="menu"
    >
      <WorkflowStatusIcon workflowStatus={task.workflowStatus} size={20} />
      {task.workflowStatus.name}
    </Button>
  );
};

export default ChangeWorkflowStatusButton;
