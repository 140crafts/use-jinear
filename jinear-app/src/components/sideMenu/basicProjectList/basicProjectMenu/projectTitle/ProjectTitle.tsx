import Button, {ButtonVariants} from "@/components/button";
import type {ProjectDto, ProjectMemberRoleType, WorkspaceDto} from "@/model/be/jinear-core";
import {shortenStringIfMoreThanMaxLength} from "@/util/textUtil";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import {useLocation} from "react-router-dom";
import React from "react";
import {IoEllipsisHorizontal, IoHomeOutline, IoPeopleOutline} from "react-icons/io5";
import styles from "./ProjectTitle.module.css";

interface ProjectTitleProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
    role: ProjectMemberRoleType;
}

const ProjectTitle: React.FC<ProjectTitleProps> = ({workspace, project, role}) => {
    const {t} = useTranslation();

    const {pathname} = useLocation();
    const homePath = `/${workspace?.username}/tasks/${project?.username}`;
    const membersPath = `/${workspace?.username}/tasks/${project?.username}/members`;
    const settingsPath = `/${workspace?.username}/tasks/${project?.username}/settings`;

    return (
        <div className={styles.container}>
            <b className={cn(styles.projectName, "single-line")}>
                {shortenStringIfMoreThanMaxLength({
                    text: project.name,
                    maxLength: 29,
                })}
            </b>
            <Button
                variant={homePath == pathname ? ButtonVariants.filled : ButtonVariants.hoverFilled2}
                href={homePath}
                data-tooltip-right={t("sideMenuProjectHome")}
            >
                <IoHomeOutline/>
            </Button>
            <Button
                variant={membersPath == pathname ? ButtonVariants.filled : ButtonVariants.hoverFilled2}
                href={membersPath}
                data-tooltip-right={t("sideMenuProjectMembers")}
            >
                <IoPeopleOutline/>
            </Button>
            {role == "ADMIN" && (
                <Button
                    variant={settingsPath == pathname ? ButtonVariants.filled : ButtonVariants.hoverFilled2}
                    href={settingsPath}
                    data-tooltip-right={t("sideMenuProjectSettings")}
                >
                    <IoEllipsisHorizontal/>
                </Button>
            )}
        </div>
    );
};

export default ProjectTitle;
