import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import cn from "classnames";
import { useOpenTaskActionMenu } from "@/components/taskActionMenu/useOpenTaskActionMenu";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { useTask } from "../../context/TaskDetailContext";
import styles from "./TaskBoardsButton.module.css";

interface TaskBoardsButtonProps {
  className: string;
}

const TaskBoardsButton: React.FC<TaskBoardsButtonProps> = ({ className }) => {
  const { t } = useTranslation();
  const task = useTask();
  const openMenu = useOpenTaskActionMenu(task, "boards");

  return (
    <Button
      className={cn(styles.subscribeButton, className)}
      variant={ButtonVariants.outline}
      heightVariant={ButtonHeight.short}
      onClick={openMenu}
      aria-haspopup="menu"
      data-tooltip-right={t("taskBoardsActionButtonTooltip")}
    >
      {t("taskBoardsActionButtonLabel")}
    </Button>
  );
};

export default TaskBoardsButton;
