import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import { getTextColor } from "@/util/colorHelper";
import { useOpenTaskActionMenu } from "@/components/taskActionMenu/useOpenTaskActionMenu";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { useTask } from "../../context/TaskDetailContext";

interface ChangeTopicButtonProps {}

const ChangeTopicButton: React.FC<ChangeTopicButtonProps> = ({}) => {
  const task = useTask();
  const openMenu = useOpenTaskActionMenu(task, "topic");
  const { t } = useTranslation();

  return (
    <Button
      variant={ButtonVariants.outline}
      heightVariant={ButtonHeight.short}
      data-tooltip-right={t("taskDetailChangeTopicTooltip")}
      onClick={openMenu}
      aria-haspopup="menu"
      style={{
        backgroundColor: task.topic ? `#${task.topic?.color}` : undefined,
      }}
    >
      {task.topic ? (
        <b
          style={{
            color: task.topic ? getTextColor(`#${task.topic.color}`) : undefined,
          }}
        >
          {task.topic.name}
        </b>
      ) : (
        <>{t("taskDetailInfoActionBarAssignTopic")}</>
      )}
    </Button>
  );
};

export default ChangeTopicButton;
