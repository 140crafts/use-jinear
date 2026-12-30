import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import ProfilePhoto from "@/components/profilePhoto";
import {useOpenTaskActionMenu} from "@/components/taskActionMenu/useOpenTaskActionMenu";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useTask} from "../../context/TaskDetailContext";
import styles from "./ChangeCollaboratorsButton.module.css";

interface ChangeCollaboratorsButtonProps {
    className?: string;
}

const VISIBLE_PROFILE_PHOTO_COUNT = 3;

const ChangeCollaboratorsButton: React.FC<ChangeCollaboratorsButtonProps> = ({className}) => {
    const task = useTask();
    const openMenu = useOpenTaskActionMenu(task, "collaborators");
    const {t} = useTranslation();

    const collaborators = task.taskCollaborators ?? [];
    const hasCollaborators = collaborators.length != 0;

    return (
        <Button
            variant={ButtonVariants.outline}
            heightVariant={ButtonHeight.short}
            className={className}
            onClick={openMenu}
            aria-haspopup="menu"
        >
            {hasCollaborators ? (
                <>
                    <div className={styles.label}>{t("taskDetailCollaborators")}</div>
                    <div className={styles.profilePicContainer}>
                        {collaborators.slice(0, VISIBLE_PROFILE_PHOTO_COUNT).map((collaborator) => (
                            <ProfilePhoto
                                key={`task-collaborator-${collaborator.accountId}`}
                                boringAvatarKey={collaborator.accountId}
                                url={collaborator.collaborator.profilePicture?.url}
                                wrapperClassName={styles.profilePic}
                            />
                        ))}
                    </div>
                    <b className={"single-line"}>
                        {collaborators.length == 1
                            ? collaborators[0].collaborator.username
                            : `${collaborators.length}`}
                    </b>
                </>
            ) : (
                <>{t("taskDetailAddCollaborators")}</>
            )}
        </Button>
    );
};

export default ChangeCollaboratorsButton;
