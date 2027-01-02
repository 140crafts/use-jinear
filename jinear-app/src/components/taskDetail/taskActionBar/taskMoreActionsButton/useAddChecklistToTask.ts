import useTranslation from "@/locales/useTranslation";
import type {TaskDto} from "@/model/be/jinear-core";
import {useInitializeChecklistMutation} from "@/store/api/taskChecklistApi";

export const useAddChecklistToTask = (task: TaskDto) => {
    const {t} = useTranslation();
    const [initializeChecklist, {isLoading: isAddChecklistLoading}] = useInitializeChecklistMutation();

    const addChecklist = () => {
        const checklistCount = task.checklists?.length ?? 0;
        const title = t("newChecklistDefaultTitle").replace("${no}", `${checklistCount + 1}`);
        initializeChecklist({taskId: task.taskId, title});
    };

    return {addChecklist, isAddChecklistLoading};
};
