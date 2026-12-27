import type {TaskBoardDto, TaskDto, ProjectDto, WorkspaceDto} from "@/be/jinear-core";
import {useInitializeTaskBoardEntryMutation} from "@/api/taskBoardEntryApi";
import {
    useUpdateColorMutation,
    useUpdateDueDateMutation,
    useUpdateStateMutation,
    useUpdateTitleMutation
} from "@/api/taskBoardApi";
import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import Line from "@/components/line/Line";
import {useCurrentAccountsProjectRoleIsAdmin} from "@/hooks/useCurrentAccountsProjectRole";
import {useDebouncedEffect} from "@/hooks/useDebouncedEffect";
import useTranslation from "@/locals/useTranslation";
import {
    closeBasicTextInputModal,
    closeDatePickerModal,
    closeSearchTaskModal,
    popBasicTextInputModal,
    popDatePickerModal,
    popSearchTaskModal
} from "@/slice/modalSlice";
import {useAppDispatch} from "@/store";
import getCssVariable from "@/util/cssHelper";
import cn from "classnames";
import {differenceInDays, format, isToday, startOfToday} from "date-fns";
import React, {type ChangeEvent, useRef, useState} from "react";
import {IoLockClosed, IoLockClosedOutline} from "react-icons/io5";
import {LuCalendarClock, LuPencil, LuSearch, LuSquarePen} from "react-icons/lu";
import styles from "./TaskBoardHeader.module.scss";

interface TaskBoardHeaderProps {
    taskBoard: TaskBoardDto;
    project: ProjectDto;
    workspace: WorkspaceDto;
    hoverActionClassName: string;
    onCreateTaskClick: () => void;
}

const COLOR_UPDATE_DELAY_MILLIS = 500;

const TaskBoardHeader: React.FC<TaskBoardHeaderProps> = ({
                                                             taskBoard,
                                                             project,
                                                             workspace,
                                                             hoverActionClassName,
                                                             onCreateTaskClick
                                                         }) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const colorInputRef = useRef<HTMLInputElement>(null);
    const [chosenColor, setChosenColor] = useState<string>();

    const taskBoardId = taskBoard.taskBoardId;
    const boardIsOpen = taskBoard.state == "OPEN";
    const boardColor = chosenColor ?? taskBoard.color;
    const dueDate = taskBoard.dueDate ? new Date(taskBoard.dueDate) : null;
    const isProjectAdmin = useCurrentAccountsProjectRoleIsAdmin({workspaceId: workspace.workspaceId, projectId: project.projectId});
    const canChangeColor = boardIsOpen && isProjectAdmin;

    const [initializeTaskBoardEntry, {isLoading: isInitializeLoading}] = useInitializeTaskBoardEntryMutation();
    const [updateState, {isLoading: isUpdateStateLoading}] = useUpdateStateMutation();
    const [updateDueDate, {isLoading: isUpdateDueDateLoading}] = useUpdateDueDateMutation();
    const [updateTitle, {isLoading: isUpdateTitleLoading}] = useUpdateTitleMutation();
    const [updateColor] = useUpdateColorMutation();

    useDebouncedEffect(() => {
        if (chosenColor != null && chosenColor != taskBoard.color) {
            updateColor({taskBoardId, color: chosenColor});
        }
    }, [chosenColor], COLOR_UPDATE_DELAY_MILLIS);

    const addExistingTaskToBoard = (selectedTask: TaskDto) => {
        dispatch(closeSearchTaskModal());
        initializeTaskBoardEntry({taskBoardId, taskId: selectedTask.taskId});
    };

    const openSearchTaskModal = () => {
        dispatch(popSearchTaskModal({
            visible: true,
            workspaceId: workspace.workspaceId,
            projectIds: [project.projectId],
            onSelect: addExistingTaskToBoard
        }));
    };

    const toggleBoardState = () => {
        updateState({taskBoardId, state: boardIsOpen ? "CLOSED" : "OPEN"});
    };

    const changeDueDate = (nextDueDate: Date | null) => {
        dispatch(closeDatePickerModal());
        updateDueDate({taskBoardId, dueDate: nextDueDate});
    };

    const changeTitle = (nextTitle: string) => {
        dispatch(closeBasicTextInputModal());
        updateTitle({taskBoardId, title: nextTitle});
    };

    const popDueDatePicker = () => {
        dispatch(popDatePickerModal({visible: true, initialDate: dueDate, onDateChange: changeDueDate}));
    };

    const popTitleChangeModal = () => {
        dispatch(popBasicTextInputModal({
            visible: true,
            title: t("taskBoardChangeTitleModalTitle"),
            infoText: t("taskBoardChangeTitleModalInfoText"),
            initialText: taskBoard.title,
            onSubmit: changeTitle
        }));
    };

    const openColorPicker = () => {
        colorInputRef.current?.click();
    };

    const onColorInputChange = (event: ChangeEvent<HTMLInputElement>) => {
        setChosenColor(event.target.value.replace("#", ""));
    };

    const dueDateLabelOf = (date: Date) => {
        if (isToday(date)) {
            return t("taskBoardDueDateToday");
        }
        const daysLeft = differenceInDays(date, startOfToday());
        if (daysLeft == 1) {
            return t("taskBoardDeadlineTomorrow");
        }
        if (daysLeft > 0) {
            return t("taskBoardRemainingDaysLabelDateInDays").replace("${num}", `${daysLeft}`);
        }
        return t("taskBoardDueDatePast").replace("${num}", `${Math.abs(daysLeft)}`);
    };

    const renderLockButtonOrLockedIndicator = () => {
        if (isProjectAdmin) {
            return (
                <Button
                    heightVariant={ButtonHeight.short}
                    className={cn(styles.iconButton, boardIsOpen && !isUpdateStateLoading && hoverActionClassName)}
                    disabled={isUpdateStateLoading}
                    loading={isUpdateStateLoading}
                    onClick={toggleBoardState}
                    data-tooltip-right={t(`taskBoardLockButtonTooltip_${taskBoard.state}`)}
                    aria-label={t(`taskBoardLockButtonTooltip_${taskBoard.state}`)}
                >
                    {boardIsOpen ? <IoLockClosedOutline className={"icon"}/> : <IoLockClosed className={"icon"}/>}
                </Button>
            );
        }
        if (!boardIsOpen) {
            return (
                <span className={styles.lockedIndicator} data-tooltip-right={t("taskBoardIsClosed")}>
                    <IoLockClosed className={"icon"}/>
                </span>
            );
        }
        return null;
    };

    return (
        <div className={styles.container}>
            <div className={styles.titleRow}>
                <div className={styles.titleGroup}>
                    <div className={styles.colorPicker}>
                        <input
                            type={"color"}
                            ref={colorInputRef}
                            className={styles.colorInput}
                            value={boardColor ? `#${boardColor}` : getCssVariable("--c-primary-shade-1").trim()}
                            onChange={onColorInputChange}
                            disabled={!canChangeColor}
                            tabIndex={-1}
                            aria-hidden={true}
                        />
                        <Button
                            className={styles.colorButton}
                            disabled={!canChangeColor}
                            onClick={openColorPicker}
                            data-tooltip={t("taskBoardPickColorButtonTooltip")}
                            aria-label={t("taskBoardPickColorButtonTooltip")}
                        >
                            <span
                                className={cn(styles.colorDot, !boardColor && styles.emptyColorDot)}
                                style={boardColor ? {backgroundColor: `#${boardColor}`} : undefined}
                            />
                        </Button>
                    </div>
                    <h2 className={cn("line-clamp", styles.title, !boardIsOpen && styles.closedTitle)}>{taskBoard.title}</h2>
                    {boardIsOpen &&
                        <Button
                            heightVariant={ButtonHeight.short}
                            className={cn(styles.iconButton, !isUpdateTitleLoading && hoverActionClassName)}
                            disabled={isUpdateTitleLoading}
                            loading={isUpdateTitleLoading}
                            onClick={popTitleChangeModal}
                            data-tooltip={t("taskBoardChangeTitleModalTitle")}
                            aria-label={t("taskBoardChangeTitleModalTitle")}
                        >
                            <LuPencil className={"icon"}/>
                        </Button>}
                </div>
                <div className={styles.statusGroup}>
                    {renderLockButtonOrLockedIndicator()}
                    <Button
                        heightVariant={ButtonHeight.short}
                        className={styles.mutedButton}
                        disabled={!boardIsOpen || isUpdateDueDateLoading}
                        loading={isUpdateDueDateLoading}
                        onClick={popDueDatePicker}
                        data-tooltip-right={dueDate ? format(dueDate, t("dateFormat")) : undefined}
                    >
                        <LuCalendarClock className={"icon"}/>
                        {dueDate ? dueDateLabelOf(dueDate) : t("taskBoardAssignDueDate")}
                    </Button>
                </div>
            </div>
            {boardIsOpen &&
                <div className={styles.actionRow}>
                    <Button
                        heightVariant={ButtonHeight.short}
                        className={styles.mutedButton}
                        disabled={isInitializeLoading}
                        loading={isInitializeLoading}
                        onClick={openSearchTaskModal}
                    >
                        <LuSearch className={"icon"}/>
                        {t("taskBoardSearchTaskButtonTooltip")}
                    </Button>
                    <Button
                        variant={ButtonVariants.filled}
                        heightVariant={ButtonHeight.short}
                        className={styles.actionButton}
                        onClick={onCreateTaskClick}
                    >
                        <LuSquarePen className={"icon"}/>
                        {t("taskBoardCreateTaskButtonTooltip")}
                    </Button>
                </div>}
            <Line/>
        </div>
    );
};

export default TaskBoardHeader;
