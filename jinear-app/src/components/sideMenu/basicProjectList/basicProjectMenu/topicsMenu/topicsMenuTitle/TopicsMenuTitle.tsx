import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";

import React from "react";
import {IoAdd, IoPricetagOutline} from "react-icons/io5";
import styles from "./TopicsMenuTitle.module.css";
import {useLocation} from "react-router-dom";

interface TopicsMenuTitleProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
}

const TopicsMenuTitle: React.FC<TopicsMenuTitleProps> = ({workspace, project}) => {
    const {t} = useTranslation();
    const {pathname} = useLocation();
    const topicsPath = `/${workspace.username}/tasks/${project.username}/topic/list`;

    return (
        <div className={styles.container}>
            <Button
                className={styles.labelButton}
                variant={pathname == topicsPath ? ButtonVariants.filled : ButtonVariants.hoverFilled2}
                href={`/${workspace?.username}/tasks/${project?.username}/topic/list`}
            >
                <IoPricetagOutline/>
                <div>{t("sideMenuProjectTopics")}</div>
            </Button>
            <div className={styles.actionButtonsContainer}>
                {project.projectState == "ACTIVE" && (
                    <Button
                        variant={ButtonVariants.hoverFilled2}
                        heightVariant={ButtonHeight.short}
                        href={`/${workspace?.username}/tasks/${project?.username}/topic/new`}
                        data-tooltip-right={t("sideMenuProjectTopicsNew")}
                    >
                        <IoAdd/>
                    </Button>
                )}
            </div>
        </div>
    );
};

export default TopicsMenuTitle;
