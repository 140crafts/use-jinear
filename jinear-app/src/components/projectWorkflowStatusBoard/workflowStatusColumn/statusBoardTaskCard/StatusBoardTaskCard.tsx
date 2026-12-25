import AssigneeCell from "@/components/assigneeCell/AssigneeCell";
import Button from "@/components/button";
import {useTaskContextMenu, useTaskContextMenuBelowClickedElement} from "@/components/taskContextMenu/useTaskContextMenu";
import TaskCustomFieldValueChips from "@/components/taskRow/taskCustomFieldValueChips/TaskCustomFieldValueChips";
import TopicInfo from "@/components/taskRow/topicInfo/TopicInfo";
import {useOpenTaskFromList} from "@/components/taskRow/useOpenTaskFromList";
import ProjectTagCell from "@/components/projectTagCell/ProjectTagCell";
import type {TaskDto} from "@/model/be/jinear-core";
import cn from "classnames";
import React from "react";
import useTranslation from "@/locales/useTranslation";
import {IoEllipsisVertical} from "react-icons/io5";
import styles from "./StatusBoardTaskCard.module.css";
import {Link} from "react-router-dom";

interface StatusBoardTaskCardProps {
    task: TaskDto;
    index?: number;
    onDragStart?: (e: React.DragEvent<HTMLDivElement>, taskId: string) => void;
    onDragEnd?: () => void;
    isDragging?: boolean;
    isWorkflowStatusUpdatePending?: boolean;
}

const StatusBoardTaskCard: React.FC<StatusBoardTaskCardProps> = ({
                                                                     task,
                                                                     index = 0,
                                                                     onDragStart,
                                                                     onDragEnd,
                                                                     isDragging = false,
                                                                     isWorkflowStatusUpdatePending = false
                                                                 }) => {
    const {t} = useTranslation();
    const {taskPath, openTaskPageOnMobileOrOverviewModal, openOverviewModalOnPlainDesktopClick} = useOpenTaskFromList(task);
    const openContextMenuAtCursor = useTaskContextMenu(task);
    const openContextMenuBelowButton = useTaskContextMenuBelowClickedElement(task);

    const handleDragStart = (e: React.DragEvent<HTMLDivElement>) => {
        e.dataTransfer.effectAllowed = "move";
        e.dataTransfer.setData("text/plain", task.taskId);
        onDragStart?.(e, task.taskId);
    };

    return (
        <div
            className={cn(styles.container, {
                [styles.dragging]: isDragging,
                [styles.workflowStatusUpdatePending]: isWorkflowStatusUpdatePending
            })}
            onContextMenu={openContextMenuAtCursor}
            draggable={!isWorkflowStatusUpdatePending}
            onDragStart={handleDragStart}
            onDragEnd={onDragEnd}
            onDragLeave={onDragEnd}
        >
            <Link
                to={taskPath}
                className={cn(styles.title, styles.titleLink)}
                onClick={openOverviewModalOnPlainDesktopClick}
                draggable={false}
            >
                {task.title}
            </Link>
            <TaskCustomFieldValueChips task={task} onChipClick={openTaskPageOnMobileOrOverviewModal}/>
            <div className={styles.infoContainer}>
                {task.topic && <TopicInfo topic={task.topic}/>}
                <AssigneeCell
                    task={task}
                    tooltipPosition={task.workflowStatus.workflowStateGroup == "BACKLOG" ? "left" : "right"}
                    className={styles.taskIconButton}
                />
                <ProjectTagCell task={task} className={styles.taskTagCell}/>
                <Button
                    className={styles.taskIconButton}
                    onClick={openContextMenuBelowButton}
                    aria-label={t("taskRowMoreActionsLabel")}
                >
                    <IoEllipsisVertical size={12}/>
                </Button>
            </div>
        </div>
    );
};

export default StatusBoardTaskCard;
