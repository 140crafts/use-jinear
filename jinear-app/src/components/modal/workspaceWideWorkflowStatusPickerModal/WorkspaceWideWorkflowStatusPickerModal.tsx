import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import type {ProjectWorkflowStatusDto} from "@/model/be/jinear-core";
import {useRetrieveMembershipsQuery} from "@/store/api/projectMemberApi";
import {
    closeWorkspaceWideWorkflowStatusPickerModal,
    selectWorkspaceWideWorkflowStatusPickerModalInitialSelectionIds,
    selectWorkspaceWideWorkflowStatusPickerModalOnPick,
    selectWorkspaceWideWorkflowStatusPickerModalOnlyForProjectIds,
    selectWorkspaceWideWorkflowStatusPickerModalVisible,
    selectWorkspaceWideWorkflowStatusPickerModalWorkspaceId
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React, {useCallback, useEffect, useMemo, useState} from "react";
import Modal from "../modal/Modal";
import styles from "./WorkspaceWideWorkflowStatusPickerModal.module.css";
import ProjectWorkflowStatusSection from "./projectWorkflowStatusSection/ProjectWorkflowStatusSection";

interface WorkspaceWideWorkflowStatusPickerModalProps {
}

const WorkspaceWideWorkflowStatusPickerModal: React.FC<WorkspaceWideWorkflowStatusPickerModalProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectWorkspaceWideWorkflowStatusPickerModalVisible);
    const workspaceId = useTypedSelector(selectWorkspaceWideWorkflowStatusPickerModalWorkspaceId);
    const onlyForProjectIds = useTypedSelector(selectWorkspaceWideWorkflowStatusPickerModalOnlyForProjectIds);
    const initialSelectionIds = useTypedSelector(selectWorkspaceWideWorkflowStatusPickerModalInitialSelectionIds);
    const onPick = useTypedSelector(selectWorkspaceWideWorkflowStatusPickerModalOnPick);

    const [selectedIds, setSelectedIds] = useState<string[]>([]);
    // Filled as each project section loads, so confirming can answer with dtos, not ids.
    const [loadedStatuses, setLoadedStatuses] = useState<Record<string, ProjectWorkflowStatusDto>>({});

    const {currentData: membershipsResponse, isFetching} = useRetrieveMembershipsQuery(
        {workspaceId: workspaceId || ""},
        {
            skip: workspaceId == null
        }
    );

    // An empty or omitted onlyForProjectIds means every project the account belongs to.
    const projects = useMemo(() => {
        const activeProjects = membershipsResponse?.data
            ?.filter((projectMemberDto) => projectMemberDto?.project?.projectState == "ACTIVE")
            ?.map((projectMemberDto) => projectMemberDto.project)
            ?.filter((project) => project != null) || [];
        if (!onlyForProjectIds || onlyForProjectIds.length == 0) {
            return activeProjects;
        }
        return activeProjects.filter((project) => onlyForProjectIds.indexOf(project.projectId) != -1);
    }, [membershipsResponse, onlyForProjectIds]);

    useEffect(() => {
        if (initialSelectionIds != null && initialSelectionIds.length != 0) {
            setSelectedIds(initialSelectionIds);
        }
    }, [initialSelectionIds]);

    const onStatusesLoaded = useCallback((projectWorkflowStatusList: ProjectWorkflowStatusDto[]) => {
        setLoadedStatuses((current) => {
            const missing = projectWorkflowStatusList.filter((status) => current[status.projectWorkflowStatusId] == null);
            if (missing.length == 0) {
                return current;
            }
            const next = {...current};
            missing.forEach((status) => {
                next[status.projectWorkflowStatusId] = status;
            });
            return next;
        });
    }, []);

    const close = () => {
        setSelectedIds([]);
        dispatch(closeWorkspaceWideWorkflowStatusPickerModal());
    };

    const toggleSelected = (projectWorkflowStatusDto: ProjectWorkflowStatusDto) => {
        const projectWorkflowStatusId = projectWorkflowStatusDto.projectWorkflowStatusId;
        setSelectedIds((current) =>
            current.indexOf(projectWorkflowStatusId) != -1
                ? current.filter((id) => id != projectWorkflowStatusId)
                : [...current, projectWorkflowStatusId]
        );
    };

    const submitPickedAndClose = () => {
        const pickedList = selectedIds
            .map((projectWorkflowStatusId) => loadedStatuses[projectWorkflowStatusId])
            .filter((status) => status != null);
        onPick?.(pickedList);
        close?.();
    };

    return (
        <Modal
            visible={visible}
            title={t("workspaceWideWorkflowStatusPickerModalTitle")}
            bodyClass={styles.container}
            hasTitleCloseButton={true}
            requestClose={close}
            height={"height-medium-or-full"}
        >
            <div className={styles.list}>
                {projects.map((project) => (
                    <ProjectWorkflowStatusSection
                        key={`workspace-wide-workflow-status-project-${project.projectId}`}
                        project={project}
                        selectedIds={selectedIds}
                        onToggle={toggleSelected}
                        onStatusesLoaded={onStatusesLoaded}
                    />
                ))}

                <div className={styles.messageContainer}>
                    {isFetching && membershipsResponse == null && <CircularLoading size={17}/>}
                    {membershipsResponse && projects.length == 0 &&
                        <div>{t("workspaceWideWorkflowStatusPickerModalEmptyState")}</div>}
                </div>
            </div>

            <div className={styles.actionBar}>
                <Button heightVariant={ButtonHeight.short} onClick={close}>
                    {t("workspaceWideWorkflowStatusPickerModalCancelButton")}
                </Button>
                <Button
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.contrast}
                    className={styles.contButton}
                    onClick={submitPickedAndClose}
                >
                    {t("workspaceWideWorkflowStatusPickerModalSelectButton")}
                </Button>
            </div>
        </Modal>
    );
};

export default WorkspaceWideWorkflowStatusPickerModal;
