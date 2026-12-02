import AssigneeCell from "@/components/assigneeCell/AssigneeCell";
import Button, {ButtonVariants} from "@/components/button";
import {useTaskContextMenu, useTaskContextMenuBelowClickedElement} from "@/components/taskContextMenu/useTaskContextMenu";
import TeamTagCell from "@/components/teamTagCell/TeamTagCell";
import useWindowSize from "@/hooks/useWindowSize";
import type {TaskDto} from "@/model/be/jinear-core";
import {popTaskOverviewModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoEllipsisVertical} from "react-icons/io5";
import styles from "./TaskRow.module.scss";
import TaskCustomFieldValueChips from "./taskCustomFieldValueChips/TaskCustomFieldValueChips";
import TopicInfo from "./topicInfo/TopicInfo";
import WorkflowStatus from "./workflowStatus/WorkflowStatus";

interface TaskRowProps {
    className?: string;
    withBottomBorderLine?: boolean;
    task: TaskDto;
    readOnly?: boolean;
    customFieldValuesAreShown?: boolean;
    additionalActionsBeforeMenuButton?: React.ReactNode;
}

const TaskRow: React.FC<TaskRowProps> = ({
                                             className,
                                             task,
                                             withBottomBorderLine = true,
                                             readOnly = false,
                                             customFieldValuesAreShown = false,
                                             additionalActionsBeforeMenuButton
                                         }) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const tag = `${task.team?.tag}-${task.teamTagNo}`;
    const {isMobile} = useWindowSize();

    const workflowStateGroup = task.workflowStatus.workflowStateGroup;
    const isArchived = ["COMPLETED", "CANCELLED"].indexOf(workflowStateGroup) != -1;
    const openContextMenuAtCursor = useTaskContextMenu(readOnly ? null : task);
    const openContextMenuBelowButton = useTaskContextMenuBelowClickedElement(task);

    const onLinkClick = (event: React.MouseEvent<HTMLAnchorElement> | undefined) => {
        if (!isMobile) {
            event?.preventDefault();
            event?.nativeEvent?.stopImmediatePropagation?.();
            openTaskOverviewModal();
        }
    };

    const openTaskOverviewModal = () => {
        const workspaceName = task?.workspace?.username;
        const taskTag = `${task?.team?.tag}-${task?.teamTagNo}`;
        dispatch(popTaskOverviewModal({taskTag, workspaceName, task: task ?? undefined, visible: true}));
    };

    return task.workspace && task.team ? (
        <div
            className={cn(
                withBottomBorderLine && styles.bottomBorderLine,
                customFieldValuesAreShown && styles.rowThatAdaptsLayoutToItsWidth,
                className
            )}
            onContextMenu={openContextMenuAtCursor}
        >
            <div className={styles.container}>
                <div className={styles.mainInfoContainer}>
                    <WorkflowStatus task={task} buttonVariant={ButtonVariants.default} readOnly={readOnly}/>
                    <Button
                        href={`/${task.workspace?.username}/task/${tag}`}
                        className={cn(styles.button, isArchived ? styles.archivedButton : null)}
                        onClick={onLinkClick}
                    >
                        {/* <div className={styles.leftInfoContainer}><TeamTagCell task={task} /></div> */}
                        <div className={cn(styles.title, isArchived ? styles.archivedTitle : null)}>{task.title}</div>
                    </Button>
                </div>
                <div className={styles.taskInfoContainer}>
                    {customFieldValuesAreShown && <TaskCustomFieldValueChips task={task}/>}
                    {task.topic && <TopicInfo topic={task.topic}/>}
                </div>
                <div className={styles.actionContainer}>
                    <AssigneeCell task={task} readOnly={readOnly} buttonVariant={ButtonVariants.default}/>
                    <TeamTagCell task={task}/>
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
                    {additionalActionsBeforeMenuButton}
                </div>
            </div>
        </div>
    ) : null;
};

export default TaskRow;
