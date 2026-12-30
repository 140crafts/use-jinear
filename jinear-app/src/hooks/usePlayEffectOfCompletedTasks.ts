import {useThemeSettings} from "@/components/themeProvider/ThemeProvider";
import type {ProjectWorkflowStateGroup, TaskDto} from "@/model/be/jinear-core";

const usePlayEffectOfCompletedTasks = () => {
    const {preferences, playTaskCompletedEffect} = useThemeSettings();

    return (tasksBeforeStatusChange: TaskDto[], newStateGroup?: ProjectWorkflowStateGroup) => {
        const newlyCompletedTasks = newStateGroup == "COMPLETED" ?
            tasksBeforeStatusChange.filter(({workflowStatus}) => workflowStatus.workflowStateGroup != "COMPLETED") :
            [];
        if (newlyCompletedTasks.length > 0) {
            playTaskCompletedEffect(
                preferences.taskCompletedEffect,
                newlyCompletedTasks.length == 1 ? newlyCompletedTasks[0].title : undefined
            );
        }
    };
};

export default usePlayEffectOfCompletedTasks;
