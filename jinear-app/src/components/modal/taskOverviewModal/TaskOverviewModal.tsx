import TaskDetail from "@/components/taskDetail/TaskDetail";
import useWindowSize from "@/hooks/useWindowSize";
import {useRetrieveWithWorkspaceNameAndProjectTagNoQuery} from "@/store/api/taskApi";
import {
    closeTaskOverviewModal,
    selectTaskOverviewModalTask,
    selectTaskOverviewModalTaskTag,
    selectTaskOverviewModalVisible,
    selectTaskOverviewModalWorkspaceName,
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import React, {useEffect} from "react";
import {useLocation} from "react-router-dom";
import Modal from "../modal/Modal";
import styles from "./TaskOverviewModal.module.scss";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";

interface TaskOverviewModalProps {
}

const TaskOverviewModal: React.FC<TaskOverviewModalProps> = ({}) => {
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectTaskOverviewModalVisible);
    const {isMobile} = useWindowSize();
    const taskTag = useTypedSelector(selectTaskOverviewModalTaskTag);
    const workspaceName = useTypedSelector(selectTaskOverviewModalWorkspaceName);
    const task = useTypedSelector(selectTaskOverviewModalTask);
    const {pathname: currentPathname} = useLocation();

    useEffect(() => {
        dispatch(closeTaskOverviewModal());
    }, [currentPathname, dispatch]);

    const {
        currentData: taskResponse,
        isFetching: isTaskResponseFetching,
        fulfilledTimeStamp: taskFetchedAt,
    } = useRetrieveWithWorkspaceNameAndProjectTagNoQuery(
        {workspaceName: workspaceName || "", taskTag: taskTag || ""},
        {skip: workspaceName == null || taskTag == null}
    );

    const taskToView = taskResponse?.data ? taskResponse?.data : task;
    const taskToViewFetchedAt = taskResponse?.data ? taskFetchedAt : undefined;

    const close = () => {
        dispatch(closeTaskOverviewModal());
    };

    return (
        <Modal
            visible={visible}
            width={isMobile ? "fullscreen" : "xxlarge"}
            title={taskTag ? `[${taskTag}] ${taskToView?.title || ""}` : ""}
            hasTitleCloseButton={true}
            requestClose={close}
            bodyClass={styles.modalBody}
            contentContainerClass={styles.modal}
        >
            {isTaskResponseFetching && taskToView == null && (
                <div className={styles.loadingContainer}>
                    <CircularLoading size={21}/>
                </div>
            )}

            {taskToView && (
                <div className={styles.taskContentWrapper}>
                    {/* <TaskDetailHeader task={taskResponse.data} /> */}
                    <TaskDetail task={taskToView} taskFetchedAt={taskToViewFetchedAt} withGoToTaskButton={true} onGoToTaskButtonClick={close}/>
                </div>
            )}
        </Modal>
    );
};

export default TaskOverviewModal;
