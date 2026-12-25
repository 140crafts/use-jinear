import useWindowSize from "@/hooks/useWindowSize";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {useRetrieveMembershipsQuery} from "@/store/api/projectMemberApi";
import {sortProjectsInOrderOfMemberships} from "@/util/projectMembershipOrder";
import {
    closeProjectPickerModal,
    selectProjectPickerModalFilterActiveProjects,
    selectProjectPickerModalVisible,
    selectProjectPickerModalWorkspaceId
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import Modal from "../modal/Modal";
import styles from "./ProjectPickerModal.module.css";
import BasicProjectButton from "./basicProjectButton/BasicProjectButton";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";

interface ProjectPickerModalProps {
}

const ProjectPickerModal: React.FC<ProjectPickerModalProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {isMobile} = useWindowSize();
    const visible = useTypedSelector(selectProjectPickerModalVisible);
    const workspaceId = useTypedSelector(selectProjectPickerModalWorkspaceId) || "";
    const filterActiveProjects = useTypedSelector(selectProjectPickerModalFilterActiveProjects) ?? true;

    const {
        currentData: projectsResponse,
        isSuccess,
        isError,
        isLoading,
        isFetching
    } = useRetrieveWorkspaceProjectsQuery(workspaceId, {skip: workspaceId == null || workspaceId == ""});

    const {currentData: membershipsResponse} = useRetrieveMembershipsQuery({workspaceId}, {skip: workspaceId == ""});
    const projectsInOrderOfAccount = projectsResponse && sortProjectsInOrderOfMemberships(projectsResponse.data, membershipsResponse?.data ?? []);

    const close = () => {
        dispatch(closeProjectPickerModal());
    };

    return (
        <Modal
            visible={visible}
            title={t("projectSelectMenu")}
            bodyClass={styles.container}
            width={isMobile ? "fullscreen" : "large"}
            hasTitleCloseButton={true}
            requestClose={close}
        >
            {isFetching && projectsResponse == null && (
                <div className={styles.loadingContainer}>
                    <CircularLoading size={17}/>
                </div>
            )}
            {projectsResponse && <div className={styles.title}>{t("projectPickerModalPickAProject")}</div>}
            {projectsInOrderOfAccount
                ?.filter((projectDto) => (filterActiveProjects ? projectDto.projectState == "ACTIVE" : true))
                .map((projectDto) => (
                    <BasicProjectButton key={`basic-project-button-${projectDto.projectId}`} project={projectDto} close={close}/>
                ))}
        </Modal>
    );
};

export default ProjectPickerModal;
