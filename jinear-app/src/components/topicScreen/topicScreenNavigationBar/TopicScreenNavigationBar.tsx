import Button, {ButtonVariants} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {LuArrowLeft} from "react-icons/lu";
import styles from "./TopicScreenNavigationBar.module.css";

interface TopicScreenNavigationBarProps {
    workspaceUsername: string;
    teamUsername: string;
}

const TopicScreenNavigationBar: React.FC<TopicScreenNavigationBarProps> = ({workspaceUsername, teamUsername}) => {
    const {t} = useTranslation();
    const teamSettingsTopicsTabPath = `/${workspaceUsername}/tasks/${encodeURIComponent(teamUsername)}/settings?tab=topics`;

    return (
        <div className={styles.container}>
            <Button
                className={styles.backButton}
                variant={ButtonVariants.hoverFilled2}
                href={teamSettingsTopicsTabPath}
            >
                <LuArrowLeft/>
                {t("topicScreenBackToTopicsButton")}
            </Button>
        </div>
    );
};

export default TopicScreenNavigationBar;
