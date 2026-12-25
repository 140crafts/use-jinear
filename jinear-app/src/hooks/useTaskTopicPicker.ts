import type {TaskDto, TopicDto} from "@/model/be/jinear-core";
import {useRemoveTaskTopicMutation, useUpdateTaskTopicMutation} from "@/store/api/taskTopicApi";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {selectCurrentAccountsWorkspace} from "@/store/slice/accountSlice";
import {changeLoadingModalVisibility, popTopicPickerModal} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";

export const useTaskTopicPicker = (task?: TaskDto | null) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [updateTaskTopic] = useUpdateTaskTopicMutation();
    const [removeTaskTopic] = useRemoveTaskTopicMutation();

    const accountsWorkspace = useTypedSelector(selectCurrentAccountsWorkspace(task?.workspaceId));
    const {data: projectsResponse} = useRetrieveWorkspaceProjectsQuery(task?.workspaceId ?? "", {
        skip: task == null || task.project != null,
    });
    const workspace = task?.workspace ?? accountsWorkspace;
    const project = task?.project ?? projectsResponse?.data.find((projectDto) => projectDto.projectId == task?.projectId);

    const hideLoading = () => {
        dispatch(changeLoadingModalVisibility({visible: false}));
    };

    const popTopicPicker = () => {
        if (!task || !workspace || !project) {
            return;
        }
        const onPick = (pickedList: TopicDto[]) => {
            const nextTopicId = pickedList[0]?.topicId;
            if (!nextTopicId || nextTopicId == task.topicId) {
                return;
            }
            dispatch(changeLoadingModalVisibility({visible: true}));
            updateTaskTopic({taskId: task.taskId, topicId: nextTopicId}).finally(hideLoading);
        };
        const onRemove = () => {
            dispatch(changeLoadingModalVisibility({visible: true}));
            removeTaskTopic({taskId: task.taskId}).finally(hideLoading);
        };
        dispatch(
            popTopicPickerModal({
                visible: true,
                multiple: false,
                workspace,
                project,
                currentTopicId: task.topicId,
                title: t("topicPickerModalTaskTopicTitle"),
                onPick,
                onRemove
            })
        );
    };

    return {popTopicPicker, isReady: workspace != null && project != null};
};
