import Button, {ButtonVariants} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {LuArrowLeft} from "react-icons/lu";
import styles from "./TopicScreenNavigationBar.module.css";

interface TopicScreenNavigationBarProps {
    workspaceUsername: string;
    projectUsername: string;
}

const TopicScreenNavigationBar: React.FC<TopicScreenNavigationBarProps> = ({workspaceUsername, projectUsername}) => {
    const {t} = useTranslation();
    const projectSettingsTopicsTabPath = `/${workspaceUsername}/tasks/${encodeURIComponent(projectUsername)}/settings?tab=topics`;

    return (
        <div className={styles.container}>
            <Button
                className={styles.backButton}
                variant={ButtonVariants.hoverFilled2}
                href={projectSettingsTopicsTabPath}
            >
                <LuArrowLeft/>
                {t("topicScreenBackToTopicsButton")}
            </Button>
        </div>
    );
};

export default TopicScreenNavigationBar;
