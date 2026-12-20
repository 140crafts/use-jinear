import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import { popChangeTaskWorkflowStatusModal } from "@/store/slice/modalSlice";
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

  const popChangeWorkflowStatusModal = () => {
    dispatch(popChangeTaskWorkflowStatusModal({ visible: true, task }));
  };

  return (
    <Button
      onClick={popChangeWorkflowStatusModal}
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
