import CustomIcon from "@/components/customIcon/CustomIcon";
import type {ProjectDto} from "@/model/be/jinear-core";
import cn from "classnames";
import React from "react";
import {LuHouse} from "react-icons/lu";
import styles from "./ProjectIcon.module.scss";

const DEFAULT_SIZE = 16;

interface ProjectIconProps {
    project?: Pick<ProjectDto, "icon" | "iconColor" | "profilePicture">;
    size?: number;
    className?: string;
}

const ProjectIcon: React.FC<ProjectIconProps> = ({project, size = DEFAULT_SIZE, className}) => {
    const imageUrl = project?.profilePicture?.url;
    if (imageUrl) {
        return <img src={imageUrl} alt="" width={size} height={size} draggable={false} className={cn(styles.image, className)}/>;
    }
    return (
        <CustomIcon
            icon={project?.icon}
            hexColorWithoutHash={project?.iconColor}
            fallbackIcon={LuHouse}
            size={size}
            className={cn(styles.icon, className)}
        />
    );
};

export default ProjectIcon;
