import TaskCreatedToast from "@/components/taskCreatedToast/TaskCreatedToast";
import {useDuplicateTaskMutation} from "@/store/api/taskApi";
import toast from "react-hot-toast";

export const useDuplicateTask = () => {
    const [duplicateTask, {isLoading: isDuplicateTaskLoading}] = useDuplicateTaskMutation();

    const duplicateTaskAndShowToast = async (taskId: string) => {
        const {data: duplicateTaskResponse} = await duplicateTask({taskId});
        if (!duplicateTaskResponse) {
            return;
        }
        const {project, projectTagNo, workspace} = duplicateTaskResponse.data;
        const taskTag = `${project?.tag}-${projectTagNo}`;
        toast(() => <TaskCreatedToast projectTaskNo={taskTag} taskLink={`${workspace?.username}/task/${taskTag}`}/>);
    };

    return {duplicateTaskAndShowToast, isDuplicateTaskLoading};
};
