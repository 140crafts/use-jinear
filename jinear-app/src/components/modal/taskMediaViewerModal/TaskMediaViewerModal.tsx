import BaseModal from "@/components/modal/baseModal/BaseModal";
import {
    closeTaskMediaViewerModal,
    selectTaskMediaViewerModalMediaId,
    selectTaskMediaViewerModalTaskId,
    selectTaskMediaViewerModalVisible
} from "@/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import React, {useCallback, useEffect} from "react";
import {useLocation} from "react-router-dom";
import TaskMediaViewer from "./taskMediaViewer/TaskMediaViewer";
import styles from "./TaskMediaViewerModal.module.scss";

const TaskMediaViewerModal: React.FC = () => {
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectTaskMediaViewerModalVisible);
    const taskId = useTypedSelector(selectTaskMediaViewerModalTaskId);
    const initialMediaId = useTypedSelector(selectTaskMediaViewerModalMediaId);
    const {pathname: currentPathname} = useLocation();

    const close = useCallback(() => {
        dispatch(closeTaskMediaViewerModal());
    }, [dispatch]);

    useEffect(() => {
        close();
    }, [currentPathname, close]);

    return (
        <BaseModal
            visible={visible}
            width="fullscreen"
            requestClose={close}
            contentClassName={styles.content}
            contentContainerClass={styles.container}
            closepadClassName={styles.backdrop}
        >
            {visible && taskId && initialMediaId &&
                <TaskMediaViewer taskId={taskId} initialMediaId={initialMediaId} close={close}/>}
        </BaseModal>
    );
};

export default TaskMediaViewerModal;
