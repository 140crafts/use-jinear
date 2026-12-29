import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import { format } from "date-fns";
import { useOpenTaskActionMenu } from "@/components/taskActionMenu/useOpenTaskActionMenu";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { useTask } from "../../context/TaskDetailContext";
import styles from "./TaskDueDateButton.module.css";

interface TaskDueDateButtonProps {}

const TaskDueDateButton: React.FC<TaskDueDateButtonProps> = ({}) => {
  const { t } = useTranslation();
  const task = useTask();
  const openMenu = useOpenTaskActionMenu(task, "dueDate");
  const dueDate = new Date(task.dueDate);

  return (
    <Button
      variant={ButtonVariants.outline}
      heightVariant={ButtonHeight.short}
      className={styles.button}
      onClick={openMenu}
      aria-haspopup="menu"
    >
      {task.dueDate ? (
        <>
          {t("taskDetailDueDate")}
          <b>{format(dueDate, task.hasPreciseDueDate ? t("dateTimeFormat") : t("dateFormat"))}</b>
        </>
      ) : (
        <>{t("taskDetailAddDueDate")}</>
      )}
    </Button>
  );
};

export default TaskDueDateButton;
