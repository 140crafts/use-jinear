import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import TaskCreatedToast from "@/components/taskCreatedToast/TaskCreatedToast";
import type {IRelatedFeedItemData} from "@/model/app/store/modal/modalState";
import type {TaskBoardDto, TaskInitializeRequest, ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import {useInitializeTaskMutation} from "@/store/api/taskApi";
import {useAppDispatch} from "@/store";
import {rememberLastSelectedProject} from "@/store/slice/displayPreferenceSlice";
import Logger from "@/util/logger";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React, {useEffect, useRef, useState} from "react";
import {type SubmitHandler, useForm} from "react-hook-form";
import toast from "react-hot-toast";
import {IoInformationCircleOutline} from "react-icons/io5";
import WorkspaceAndProjectInfo from "../common/workspaceAndProjectInfo/WorkspaceAndProjectInfo";
import styles from "./NewTaskForm.module.scss";
import BoardPickerButton, {type IBoardPickerButtonRef} from "./boardPickerButton/BoardPickerButton";
import CollaboratorPickerButton, {type ICollaboratorPickerButtonRef} from "./collaboratorPickerButton/CollaboratorPickerButton";
import DatePickerButton from "./datePickerButton/DatePickerButton";
import NewTaskCustomFieldsSection from "./newTaskCustomFieldsSection/NewTaskCustomFieldsSection";
import {useNewTaskCustomFieldValues} from "./newTaskCustomFieldsSection/useNewTaskCustomFieldValues";
import RelatedFeedItemButton from "./relatedFeedItemButton/RelatedFeedItemButton";
import ReminderPickerButton from "./reminderPickerButton/ReminderPickerButton";
import ProjectMemberPickerButton, {type IProjectMemberPickerButtonRef} from "./projectMemberPickerButton/ProjectMemberPickerButton";
import TitleInput from "./titleInput/TitleInput";
import TopicPickerButton, {type ITopicPickerButtonRef} from "./topicPickerButton/TopicPickerButton";
import Shortcut from "@/components/keyboardShortcuts/shortcut/Shortcut";
import {withoutRemindersOnMissingDates} from "@/util/taskReminderDraftUtils";

interface NewTaskFormProps {
    workspace: WorkspaceDto;
    initialProject: ProjectDto;
    subTaskOf?: string;
    subTaskOfLabel?: string;
    initialAssignedDate?: Date;
    initialAssignedDateIsPrecise?: boolean;
    initialDueDate?: Date;
    initialDueDateIsPrecise?: boolean;
    initialRelatedFeedItemData?: IRelatedFeedItemData;
    initialBoard?: TaskBoardDto;
    onClose: () => void;
    className?: string;
    footerContainerClass?: string;
}

const logger = Logger("NewTaskForm");

const NewTaskForm: React.FC<NewTaskFormProps> = ({
                                                     workspace,
                                                     initialProject,
                                                     subTaskOf,
                                                     subTaskOfLabel,
                                                     initialAssignedDate,
                                                     initialAssignedDateIsPrecise,
                                                     initialDueDate,
                                                     initialDueDateIsPrecise,
                                                     initialRelatedFeedItemData,
                                                     initialBoard,
                                                     onClose,
                                                     className,
                                                     footerContainerClass
                                                 }) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {
        register,
        handleSubmit,
        setFocus,
        setValue,
        getValues,
        watch,
        reset,
        formState: {errors}
    } = useForm<TaskInitializeRequest>();
    const [selectedProject, setSelectedProject] = useState<ProjectDto>(initialProject);
    const newTaskCustomFieldValues = useNewTaskCustomFieldValues(selectedProject.projectId);
    const workspaceId = workspace.workspaceId;
    const assignedDate = watch("assignedDate");
    const dueDate = watch("dueDate");
    const hasPreciseAssignedDate = String(watch("hasPreciseAssignedDate")) == "true";
    const hasPreciseDueDate = String(watch("hasPreciseDueDate")) == "true";
    const feedId = watch("feedId");
    const feedItemId = watch("feedItemId");

    const topicPickerButtonRef = useRef<ITopicPickerButtonRef>(null);
    const projectMemberPickerButtonRef = useRef<IProjectMemberPickerButtonRef>(null);
    const boardPickerButtonRef = useRef<IBoardPickerButtonRef>(null);
    const collaboratorPickerButtonRef = useRef<ICollaboratorPickerButtonRef>(null);

    const [
        initializeTask,
        {data: initializeTaskResponse, isLoading: isInitializeTaskLoading, isSuccess: isInitializeTaskSuccess}
    ] = useInitializeTaskMutation();

    useEffect(() => {
        reset?.();
        setTimeout(() => {
            setFocus("title");
            setValue("topicId", "no-topic");
            setValue("assignedTo", "no-assignee");
            setValue("projectId", selectedProject.projectId);
            setValue("boardId", initialBoard?.taskBoardId ? initialBoard?.taskBoardId : "no-board");
            setValue("feedId", initialRelatedFeedItemData ? initialRelatedFeedItemData.feedId : undefined);
            setValue("feedItemId", initialRelatedFeedItemData ? initialRelatedFeedItemData.feedItemId : undefined);
        }, 200);
    }, []);

    useEffect(() => {
        setSelectedProject(initialProject);
    }, [initialProject]);

    useEffect(() => {
        if (selectedProject) {
            setValue("projectId", selectedProject.projectId);
            setValue("topicId", "no-topic");
            setValue("assignedTo", "no-assignee");
            setValue("boardId", "no-board");
            topicPickerButtonRef?.current && topicPickerButtonRef?.current.reset?.();
            projectMemberPickerButtonRef?.current && projectMemberPickerButtonRef?.current.reset?.();
            boardPickerButtonRef?.current && boardPickerButtonRef?.current.reset?.();
            collaboratorPickerButtonRef?.current && collaboratorPickerButtonRef?.current.reset?.();
        }
    }, [selectedProject, setValue]);

    useEffect(() => {
        if (isInitializeTaskSuccess && initializeTaskResponse) {
            logger.log({NewTaskForm: initializeTaskResponse});
            dispatch(rememberLastSelectedProject({
                workspaceId: initializeTaskResponse.data.workspaceId,
                projectId: initializeTaskResponse.data.projectId
            }));
            if (initializeTaskResponse.data.workspace && initializeTaskResponse.data.project) {
                const projectTag = initializeTaskResponse.data.project?.tag;
                const projectTagNo = initializeTaskResponse.data.projectTagNo;
                const tag = `${projectTag}-${projectTagNo}`;
                const workspaceUsername = initializeTaskResponse.data.workspace?.username;
                const taskLink = `${workspaceUsername}/task/${tag}`;
                toast((t) => <TaskCreatedToast projectTaskNo={tag} taskLink={taskLink}/>);
            } else {
                toast(t("genericSuccess"));
            }
            reset?.();
            onClose?.();
        }
    }, [isInitializeTaskSuccess, initializeTaskResponse]);

    useEffect(() => {
        logger.log({titleErrorMessage: errors.title?.message});
        if (errors.title?.message) {
            toast(errors.title.message, {
                position: window.innerWidth < 768 ? "top-center" : "bottom-center",
                duration: 6000
            });
        }
    }, [errors.title]);

    const submit: SubmitHandler<TaskInitializeRequest> = (data) => {
        if (data.assignedTo == "no-assignee") {
            data.assignedTo = undefined;
        }
        if (data.topicId == "no-topic") {
            data.topicId = undefined;
        }
        if (data.boardId == "no-board") {
            data.boardId = undefined;
        }
        // @ts-ignore
        if (data.assignedDate == "no-date") {
            data.assignedDate = undefined;
        }
        data.reminder = withoutRemindersOnMissingDates(data.reminder, data.assignedDate, data.dueDate) ?? undefined;
        console.log({NewTaskForm: data});
        if (isInitializeTaskLoading) {
            return;
        }
        const requiredCustomFieldsWithoutValue = newTaskCustomFieldValues.requiredFieldsWithoutValue;
        if (requiredCustomFieldsWithoutValue.length != 0) {
            const namesOfRequiredCustomFieldsWithoutValue = requiredCustomFieldsWithoutValue
                .map((taskCustomField) => taskCustomField.name)
                .join(", ");
            toast(t("newTaskFormRequiredCustomFieldsMissing").replace("${fieldNames}", namesOfRequiredCustomFieldsWithoutValue));
            return;
        }
        const customFieldValues = newTaskCustomFieldValues.valueRequestsOfFilledFields();
        data.customFieldValues = customFieldValues.length == 0 ? undefined : customFieldValues;
        initializeTask(data);
    };

    return (
        <form
            autoComplete="off"
            id={"new-task-form"}
            className={cn(styles.form, className)}
            onSubmit={handleSubmit(submit)}
            action="#"
        >
            <div className={styles.formContent}>

                <div className={styles.workspaceAndProjectInfoContainer}>
                    <Shortcut id="taskProject">
                        <WorkspaceAndProjectInfo
                            readOnly={subTaskOf != null}
                            workspace={workspace}
                            project={selectedProject}
                            onProjectChange={setSelectedProject}
                            buttonContainerClassName={styles.workspaceAndProjectInfoButtonContainer}
                            heightVariant={ButtonHeight.short}
                        />
                    </Shortcut>
                </div>

                <input type="hidden" value={workspaceId} {...register("workspaceId")} />
                <input type="hidden" value={selectedProject?.projectId} {...register("projectId")} />
                {subTaskOf && <input type="hidden" value={subTaskOf} {...register("subTaskOf")} />}

                {subTaskOfLabel && (
                    <>
                        <div className={styles.subtaskInfo}>
                            <IoInformationCircleOutline/>
                            <div
                                dangerouslySetInnerHTML={{__html: t("newTaskFormSubtaskOfLabel").replace("${subtaskOfLabel}", subTaskOfLabel)}}
                            />
                        </div>
                        <div className="spacer-h-2"/>
                    </>
                )}

                {initialRelatedFeedItemData && feedId && feedItemId && (
                    <div className={styles.relatedFeedItemInfo}>
                        <RelatedFeedItemButton
                            initialRelatedFeedItemData={initialRelatedFeedItemData}
                            register={register}
                            setValue={setValue}
                        />
                    </div>
                )}

                <TitleInput labelClass={styles.label} register={register}/>

                <div className="flex-1"/>

                <div className={styles.actionBar}>
                    <Shortcut id="taskTopic">
                        <TopicPickerButton
                            register={register}
                            setValue={setValue}
                            workspace={workspace}
                            project={selectedProject}
                            ref={topicPickerButtonRef}
                        />
                    </Shortcut>
                    <Shortcut id="taskAssignee">
                        <ProjectMemberPickerButton
                            register={register}
                            setValue={setValue}
                            projectId={selectedProject.projectId}
                            ref={projectMemberPickerButtonRef}
                        />
                    </Shortcut>
                    <Shortcut id="taskCollaborators">
                        <CollaboratorPickerButton
                            setValue={setValue}
                            projectId={selectedProject.projectId}
                            ref={collaboratorPickerButtonRef}
                        />
                    </Shortcut>
                    <Shortcut id="taskBoard">
                        <BoardPickerButton
                            register={register}
                            setValue={setValue}
                            workspace={workspace}
                            project={selectedProject}
                            ref={boardPickerButtonRef}
                            initialBoard={initialBoard}
                        />
                    </Shortcut>
                    <Shortcut id="taskAssignedDate">
                        <DatePickerButton
                            register={register}
                            setValue={setValue}
                            fieldName="assignedDate"
                            isPreciseFieldName="hasPreciseAssignedDate"
                            initialDate={initialAssignedDate}
                            initialDateIsPrecise={initialAssignedDateIsPrecise}
                            dateSpanStart={assignedDate && dueDate ? new Date(assignedDate) : undefined}
                            dateSpanEnd={dueDate ? new Date(dueDate) : undefined}
                            disabledAfter={dueDate ? new Date(dueDate) : undefined}
                        />
                    </Shortcut>
                    <Shortcut id="taskDueDate">
                        <DatePickerButton
                            register={register}
                            setValue={setValue}
                            fieldName="dueDate"
                            isPreciseFieldName="hasPreciseDueDate"
                            initialDate={initialDueDate}
                            initialDateIsPrecise={initialDueDateIsPrecise}
                            dateSpanStart={assignedDate ? new Date(assignedDate) : undefined}
                            dateSpanEnd={dueDate ? new Date(dueDate) : undefined}
                            disabledBefore={assignedDate ? new Date(assignedDate) : undefined}
                        />
                    </Shortcut>
                    <Shortcut id="taskReminders">
                        <ReminderPickerButton
                            setValue={setValue}
                            assignedDate={assignedDate}
                            hasPreciseAssignedDate={hasPreciseAssignedDate}
                            dueDate={dueDate}
                            hasPreciseDueDate={hasPreciseDueDate}
                        />
                    </Shortcut>
                </div>

                <NewTaskCustomFieldsSection
                    projectIdOfTask={selectedProject.projectId}
                    newTaskCustomFieldValues={newTaskCustomFieldValues}
                />

                {/* <DescriptionInput labelClass={styles.label} inputClass={styles.textAreaInput} register={register} setValue={setValue} /> */}
            </div>

            <div className={cn(styles.footerContainer, footerContainerClass)}>
                <div className="flex-1"/>
                <div className={styles.footerActionButtonContainer}>
                    <Button
                        disabled={isInitializeTaskLoading}
                        onClick={onClose}
                        dismiss
                        className={styles.footerButton}
                        heightVariant={ButtonHeight.short}
                    >
                        {t("newTaskModalCancel")}
                    </Button>
                    <Button
                        type="submit"
                        shortcut="taskCreate"
                        disabled={isInitializeTaskLoading}
                        loading={isInitializeTaskLoading}
                        className={styles.footerButton}
                        variant={ButtonVariants.brandColor}
                        heightVariant={ButtonHeight.short}
                        progessClassname={styles.loadingButton}
                    >
                        {t("newTaskModalCreate")}
                    </Button>
                </div>
            </div>
        </form>
    );
};

export default NewTaskForm;
