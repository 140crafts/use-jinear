import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import type {CurrentAccountProjectMembershipDto} from "@/model/be/jinear-core";
import {useChangeStarOfProjectMutation} from "@/store/api/projectMemberApi";
import cn from "classnames";
import React from "react";
import {LuStar} from "react-icons/lu";
import styles from "./ProjectStarButton.module.scss";

interface ProjectStarButtonProps {
    membership: CurrentAccountProjectMembershipDto;
    className?: string;
}

const ProjectStarButton: React.FC<ProjectStarButtonProps> = ({membership, className}) => {
    const {t} = useTranslation();
    const [changeStarOfProject] = useChangeStarOfProjectMutation();
    const {workspaceId, projectId, isStarred} = membership;
    const label = t(isStarred ? "projectStarButtonUnstar" : "projectStarButtonStar");

    const toggleStar = () => {
        changeStarOfProject({workspaceId, projectId, isStarred: !isStarred});
    };

    return (
        <Button
            variant={ButtonVariants.hoverFilled2}
            heightVariant={ButtonHeight.short}
            className={className}
            onClick={toggleStar}
            aria-label={label}
            aria-pressed={isStarred}
            data-tooltip-right={label}
        >
            <LuStar className={cn("icon", isStarred && styles.starred)}/>
        </Button>
    );
};

export default ProjectStarButton;
