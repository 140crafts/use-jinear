import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import { useInitializeChecklistMutation } from "@/store/api/taskChecklistApi";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { useTask } from "../../context/TaskDetailContext";

interface TaskAddChecklistButtonProps {
  className: string;
}

const TaskAddChecklistButton: React.FC<TaskAddChecklistButtonProps> = ({ className }) => {
  const { t } = useTranslation();
  const task = useTask();

  const [initializeChecklist, { isLoading: isInitializeChecklistLoading }] = useInitializeChecklistMutation();

  const addChecklist = () => {
    const checklistCount = task.checklists?.length != null ? task.checklists.length : 0;
    const newChecklistTitle = t("newChecklistDefaultTitle").replace("${no}", `${checklistCount + 1}`);
    initializeChecklist({
      taskId: task.taskId,
      title: newChecklistTitle,
    });
  };

  return (
    <Button
      className={className}
      variant={ButtonVariants.outline}
      heightVariant={ButtonHeight.short}
      disabled={isInitializeChecklistLoading}
      loading={isInitializeChecklistLoading}
      onClick={addChecklist}
    >
      {t("taskDetailAddChecklistButtonLabel")}
    </Button>
  );
};

export default TaskAddChecklistButton;
