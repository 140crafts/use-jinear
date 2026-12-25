import {useDebouncedEffect} from "@/hooks/useDebouncedEffect";
import type {ProjectWorkflowStatusDto} from "@/model/be/jinear-core";
import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import {
    closeProjectWorkflowStatusPickerModal,
    selectProjectWorkflowStatusPickerModalInitialSelectionOnMultiple,
    selectProjectWorkflowStatusPickerModalMultiple,
    selectProjectWorkflowStatusPickerModalOnPick,
    selectProjectWorkflowStatusPickerModalProjectId,
    selectProjectWorkflowStatusPickerModalVisible,
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React, {type ChangeEvent, useEffect, useRef, useState} from "react";
import Modal from "../modal/Modal";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import styles from "./ProjectWorkflowStatusModal.module.css";

import Button, {ButtonHeight, ButtonVariants} from "@/components/button";

import {IoClose} from "react-icons/io5";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";

interface ProjectWorkflowStatusModalProps {
}

const ICON_SIZE = 15;

const ProjectWorkflowStatusModal: React.FC<ProjectWorkflowStatusModalProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectProjectWorkflowStatusPickerModalVisible);
    const inputRef = useRef<HTMLInputElement>(null);
    const [input, setInput] = useState<string>("");
    const [searchValue, setSearchValue] = useState<string>("");
    const [selectedProjectWorkflowStatuses, setSelectedProjectWorkflowStatuses] = useState<ProjectWorkflowStatusDto[]>([]);
    const projectId = useTypedSelector(selectProjectWorkflowStatusPickerModalProjectId);
    const multiple = useTypedSelector(selectProjectWorkflowStatusPickerModalMultiple);
    const initialSelectionOnMultiple = useTypedSelector(selectProjectWorkflowStatusPickerModalInitialSelectionOnMultiple);
    const onPick = useTypedSelector(selectProjectWorkflowStatusPickerModalOnPick);

    const {currentData: projectWorkflowStatusListResponse, isFetching} = useRetrieveAllFromProjectQuery(
        {projectId: projectId || ""},
        {
            skip: projectId == null,
        }
    );

    const filteredListBacklog =
        projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.BACKLOG?.filter(
            (projectWorkflowStatusDto) =>
                searchValue == "" || projectWorkflowStatusDto.name?.toLowerCase()?.indexOf(searchValue.toLowerCase()) != -1
        ) || [];

    const filteredListNotStarted =
        projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.NOT_STARTED?.filter(
            (projectWorkflowStatusDto) =>
                searchValue == "" || projectWorkflowStatusDto.name?.toLowerCase()?.indexOf(searchValue.toLowerCase()) != -1
        ) || [];

    const filteredListStarted =
        projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.STARTED?.filter(
            (projectWorkflowStatusDto) =>
                searchValue == "" || projectWorkflowStatusDto.name?.toLowerCase()?.indexOf(searchValue.toLowerCase()) != -1
        ) || [];

    const filteredListCompleted =
        projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.COMPLETED?.filter(
            (projectWorkflowStatusDto) =>
                searchValue == "" || projectWorkflowStatusDto.name?.toLowerCase()?.indexOf(searchValue.toLowerCase()) != -1
        ) || [];

    const filteredListCancelled =
        projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.CANCELLED?.filter(
            (projectWorkflowStatusDto) =>
                searchValue == "" || projectWorkflowStatusDto.name?.toLowerCase()?.indexOf(searchValue.toLowerCase()) != -1
        ) || [];

    const filteredListAll = [
        ...filteredListBacklog,
        ...filteredListNotStarted,
        ...filteredListStarted,
        ...filteredListCompleted,
        ...filteredListCancelled,
    ];

    useEffect(() => {
        if (initialSelectionOnMultiple != null && initialSelectionOnMultiple?.length != 0) {
            setSelectedProjectWorkflowStatuses(initialSelectionOnMultiple);
        }
    }, [initialSelectionOnMultiple]);

    useDebouncedEffect(() => setSearchValue(input), [input], 500);

    const onTextChange = (e: ChangeEvent<HTMLInputElement>) => {
        setInput(e.target.value);
    };

    const close = () => {
        setSearchValue("");
        setInput("");
        setSelectedProjectWorkflowStatuses([]);
        dispatch(closeProjectWorkflowStatusPickerModal());
    };

    const addToSelected = (selectedProjectWorkflowStatus: ProjectWorkflowStatusDto) => {
        if (
            selectedProjectWorkflowStatuses.filter((t) => t.projectWorkflowStatusId == selectedProjectWorkflowStatus.projectWorkflowStatusId)
                .length == 0
        ) {
            setSelectedProjectWorkflowStatuses([...selectedProjectWorkflowStatuses, selectedProjectWorkflowStatus]);
        }
    };

    const removeFromSelected = (selectedProjectWorkflowStatus: ProjectWorkflowStatusDto) => {
        const filtered = selectedProjectWorkflowStatuses.filter(
            (t) => t.projectWorkflowStatusId != selectedProjectWorkflowStatus.projectWorkflowStatusId
        );
        setSelectedProjectWorkflowStatuses(filtered);
    };

    const pickAndClose = (selectedProjectWorkflowStatus: ProjectWorkflowStatusDto) => {
        onPick?.([selectedProjectWorkflowStatus]);
        close?.();
    };

    const submitPickedAndClose = () => {
        onPick?.(selectedProjectWorkflowStatuses);
        close?.();
    };

    return (
        <Modal
            visible={visible}
            title={t("projectWorkflowStatusPickerModalTitle")}
            bodyClass={styles.container}
            hasTitleCloseButton={true}
            requestClose={close}
            height={"height-medium-or-full"}
        >
            <div className={styles.content}>
                <input
                    ref={inputRef}
                    type={"text"}
                    className={styles.searchInput}
                    placeholder={t("projectWorkflowStatusPickerModalFilterPlaceholder")}
                    value={input}
                    onChange={onTextChange}
                />
            </div>
            <div className={styles.list}>
                {filteredListAll.map((projectWorkflowStatusDto) => (
                    <Button
                        key={`project-workflow-status-search-result-list-${projectWorkflowStatusDto.projectWorkflowStatusId}`}
                        variant={ButtonVariants.default}
                        className={styles.listItemButton}
                        onClick={() => {
                            multiple ? addToSelected(projectWorkflowStatusDto) : pickAndClose(projectWorkflowStatusDto);
                        }}
                    >
                        <WorkflowStatusIcon workflowStatus={projectWorkflowStatusDto} size={ICON_SIZE}/>
                        {projectWorkflowStatusDto.name}
                    </Button>
                ))}

                <div className={styles.messageContainer}>
                    {projectWorkflowStatusListResponse && filteredListAll?.length == 0 &&
                        <div>{t("projectWorkflowStatusPickerModalEmptyState")}</div>}
                    {isFetching && projectWorkflowStatusListResponse == null && <CircularLoading size={17}/>}
                </div>
            </div>

            {multiple && selectedProjectWorkflowStatuses.length != 0 && (
                <div className={styles.selectedItemListContainer}>
                    {selectedProjectWorkflowStatuses.map((projectWorkflowStatusDto) => (
                        <div
                            key={`selected-project-workflow-status-${projectWorkflowStatusDto.projectWorkflowStatusId}`}
                            className={styles.selectedItemContainer}
                        >
                            <div className={styles.selectedItemName}>
                                <WorkflowStatusIcon workflowStatus={projectWorkflowStatusDto} size={ICON_SIZE}/>
                                {projectWorkflowStatusDto.name}
                            </div>
                            <Button
                                variant={ButtonVariants.filled2}
                                className={styles.selectedItemUnselectButton}
                                onClick={() => removeFromSelected(projectWorkflowStatusDto)}
                            >
                                <IoClose/>
                            </Button>
                        </div>
                    ))}
                </div>
            )}
            {multiple && (
                <div className={styles.actionBar}>
                    <Button heightVariant={ButtonHeight.short} onClick={close}>
                        {t("projectWorkflowStatusPickerModalCancelButton")}
                    </Button>
                    <Button
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.contrast}
                        className={styles.contButton}
                        onClick={submitPickedAndClose}
                        disabled={selectedProjectWorkflowStatuses?.length == 0 && !multiple}
                    >
                        {t("projectWorkflowStatusPickerModalSelectButton")}
                    </Button>
                </div>
            )}
        </Modal>
    );
};

export default ProjectWorkflowStatusModal;
