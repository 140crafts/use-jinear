import React from "react";
import styles from "./WorkspaceProjectsListTitle.module.css";
import type {WorkspaceDto} from "@/be/jinear-core";
import useTranslation from "@/locals/useTranslation";
import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {useAppDispatch} from "@/store";
import {popNewProjectModal} from "@/slice/modalSlice";

interface WorkspaceProjectsListTitleProps {
    workspace?: WorkspaceDto;
    projectCount?: number;
}

const WorkspaceProjectsListTitle: React.FC<WorkspaceProjectsListTitleProps> = ({workspace, projectCount}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();

    const openNewProjectModal = () => {
        dispatch(popNewProjectModal({visible: true, workspace}));
    };

    return (
        <div className={styles.container}>
            <h2>{t("workspaceProjectListTitle")}{projectCount ? ` (${projectCount})` : ""}</h2>
            <div className={"flex-1"}/>
            <Button variant={ButtonVariants.contrast} heightVariant={ButtonHeight.short} onClick={openNewProjectModal}>
                {t("workspaceProjectListNewProjectButton")}
            </Button>
        </div>
    );
};

export default WorkspaceProjectsListTitle;