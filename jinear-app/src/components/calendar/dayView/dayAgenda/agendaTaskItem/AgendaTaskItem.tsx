import AssigneeCell from "@/components/assigneeCell/AssigneeCell";
import {useTaskContextMenu} from "@/components/taskContextMenu/useTaskContextMenu";
import TopicInfo from "@/components/taskRow/topicInfo/TopicInfo";
import {useOpenTaskFromList} from "@/components/taskRow/useOpenTaskFromList";
import WorkflowStatus from "@/components/taskRow/workflowStatus/WorkflowStatus";
import type {TaskDto} from "@/model/be/jinear-core";
import cn from "classnames";
import React from "react";
import {Link} from "react-router-dom";
import styles from "./AgendaTaskItem.module.scss";

interface AgendaTaskItemProps {
    task: TaskDto;
}

const AgendaTaskItem: React.FC<AgendaTaskItemProps> = ({task}) => {
    const {taskPath, openOverviewModalOnPlainDesktopClick} = useOpenTaskFromList(task);
    const openContextMenuAtCursor = useTaskContextMenu(task);
    const isArchived = ["COMPLETED", "CANCELLED"].indexOf(task.workflowStatus.workflowStateGroup) != -1;

    return (
        <Link
            to={taskPath}
            onClick={openOverviewModalOnPlainDesktopClick}
            onContextMenu={openContextMenuAtCursor}
            draggable={false}
            className={cn(styles.container, isArchived && styles.archived)}
        >
            <div className={styles.titleRow}>
                <WorkflowStatus task={task} readOnly/>
                <div className={styles.title}>{task.title}</div>
            </div>
            <div className={styles.infoRow}>
                <span className={styles.teamTag}>{task.team?.tag}-{task.teamTagNo}</span>
                {task.topic && <TopicInfo topic={task.topic} className={styles.topic}/>}
                <div className={styles.flexSpacer}/>
                <AssigneeCell task={task} readOnly/>
            </div>
        </Link>
    );
};

export default AgendaTaskItem;
