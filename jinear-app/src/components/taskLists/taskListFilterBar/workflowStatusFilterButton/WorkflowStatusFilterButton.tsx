import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import type {ProjectWorkflowStatusDto} from "@/model/be/jinear-core";
import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import {popProjectWorkflowStatusPickerModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useProject} from "../context/TaskListFilterBarContext";
import styles from "./WorkflowStatusFilterButton.module.css";
import {LuCircleEllipsis} from "react-icons/lu";

interface WorkflowStatusFilterButtonProps {
}

const WorkflowStatusFilterButton: React.FC<WorkflowStatusFilterButtonProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const project = useProject();
    const setQueryState = useSetQueryState();
    const selectedWorkflowStatusIds = useQueryState<string[]>("workflowStatusIdList", queryStateArrayParser);
    const isEmpty = selectedWorkflowStatusIds == null || selectedWorkflowStatusIds.length == 0;

    const {data: projectWorkflowStatusListResponse} = useRetrieveAllFromProjectQuery(
        {projectId: project?.projectId || ""},
        {skip: project == null}
    );

    const notStartedStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.NOT_STARTED || [];
    const startedStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.STARTED || [];
    const completedStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.COMPLETED || [];
    const cancelledStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.CANCELLED || [];
    const backlogStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.BACKLOG || [];
    const activeStatuses = [...notStartedStatuses, ...startedStatuses];
    const undoneStatuses = [...backlogStatuses, ...notStartedStatuses, ...startedStatuses];
    const archivedStatuses = [...completedStatuses, ...cancelledStatuses];
    const allStatuses = [...notStartedStatuses, ...startedStatuses, ...completedStatuses, ...cancelledStatuses, ...backlogStatuses];

    const selectedWorkflowStatuses = allStatuses.filter(
        (tws) => selectedWorkflowStatusIds && selectedWorkflowStatusIds.indexOf(tws.projectWorkflowStatusId) != -1
    );

    const onPick = (pickedList: ProjectWorkflowStatusDto[]) => {
        const pickedIds = pickedList.map((tws) => tws.projectWorkflowStatusId);
        setQueryState("workflowStatusIdList", queryStateAnyToStringConverter(pickedIds));
    };

    const popPicker = () => {
        dispatch(
            popProjectWorkflowStatusPickerModal({
                visible: true,
                projectId: project?.projectId,
                multiple: true,
                initialSelectionOnMultiple: selectedWorkflowStatuses,
                onPick,
            })
        );
    };
    return (
        <Button
            heightVariant={ButtonHeight.short}
            variant={isEmpty ? ButtonVariants.default : ButtonVariants.filled2}
            onClick={popPicker}
        >
            {isEmpty ? (
                <div className={styles.singleItem}>
                    <LuCircleEllipsis/>
                    {t("taskFilterWorkflowStatusFilterButtonEmpty")}
                </div>
            ) : (
                <b>
                    {selectedWorkflowStatuses?.length == 1 ? (
                        <div className={styles.singleItem}>
                            <WorkflowStatusIcon workflowStatus={selectedWorkflowStatuses[0]}/>
                            {selectedWorkflowStatuses[0]?.name}
                        </div>
                    ) : (
                        t("taskFilterWorkflowStatusFilterButtonSelected")?.replace("${count}", `${selectedWorkflowStatuses?.length}`)
                    )}
                </b>
            )}
        </Button>
    );
};

export default WorkflowStatusFilterButton;
