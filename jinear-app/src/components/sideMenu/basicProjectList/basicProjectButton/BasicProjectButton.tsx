import React from 'react';
import styles from './BasicProjectButton.module.css';
import Button, {ButtonVariants} from "@/components/button";
import cn from "classnames";
import {shortenStringIfMoreThanMaxLength} from "@/util/textUtil.ts";
import type {ProjectDto, WorkspaceDto} from "@/be/jinear-core.ts";
import {useLocation} from "react-router-dom";

interface BasicProjectButtonProps {
    workspace: WorkspaceDto,
    project: ProjectDto
}

const BasicProjectButton: React.FC<BasicProjectButtonProps> = ({workspace, project}) => {
    const {pathname} = useLocation()
    const homePath = `/${workspace?.username}/tasks/${project?.username}`;
    const atProjectHomePageOrSubPage = pathname == homePath || pathname.startsWith(`${homePath}/`);

    return (
        <Button
            className={styles.projectButton}
            variant={atProjectHomePageOrSubPage ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
            href={homePath}
        >
            <span className={cn(styles.projectName, atProjectHomePageOrSubPage && 'bold', "single-line")}>
                {shortenStringIfMoreThanMaxLength({
                    text: project.name,
                    maxLength: 29,
                })}
            </span>
        </Button>
    );
}

export default BasicProjectButton;