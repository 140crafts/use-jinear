import AssigneeCell from "@/components/assigneeCell/AssigneeCell";
import Button, {ButtonVariants} from "@/components/button";
import {useTaskContextMenu, useTaskContextMenuBelowClickedElement} from "@/components/taskContextMenu/useTaskContextMenu";
import {useTaskSelection} from "@/components/taskLists/taskSelection/TaskSelectionContext";
import ProjectTagCell from "@/components/projectTagCell/ProjectTagCell";
import type {TaskDto} from "@/model/be/jinear-core";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoEllipsisVertical} from "react-icons/io5";
import styles from "./TaskRow.module.scss";
import TaskCustomFieldValueChips from "./taskCustomFieldValueChips/TaskCustomFieldValueChips";
import TaskSelectionCheckbox from "./taskSelectionCheckbox/TaskSelectionCheckbox";
import TopicInfo from "./topicInfo/TopicInfo";
import {useOpenTaskFromList} from "./useOpenTaskFromList";
import WorkflowStatus from "./workflowStatus/WorkflowStatus";

interface TaskRowProps {
    className?: string;
    withBottomBorderLine?: boolean;
    task: TaskDto;
    readOnly?: boolean;
    customFieldValuesAreShown?: boolean;
    additionalActionsAfterMenuButton?: React.ReactNode;
}

const TaskRow: React.FC<TaskRowProps> = ({
                                             className,
                                             task,
                                             withBottomBorderLine = true,
                                             readOnly = false,
                                             customFieldValuesAreShown = false,
                                             additionalActionsAfterMenuButton
                                         }) => {
    const {t} = useTranslation();
    const {taskPath, openTaskPageOnMobileOrOverviewModal, openOverviewModalOnPlainDesktopClick} = useOpenTaskFromList(task);

    const workflowStateGroup = task.workflowStatus.workflowStateGroup;
    const isArchived = ["COMPLETED", "CANCELLED"].indexOf(workflowStateGroup) != -1;
    const openContextMenuAtCursor = useTaskContextMenu(readOnly ? null : task);
    const openContextMenuBelowButton = useTaskContextMenuBelowClickedElement(task);
    const taskSelection = useTaskSelection();
    const isSelected = taskSelection?.selectedTasks.some((selectedTask) => selectedTask.taskId == task.taskId) ?? false;

    const isShiftClickThatSelects = ({shiftKey, metaKey, ctrlKey}: React.MouseEvent) =>
        taskSelection != null && shiftKey && !metaKey && !ctrlKey;

    const preventTextSelectionOnShiftClick = (event: React.MouseEvent) => {
        if (isShiftClickThatSelects(event)) {
            event.preventDefault();
        }
    };

    const selectRangeOnShiftClick = (event: React.MouseEvent) => {
        if (isShiftClickThatSelects(event)) {
            event.preventDefault();
            event.stopPropagation();
            taskSelection?.selectRangeTo(task);
        }
    };

    return task.workspace && task.project ? (
        <div
            className={cn(
                withBottomBorderLine && styles.bottomBorderLine,
                customFieldValuesAreShown && styles.rowThatAdaptsLayoutToItsWidth,
                isSelected && styles.selectedRow,
                className
            )}
            onContextMenu={openContextMenuAtCursor}
            onMouseDown={preventTextSelectionOnShiftClick}
            onClickCapture={selectRangeOnShiftClick}
        >
            <div className={styles.container}>
                <div className={styles.mainInfoContainer}>
                    {taskSelection && (
                        <TaskSelectionCheckbox task={task} isSelected={isSelected} className={styles.selectionCheckbox}/>
                    )}
                    <WorkflowStatus task={task} buttonVariant={ButtonVariants.default} readOnly={readOnly}/>
                    <Button
                        href={taskPath}
                        className={cn(styles.button, isArchived ? styles.archivedButton : null)}
                        onClick={openOverviewModalOnPlainDesktopClick}
                        draggable={false}
                    >
                        {/* <div className={styles.leftInfoContainer}><ProjectTagCell task={task} /></div> */}
                        <div className={cn(styles.title, isArchived ? styles.archivedTitle : null)}>{task.title}</div>
                    </Button>
                </div>
                <div className={styles.taskInfoContainer}>
                    {customFieldValuesAreShown && (
                        <TaskCustomFieldValueChips task={task} onChipClick={openTaskPageOnMobileOrOverviewModal}/>
                    )}
                    {task.topic && <TopicInfo topic={task.topic} className={styles.topic}/>}
                </div>
                <div className={styles.actionContainer}>
                    <AssigneeCell task={task} readOnly={readOnly} buttonVariant={ButtonVariants.default}/>
                    <ProjectTagCell task={task}/>
                    {!readOnly && (
                        <Button
                            variant={ButtonVariants.filled}
                            className={styles.iconButton}
                            onClick={openContextMenuBelowButton}
                            aria-label={t("taskRowMoreActionsLabel")}
                        >
                            <div className={styles.iconContainer}>
                                <IoEllipsisVertical size={14}/>
                            </div>
                        </Button>
                    )}
                    {additionalActionsAfterMenuButton}
                </div>
            </div>
        </div>
    ) : null;
};

export default TaskRow;
