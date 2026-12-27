import CircularLoading from "@/components/circularLoading/CircularLoading";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuMessage from "@/components/dropdownMenu/DropdownMenuMessage";
import DropdownMenuPanel from "@/components/dropdownMenu/DropdownMenuPanel";
import DropdownMenuSearchInput from "@/components/dropdownMenu/DropdownMenuSearchInput";
import DropdownMenuSeparator from "@/components/dropdownMenu/DropdownMenuSeparator";
import {useDebouncedEffect} from "@/hooks/useDebouncedEffect";
import useTranslation from "@/locales/useTranslation";
import type {TopicDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {useRemoveTaskTopicMutation, useUpdateTaskTopicMutation} from "@/store/api/taskTopicApi";
import {useSearchProjectTopicsQuery} from "@/store/api/topicListingApi";
import {popNewTopicModal} from "@/store/slice/modalSlice";
import React, {useState} from "react";
import {LuCheck, LuCircleSlash, LuPlus} from "react-icons/lu";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import {useUpdateTasksOptimistically} from "@/hooks/useUpdateTaskOptimistically";
import styles from "./TaskTopicMenu.module.css";
import {useWorkspaceAndProjectOfTask} from "./useWorkspaceAndProjectOfTask";

const TaskTopicMenu: React.FC<TaskActionMenuProps> = ({tasks, anchor, onClose}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const updateTasksOptimistically = useUpdateTasksOptimistically();
    const [searchInput, setSearchInput] = useState("");
    const [searchedNameOrTag, setSearchedNameOrTag] = useState("");
    const [updateTaskTopic] = useUpdateTaskTopicMutation();
    const [removeTaskTopic] = useRemoveTaskTopicMutation();
    const {workspace, project} = useWorkspaceAndProjectOfTask(tasks[0]);
    const {currentData: topicsResponse} = useSearchProjectTopicsQuery({projectId: tasks[0].projectId, nameOrTag: searchedNameOrTag});
    const topics = topicsResponse?.data;
    const noTaskHasTopic = tasks.every((task) => !task.topicId);

    useDebouncedEffect(() => setSearchedNameOrTag(searchInput.trim()), [searchInput], 300);

    const changeTopic = (topic: TopicDto) => {
        updateTasksOptimistically(
            tasks.filter((task) => task.topicId != topic.topicId),
            () => ({topicId: topic.topicId, topic}),
            ({taskId}, anotherTaskUpdateFollows) => updateTaskTopic({taskId, topicId: topic.topicId, anotherTaskUpdateFollows})
        );
    };

    const removeTopic = () => {
        updateTasksOptimistically(
            tasks.filter((task) => task.topicId),
            () => ({topicId: undefined, topic: null}),
            ({taskId}, anotherTaskUpdateFollows) => removeTaskTopic({taskId, anotherTaskUpdateFollows})
        );
    };

    const popNewTopicModalForTasks = () => {
        dispatch(popNewTopicModal({
            visible: true,
            workspace,
            project,
            initialName: searchInput.trim(),
            onTopicInitialized: changeTopic
        }));
    };

    return (
        <DropdownMenuPanel label={t("topicPickerModalTaskTopicTitle")} anchor={anchor} onClose={onClose}>
            <DropdownMenuSearchInput
                placeholder={t("topicPickerModalFilterPlaceholder")}
                value={searchInput}
                onChange={setSearchInput}
            />
            {!searchedNameOrTag && (
                <DropdownMenuItem
                    icon={<LuCircleSlash/>}
                    label={t("topicPickerModalNoTopic")}
                    isCurrent={noTaskHasTopic}
                    endIcon={noTaskHasTopic && <LuCheck/>}
                    onSelect={removeTopic}
                />
            )}
            {!topics && <DropdownMenuMessage><CircularLoading size={14}/></DropdownMenuMessage>}
            {topics?.map((topic) => {
                const isTopicOfEveryTask = tasks.every((task) => task.topicId == topic.topicId);
                return (
                    <DropdownMenuItem
                        key={topic.topicId}
                        icon={<span className={styles.color} style={{backgroundColor: `#${topic.color}`}}/>}
                        label={topic.name}
                        isCurrent={isTopicOfEveryTask}
                        endIcon={isTopicOfEveryTask && <LuCheck/>}
                        onSelect={() => changeTopic(topic)}
                    />
                );
            })}
            {topics?.length == 0 && <DropdownMenuMessage>{t("topicPickerModalEmptyState")}</DropdownMenuMessage>}
            <DropdownMenuSeparator/>
            <DropdownMenuItem
                icon={<LuPlus/>}
                label={t("newTaskModalNewTopicButton")}
                disabled={!workspace || !project}
                shortcut="pickerNew"
                onSelect={popNewTopicModalForTasks}
            />
        </DropdownMenuPanel>
    );
};

export default TaskTopicMenu;
