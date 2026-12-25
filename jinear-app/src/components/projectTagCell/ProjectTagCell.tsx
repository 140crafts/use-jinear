import type {TaskDto} from "@/model/be/jinear-core";
import cn from "classnames";
import React from "react";
import styles from "./ProjectTagCell.module.css";

interface ProjectTagCellProps {
    task: TaskDto;
    className?: string;
}

const ProjectTagCell: React.FC<ProjectTagCellProps> = ({task, className}) => {
    return task && task.project ? (
        <div className={cn(styles.container, className)} data-tooltip-right={task.project.name}>{`${task.project?.tag}-${task.projectTagNo}`}</div>
    ) : null;
};

export default ProjectTagCell;
