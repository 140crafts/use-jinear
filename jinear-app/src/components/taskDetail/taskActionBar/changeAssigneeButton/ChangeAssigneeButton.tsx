import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import ProfilePhoto from "@/components/profilePhoto";
import { useOpenTaskActionMenu } from "@/components/taskActionMenu/useOpenTaskActionMenu";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { useTask } from "../../context/TaskDetailContext";
import styles from "./ChangeAssigneeButton.module.css";

interface ChangeAssigneeButtonProps {
  className?: string;
}

const ChangeAssigneeButton: React.FC<ChangeAssigneeButtonProps> = ({ className }) => {
  const task = useTask();
  const openMenu = useOpenTaskActionMenu(task, "assignee");
  const { t } = useTranslation();

  return (
    <Button
      variant={ButtonVariants.outline}
      heightVariant={ButtonHeight.short}
      className={className}
      onClick={openMenu}
      aria-haspopup="menu"
    >
      {task.assignedToAccount ? (
        <>
          <div className={styles.label}>{t("taskDetailAssignedTo")}</div>
          <ProfilePhoto
            boringAvatarKey={task.assignedToAccount.accountId}
            url={task.assignedToAccount.profilePicture?.url}
            wrapperClassName={styles.profilePic}
          />
          <b className={"single-line"}>{task.assignedToAccount.username}</b>
        </>
      ) : (
        <>{t("taskDetailAssignToAccount")}</>
      )}
    </Button>
  );
};

export default ChangeAssigneeButton;
