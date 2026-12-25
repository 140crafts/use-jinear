import type {TaskDto, ProjectMemberDto} from "@/model/be/jinear-core";
import {useRetrieveProjectMembersQuery} from "@/store/api/projectMemberApi";
import {useUpdateTaskCollaboratorsMutation} from "@/store/api/taskUpdateApi";
import {popProjectMemberPickerModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";

export const useTaskCollaboratorPicker = (task?: TaskDto | null) => {
    const dispatch = useAppDispatch();
    const [updateTaskCollaborators, {isLoading}] = useUpdateTaskCollaboratorsMutation();

    const collaborators = task?.taskCollaborators ?? [];
    const {data: projectMemberListResponse} = useRetrieveProjectMembersQuery(
        {projectId: task?.projectId ?? ""},
        {skip: task?.projectId == null}
    );
    const selectedProjectMembers = projectMemberListResponse?.data.content.filter(
        (projectMemberDto) => collaborators.findIndex((collaborator) => collaborator.accountId == projectMemberDto.accountId) != -1
    );

    const popCollaboratorPicker = () => {
        if (!task) {
            return;
        }
        const onPick = (pickedList: ProjectMemberDto[]) => {
            updateTaskCollaborators({
                taskId: task.taskId,
                body: {collaboratorIds: pickedList.map((projectMemberDto) => projectMemberDto.accountId)}
            });
        };
        dispatch(
            popProjectMemberPickerModal({
                visible: true,
                multiple: true,
                projectId: task.projectId,
                initialSelectionOnMultiple: selectedProjectMembers,
                onPick
            })
        );
    };

    return {popCollaboratorPicker, isLoading, isReady: projectMemberListResponse != null};
};
