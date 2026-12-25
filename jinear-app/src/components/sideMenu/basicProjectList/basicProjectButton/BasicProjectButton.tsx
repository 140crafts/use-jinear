import React from "react";
import styles from "./BasicProjectButton.module.css";
import Button, {ButtonVariants} from "@/components/button";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import ProjectStarButton from "@/components/projectStarButton/ProjectStarButton";
import cn from "classnames";
import type {CurrentAccountProjectMembershipDto, WorkspaceDto} from "@/be/jinear-core.ts";
import {useLocation} from "react-router-dom";

interface BasicProjectButtonProps {
    workspace: WorkspaceDto,
    membership: CurrentAccountProjectMembershipDto
}

const BasicProjectButton: React.FC<BasicProjectButtonProps> = ({workspace, membership}) => {
    const {pathname} = useLocation()
    const {project} = membership;
    const homePath = `/${workspace.username}/tasks/${project.username}`;
    const atProjectHomePageOrSubPage = pathname == homePath || pathname.startsWith(`${homePath}/`);

    return (
        <div className={styles.container}>
            <Button
                className={styles.projectButton}
                variant={atProjectHomePageOrSubPage ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
                href={homePath}
                draggable={false}
            >
                <ProjectIcon project={project}/>
                <span className={cn(styles.projectName, atProjectHomePageOrSubPage && "bold", "single-line")}>{project.name}</span>
            </Button>
            <div className={styles.starSlot}>
                <ProjectStarButton membership={membership}/>
            </div>
        </div>
    );
}

export default BasicProjectButton;
