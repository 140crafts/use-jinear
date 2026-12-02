import AssigneeCell from "@/components/assigneeCell/AssigneeCell";
import Button from "@/components/button";
import {useTaskContextMenu, useTaskContextMenuBelowClickedElement} from "@/components/taskContextMenu/useTaskContextMenu";
import TaskCustomFieldValueChips from "@/components/taskRow/taskCustomFieldValueChips/TaskCustomFieldValueChips";
import TopicInfo from "@/components/taskRow/topicInfo/TopicInfo";
import TeamTagCell from "@/components/teamTagCell/TeamTagCell";
import useWindowSize from "@/hooks/useWindowSize";
import type {TaskDto} from "@/model/be/jinear-core";
import {popTaskOverviewModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import cn from "classnames";
import React from "react";
import useTranslation from "@/locales/useTranslation";
import {IoEllipsisVertical} from "react-icons/io5";
import styles from "./StatusBoardTaskCard.module.css";
import {Link} from "react-router-dom";

interface StatusBoardTaskCardProps {
    task: TaskDto;
    index?: number;
    onDragStart?: (e: React.DragEvent<HTMLAnchorElement>, taskId: string) => void;
    onDragEnd?: () => void;
    isDragging?: boolean;
}

const StatusBoardTaskCard: React.FC<StatusBoardTaskCardProps> = ({
                                                                     task,
                                                                     index = 0,
                                                                     onDragStart,
                                                                     onDragEnd,
                                                                     isDragging = false
                                                                 }) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {isMobile} = useWindowSize();
    const openContextMenuAtCursor = useTaskContextMenu(task);
    const openContextMenuBelowButton = useTaskContextMenuBelowClickedElement(task);

    const onLinkClick = (event: React.MouseEvent<HTMLAnchorElement> | undefined) => {
        if (!isMobile) {
            event?.preventDefault();
            openTaskOverviewModal();
        }
    };

    const openTaskOverviewModal = () => {
        const workspaceName = task?.workspace?.username;
        const taskTag = `${task?.team?.tag}-${task?.teamTagNo}`;
        dispatch(popTaskOverviewModal({taskTag, workspaceName, task: task ?? undefined, visible: true}));
    };

    const handleDragStart = (e: React.DragEvent<HTMLAnchorElement>) => {
        e.dataTransfer.effectAllowed = "move";
        e.dataTransfer.setData("text/plain", task.taskId);
        onDragStart?.(e, task.taskId);
    };

    return (
        <Link
            to={`/${task.workspace?.username}/task/${task.team?.tag}-${task.teamTagNo}`}
            className={cn(styles.container, {[styles.dragging]: isDragging})}
            onClick={onLinkClick}
            onContextMenu={openContextMenuAtCursor}
            draggable
            onDragStart={handleDragStart}
            onDragEnd={onDragEnd}
            onDragLeave={onDragEnd}
        >
            <div className={cn(styles.title)}>{task.title}</div>
            <TaskCustomFieldValueChips task={task}/>
            <div className={styles.infoContainer}>
                {task.topic && <TopicInfo topic={task.topic}/>}
                <AssigneeCell
                    task={task}
                    tooltipPosition={task.workflowStatus.workflowStateGroup == "BACKLOG" ? "left" : "right"}
                    className={styles.taskIconButton}
                />
                <TeamTagCell task={task} className={styles.taskTagCell}/>
                <Button
                    className={styles.taskIconButton}
                    onClick={openContextMenuBelowButton}
                    aria-label={t("taskRowMoreActionsLabel")}
                >
                    <IoEllipsisVertical size={12}/>
                </Button>
            </div>
        </Link>
    );
};

export default StatusBoardTaskCard;
