import React from "react";
import styles from "./ProjectsButton.module.css";
import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {LuUser} from "react-icons/lu";
import useTranslation from "@/locals/useTranslation";
import type {WorkspaceDto} from "@/be/jinear-core";
import {useLocation} from "react-router-dom";

interface ProjectsButtonProps {
    workspace: WorkspaceDto;
}

const ProjectsButton: React.FC<ProjectsButtonProps> = ({workspace}) => {
    const {t} = useTranslation();
    const {pathname} = useLocation();
    const projectsPath = `/${workspace.username}/tasks/all-projects`;

    return (
        <Button className={styles.button}
                heightVariant={ButtonHeight.short}
                variant={pathname == projectsPath ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
                href={projectsPath}>
            <LuUser/>
            {t("sideMenuProjectsTitle")}
        </Button>
    );
};

export default ProjectsButton;