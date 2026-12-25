import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import ViaClientLabel from "@/components/viaClientLabel/ViaClientLabel";
import {useToggle} from "@/hooks/useToggle";
import type {WorkspaceActivityDto} from "@/model/be/jinear-core";
import decideWorkspaceActivityIcon from "@/util/workspaceActivityIconMap";
import cn from "classnames";
import {differenceInDays, differenceInHours, differenceInMinutes, format} from "date-fns";
import useTranslation, {type StringKeys} from "@/locales/useTranslation";
import React, {useMemo} from "react";
import {IoCheckmarkCircleSharp, IoRadioButtonOff} from "react-icons/io5";
import styles from "./TaskActivity.module.scss";
import AssignedDateChangeDiffInfo from "./assignedDateChangeDiffInfo/AssignedDateChangeDiffInfo";
import AssigneeChangeDiffInfo from "./assigneeChangeDiffInfo/AssigneeChangeDiffInfo";
import BasicTextDiff from "./basicTextDiff/BasicTextDiff";
import CollaboratorsChangeDiffInfo from "./collaboratorsChangeDiffInfo/CollaboratorsChangeDiffInfo";
import DescDiffInfo from "./descDiffInfo/DescDiffInfo";
import DueDateChangeDiffInfo from "./dueDateChangeDiffInfo/DueDateChangeDiffInfo";
import TaskCustomFieldValueDiffInfo from "./taskCustomFieldValueDiffInfo/TaskCustomFieldValueDiffInfo";
import {fieldNameOfCustomFieldActivityOrNull} from "./taskCustomFieldValueDiffInfo/taskCustomFieldActivityState";
import TaskRelationChangedDiffInfo from "./taskRelationChangedDiffInfo/TaskRelationChangedDiffInfo";
import TitleDiffInfo from "./titleDiffInfo/TitleDiffInfo";
import TopicDiffInfo from "./topicDiffInfo/TopicDiffInfo";
import WorkflowStatusDiffInfo from "./workflowStatusDiffInfo/WorkflowStatusDiffInfo";

interface TaskActivityProps {
    activity: WorkspaceActivityDto;
}

const TASK_RELATED_ACTIONS_WITH_DIFF = [
    "TASK_CLOSED",
    "EDIT_TASK_TITLE",
    "EDIT_TASK_DESC",
    "TASK_UPDATE_TOPIC",
    "TASK_UPDATE_WORKFLOW_STATUS",
    "TASK_CHANGE_ASSIGNEE",
    "TASK_CHANGE_ASSIGNED_DATE",
    "TASK_CHANGE_DUE_DATE",
    "TASK_CHANGE_COLLABORATOR_LIST",
    "RELATION_INITIALIZED",
    "RELATION_REMOVED",
    "CHECKLIST_TITLE_CHANGED",
    "CHECKLIST_ITEM_CHECKED_STATUS_CHANGED",
    "CHECKLIST_ITEM_LABEL_CHANGED",
    "CHECKLIST_ITEM_REMOVED",
    "CHECKLIST_ITEM_INITIALIZED",
    "ATTACHMENT_ADDED",
    "ATTACHMENT_DELETED",
    "TASK_BOARD_ENTRY_INIT",
    "TASK_BOARD_ENTRY_REMOVED",
    "TASK_BOARD_ENTRY_ORDER_CHANGE",
    "TASK_PROJECT_ASSIGNMENT_UPDATE",
    "TASK_MILESTONE_ASSIGNMENT_UPDATE",
    "TASK_UPDATE_CUSTOM_FIELD"
];

const TaskActivity: React.FC<TaskActivityProps> = ({activity}) => {
    const {t} = useTranslation();
    const [diffVisible, toggleDiff] = useToggle();

    const Icon = useMemo(() => decideWorkspaceActivityIcon(activity.type), [activity.workspaceActivityId]);

    const createdDate = format(new Date(activity.createdDate), t("dateTimeFormat"));
    const dateDiff = useMemo(() => {
        const diffInDays = differenceInDays(new Date(), new Date(activity.createdDate));
        if (diffInDays != 0) {
            return t("dateDiffLabelDateInDays")?.replace("${num}", `${diffInDays}`);
        }
        const diffInHours = differenceInHours(new Date(), new Date(activity.createdDate));
        if (diffInHours != 0) {
            return t("dateDiffLabelDateInHours")?.replace("${num}", `${diffInHours}`);
        }
        const diffInMinutes = differenceInMinutes(new Date(), new Date(activity.createdDate));
        if (diffInMinutes != 0) {
            return t("dateDiffLabelDateInMinutes")?.replace("${num}", `${diffInMinutes}`);
        }
        return t("dateDiffLabelDateJustNow");
    }, [activity.createdDate]);

    const customFieldNameOrNull = activity.type == "TASK_UPDATE_CUSTOM_FIELD" ? fieldNameOfCustomFieldActivityOrNull(activity) : null;
    const activityInfoLabel = customFieldNameOrNull
        ? t("taskActivityCustomFieldChangedLabel").replace("${fieldName}", customFieldNameOrNull)
        : t(`taskWorkflowActivityInfoLabel_${activity.type}` as StringKeys) || "";
    const userName = activity?.performedByAccount?.username;

    return (
        <div className={styles.container}>
            <Button
                onClick={TASK_RELATED_ACTIONS_WITH_DIFF.indexOf(activity.type) != -1 ? toggleDiff : undefined}
                className={styles.contentContainer}
                data-tooltip-right={createdDate}
            >
                <Icon size={15} className={styles.icon}/>
                <span className={styles.infoText}>
                    <span className={styles.performerAndAction}>
                        <b className={styles.userName}>{`${userName}`}</b>
                        {activity.viaClientName && <>{" "}<ViaClientLabel clientName={activity.viaClientName}/></>}
                        {` ${activityInfoLabel}`}
                    </span>
                    <p className={styles.dateDiff}>{`(${dateDiff})`}</p>
                </span>
            </Button>

            <div
                // initial={true}
                className={cn(
                    styles.diffContainer,
                    diffVisible && styles.diffContainerVisible,
                    activity.type == "EDIT_TASK_DESC" && styles["diffContainer-fullWidth"]
                )}
            >
                {diffVisible && (
                    <>
                        {activity.type == "EDIT_TASK_TITLE" && <TitleDiffInfo activity={activity}/>}
                        {activity.type == "EDIT_TASK_DESC" && <DescDiffInfo activity={activity}/>}
                        {activity.type == "TASK_UPDATE_TOPIC" && <TopicDiffInfo activity={activity}/>}
                        {activity.type == "TASK_UPDATE_WORKFLOW_STATUS" &&
                            <WorkflowStatusDiffInfo activity={activity}/>}
                        {activity.type == "TASK_CHANGE_ASSIGNEE" && <AssigneeChangeDiffInfo activity={activity}/>}
                        {activity.type == "TASK_CHANGE_ASSIGNED_DATE" &&
                            <AssignedDateChangeDiffInfo activity={activity}/>}
                        {activity.type == "TASK_CHANGE_DUE_DATE" && <DueDateChangeDiffInfo activity={activity}/>}
                        {activity.type == "TASK_CHANGE_COLLABORATOR_LIST" &&
                            <CollaboratorsChangeDiffInfo activity={activity}/>}
                        {(activity.type == "RELATION_INITIALIZED" || activity.type == "RELATION_REMOVED") && (
                            <TaskRelationChangedDiffInfo activity={activity}/>
                        )}
                        {activity.type == "CHECKLIST_TITLE_CHANGED" && (
                            <BasicTextDiff oldState={activity.oldState || ""} newState={activity.newState || ""}/>
                        )}
                        {activity.type == "CHECKLIST_ITEM_CHECKED_STATUS_CHANGED" && (
                            <BasicTextDiff
                                oldState={
                                    activity.oldState == "true" ? (
                                        <div className={styles.diffStateCell}>
                                            <IoCheckmarkCircleSharp size={14}/> {t("taskActivityChecklistStateChecked")}
                                        </div>
                                    ) : (
                                        <div className={styles.diffStateCell}>
                                            <IoRadioButtonOff size={14}/> {t("taskActivityChecklistStateUnchecked")}
                                        </div>
                                    )
                                }
                                newState={
                                    activity.newState == "true" ? (
                                        <div className={styles.diffStateCell}>
                                            <IoCheckmarkCircleSharp size={14}/> {t("taskActivityChecklistStateChecked")}
                                        </div>
                                    ) : (
                                        <div className={styles.diffStateCell}>
                                            <IoRadioButtonOff size={14}/> {t("taskActivityChecklistStateUnchecked")}
                                        </div>
                                    )
                                }
                            />
                        )}
                        {activity.type == "CHECKLIST_ITEM_LABEL_CHANGED" && (
                            <BasicTextDiff oldState={activity.oldState || ""} newState={activity.newState || ""}/>
                        )}
                        {activity.type == "CHECKLIST_ITEM_REMOVED" && (
                            <BasicTextDiff
                                oldState={
                                    <div className={cn(styles.diffStateCell, styles.checklistItemRemovedDiffCell)}>
                                        {activity.relatedChecklistItem?.isChecked ? (
                                            <IoCheckmarkCircleSharp size={14}/>
                                        ) : (
                                            <IoRadioButtonOff size={14}/>
                                        )}
                                        {activity.relatedChecklistItem?.label}
                                    </div>
                                }
                            />
                        )}
                        {activity.type == "CHECKLIST_ITEM_INITIALIZED" && (
                            <BasicTextDiff
                                oldState={
                                    <div className={cn(styles.diffStateCell)}>
                                        {activity.relatedChecklistItem?.isChecked ? (
                                            <IoCheckmarkCircleSharp size={14}/>
                                        ) : (
                                            <IoRadioButtonOff size={14}/>
                                        )}
                                        {activity.relatedChecklistItem?.label}
                                    </div>
                                }
                            />
                        )}
                        {["ATTACHMENT_DELETED", "ATTACHMENT_ADDED"].indexOf(activity.type) != -1 && (
                            <BasicTextDiff oldState={activity.relatedTaskMedia?.originalName}/>
                        )}
                        {["TASK_BOARD_ENTRY_INIT", "TASK_BOARD_ENTRY_REMOVED", "TASK_BOARD_ENTRY_ORDER_CHANGE"].indexOf(activity.type) !=
                            -1 && (
                                <Button
                                    heightVariant={ButtonHeight.short}
                                    variant={ButtonVariants.filled}
                                    href={
                                        activity.workspaceDto && activity.teamDto
                                            ? `/${activity.workspaceDto?.username}/tasks/${activity.teamDto?.username}/task-boards/${activity.taskBoard?.taskBoardId}`
                                            : undefined
                                    }
                                >
                                    {activity.taskBoard?.title}
                                </Button>
                            )}
                        {activity.type == "TASK_PROJECT_ASSIGNMENT_UPDATE" && (
                            <BasicTextDiff oldState={activity.oldProject?.title || "-"}
                                           newState={activity.newProject?.title || "-"}/>
                        )}
                        {activity.type == "TASK_UPDATE_CUSTOM_FIELD" && <TaskCustomFieldValueDiffInfo activity={activity}/>}
                        {activity.type == "TASK_MILESTONE_ASSIGNMENT_UPDATE" && (
                            <BasicTextDiff oldState={activity.oldMilestoneDto?.title || "-"}
                                           newState={activity.newMilestoneDto?.title || "-"}/>
                        )}
                    </>
                )}
            </div>
        </div>
    );
};

export default TaskActivity;
