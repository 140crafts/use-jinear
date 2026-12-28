import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import { format } from "date-fns";
import { useOpenTaskActionMenu } from "@/components/taskActionMenu/useOpenTaskActionMenu";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { useTask } from "../../context/TaskDetailContext";
import styles from "./TaskAssignedDateButton.module.css";

interface TaskAssignedDateButtonProps {}

const TaskAssignedDateButton: React.FC<TaskAssignedDateButtonProps> = ({}) => {
  const { t } = useTranslation();
  const task = useTask();
  const openMenu = useOpenTaskActionMenu(task, "assignedDate");
  const assignedDate = new Date(task.assignedDate);

  return (
    <Button
      variant={ButtonVariants.outline}
      heightVariant={ButtonHeight.short}
      className={styles.button}
      onClick={openMenu}
      aria-haspopup="menu"
    >
      {task.assignedDate ? (
        <>
          {t("taskDetailAssignedDate")}
          <b>{format(assignedDate, task.hasPreciseAssignedDate ? t("dateTimeFormat") : t("dateFormat"))}</b>
        </>
      ) : (
        <>{t("taskDetailAddAssignedDate")}</>
      )}
    </Button>
  );
};

export default TaskAssignedDateButton;
