import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import { useOpenTaskActionMenu } from "@/components/taskActionMenu/useOpenTaskActionMenu";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { useTask } from "../../context/TaskDetailContext";

interface RemindersButtonProps {
  className?: string;
}

const RemindersButton: React.FC<RemindersButtonProps> = ({ className }) => {
  const { t } = useTranslation();
  const task = useTask();
  const openMenu = useOpenTaskActionMenu(task, "reminders");
  const reminders = task.taskReminders || [];
  const additionalLabel = (reminders?.length || 0) > 0 ? ` (${reminders?.length})` : "";

  return (
    <Button className={className} variant={ButtonVariants.outline} heightVariant={ButtonHeight.short} onClick={openMenu} aria-haspopup="menu">
      {t("taskDetailRemindersButtonLabel") + additionalLabel}
    </Button>
  );
};

export default RemindersButton;
