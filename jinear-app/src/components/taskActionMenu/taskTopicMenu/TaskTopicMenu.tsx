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
import {useUpdateTaskOptimistically} from "@/hooks/useUpdateTaskOptimistically";
import styles from "./TaskTopicMenu.module.css";
import {useWorkspaceAndProjectOfTask} from "./useWorkspaceAndProjectOfTask";

const TaskTopicMenu: React.FC<TaskActionMenuProps> = ({task, anchor, onClose}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const updateTaskOptimistically = useUpdateTaskOptimistically(task);
    const [searchInput, setSearchInput] = useState("");
    const [searchedNameOrTag, setSearchedNameOrTag] = useState("");
    const [updateTaskTopic] = useUpdateTaskTopicMutation();
    const [removeTaskTopic] = useRemoveTaskTopicMutation();
    const {workspace, project} = useWorkspaceAndProjectOfTask(task);
    const {currentData: topicsResponse} = useSearchProjectTopicsQuery({projectId: task.projectId, nameOrTag: searchedNameOrTag});
    const topics = topicsResponse?.data;

    useDebouncedEffect(() => setSearchedNameOrTag(searchInput.trim()), [searchInput], 300);

    const changeTopic = (topic: TopicDto) => {
        if (topic.topicId != task.topicId) {
            updateTaskOptimistically(
                {topicId: topic.topicId, topic},
                () => updateTaskTopic({taskId: task.taskId, topicId: topic.topicId})
            );
        }
    };

    const removeTopic = () => {
        if (task.topicId) {
            updateTaskOptimistically(
                {topicId: undefined, topic: null},
                () => removeTaskTopic({taskId: task.taskId})
            );
        }
    };

    const popNewTopicModalForTask = () => {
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
                    isCurrent={!task.topicId}
                    endIcon={!task.topicId && <LuCheck/>}
                    onSelect={removeTopic}
                />
            )}
            {!topics && <DropdownMenuMessage><CircularLoading size={14}/></DropdownMenuMessage>}
            {topics?.map((topic) => (
                <DropdownMenuItem
                    key={topic.topicId}
                    icon={<span className={styles.color} style={{backgroundColor: `#${topic.color}`}}/>}
                    label={topic.name}
                    isCurrent={topic.topicId == task.topicId}
                    endIcon={topic.topicId == task.topicId && <LuCheck/>}
                    onSelect={() => changeTopic(topic)}
                />
            ))}
            {topics?.length == 0 && <DropdownMenuMessage>{t("topicPickerModalEmptyState")}</DropdownMenuMessage>}
            <DropdownMenuSeparator/>
            <DropdownMenuItem
                icon={<LuPlus/>}
                label={t("newTaskModalNewTopicButton")}
                disabled={!workspace || !project}
                shortcut="pickerNew"
                onSelect={popNewTopicModalForTask}
            />
        </DropdownMenuPanel>
    );
};

export default TaskTopicMenu;
