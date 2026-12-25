import Button, { ButtonVariants } from "@/components/button";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import type { ProjectWorkflowStatusDto } from "@/model/be/jinear-core";
import { useUpdateTaskWorkflowStatusMutation } from "@/store/api/taskWorkflowStatusApi";

import {
  changeLoadingModalVisibility,
  closeChangeTaskWorkflowStatusModal,
  selectChangeTaskWorkflowStatusModalTask,
} from "@/store/slice/modalSlice";
import { useAppDispatch, useTypedSelector } from "@/store";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React, { useEffect } from "react";
import styles from "./StatusListButton.module.css";

interface StatusListButtonProps {
  wfs: ProjectWorkflowStatusDto;
}

const StatusListButton: React.FC<StatusListButtonProps> = ({ wfs }) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const task = useTypedSelector(selectChangeTaskWorkflowStatusModalTask);
  const currentWorkflowStatusId = task?.workflowStatus.projectWorkflowStatusId;

  const [updateTaskWorkflowStatus, { isLoading, isSuccess }] = useUpdateTaskWorkflowStatusMutation();

  const close = () => {
    dispatch(closeChangeTaskWorkflowStatusModal());
  };

  const change = () => {
    if (task) {
      dispatch(changeLoadingModalVisibility({ visible: true }));
      updateTaskWorkflowStatus({
        taskId: task?.taskId,
        workflowStatusId: wfs.projectWorkflowStatusId,
      });
    }
  };

  useEffect(() => {
    if (isSuccess) {
      close();
      dispatch(changeLoadingModalVisibility({ visible: false }));
    }
  }, [isSuccess]);

  return (
    <Button
      key={wfs.projectWorkflowStatusId}
      disabled={isLoading}
      className={styles.button}
      onClick={change}
      variant={wfs.projectWorkflowStatusId == currentWorkflowStatusId ? ButtonVariants.filled2 : ButtonVariants.default}
      data-tooltip-multiline={
        ["COMPLETED", "CANCELLED"].indexOf(wfs.workflowStateGroup) != -1 && wfs.projectWorkflowStatusId != currentWorkflowStatusId
          ? t("taskStatusChangeModalRemovesRemindersTooltip")
          : null
      }
    >
      <div className={styles.iconContainer}><WorkflowStatusIcon workflowStatus={wfs} size={20} /></div>
      <div className={cn("line-clamp-2", styles.label)}>{wfs.name}</div>
    </Button>
  );
};

export default StatusListButton;
