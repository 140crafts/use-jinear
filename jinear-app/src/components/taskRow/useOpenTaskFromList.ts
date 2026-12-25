import useWindowSize from "@/hooks/useWindowSize";
import type {TaskDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {popTaskOverviewModal} from "@/store/slice/modalSlice";
import type React from "react";
import {useNavigate} from "react-router-dom";

export const useOpenTaskFromList = (task: TaskDto) => {
    const dispatch = useAppDispatch();
    const navigate = useNavigate();
    const {isMobile} = useWindowSize();
    const taskTag = `${task.project?.tag}-${task.projectTagNo}`;
    const taskPath = `/${task.workspace?.username}/task/${taskTag}`;

    const openTaskOverviewModal = () => {
        dispatch(popTaskOverviewModal({taskTag, workspaceName: task.workspace?.username, task, visible: true}));
    };

    const openTaskPageOnMobileOrOverviewModal = () => {
        if (isMobile) {
            navigate(taskPath);
            return;
        }
        openTaskOverviewModal();
    };

    const openOverviewModalOnPlainDesktopClick = (event: React.MouseEvent<HTMLAnchorElement>) => {
        const browserOpensNewTabOrWindow = event.metaKey || event.ctrlKey || event.shiftKey;
        if (isMobile || browserOpensNewTabOrWindow) {
            return;
        }
        event.preventDefault();
        event.nativeEvent.stopImmediatePropagation();
        openTaskOverviewModal();
    };

    return {taskPath, openTaskPageOnMobileOrOverviewModal, openOverviewModalOnPlainDesktopClick};
};
