import Button, {ButtonHeight} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import {useToggle} from "@/hooks/useToggle";
import type {WorkspaceDto} from "@/model/be/jinear-core";
import {useRetrieveMembershipsQuery} from "@/store/api/projectMemberApi";
import {popNewProjectModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React, {useMemo} from "react";
import {LuChevronDown, LuChevronRight} from "react-icons/lu";
import MenuGroupTitle from "../menuGroupTitle/MenuGroupTitle";
import styles from "./BasicProjectList.module.css";
import BasicProjectButton from "@/components/sideMenu/basicProjectList/basicProjectButton/BasicProjectButton.tsx";

interface BasicProjectListProps {
    workspace: WorkspaceDto;
}

const BasicProjectList: React.FC<BasicProjectListProps> = ({workspace}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [archivedVisible, toggleArchivedVisible] = useToggle(false);

    const {
        data: membershipsResponse,
        isSuccess,
        isLoading,
    } = useRetrieveMembershipsQuery({workspaceId: workspace.workspaceId});

    const activeProjectMembershipList = useMemo(
        () => membershipsResponse?.data?.filter((projectMemberDto) => projectMemberDto?.project?.projectState == "ACTIVE"),
        [membershipsResponse]
    );

    const archivedProjectMembershipList = useMemo(
        () => membershipsResponse?.data?.filter((projectMemberDto) => projectMemberDto?.project?.projectState == "ARCHIVED"),
        [membershipsResponse]
    );

    const openNewProjectModal = () => {
        dispatch(popNewProjectModal({visible: true, workspace}));
    };

    return (
        <div className={styles.container}>
            <MenuGroupTitle
                label={t("sideMenuYourProjectsTitle")}
                hasAddButton={true}
                onAddButtonClick={openNewProjectModal}
            />
            {isLoading && <CircularLoading/>}
            <div className="spacer-h-1"/>
            <div className={styles.projectListContainer}>
                {!isLoading && (
                    <>
                        {activeProjectMembershipList?.map((projectMemberDto) => (
                            <BasicProjectButton
                                key={`project-button-${projectMemberDto.projectId}`}
                                workspace={workspace}
                                project={projectMemberDto.project}
                            />
                        ))}

                            {archivedProjectMembershipList && archivedProjectMembershipList.length != 0 && (
                                <div className={styles.archivedListContainer}>
                                    <Button heightVariant={ButtonHeight.short} className={styles.menuActionButton}
                                            onClick={toggleArchivedVisible}>
                                        {archivedVisible ? <LuChevronDown/> : <LuChevronRight/>}
                                        {t("sideMenuArchivedProjectsTitle").replace(
                                            "${n}",
                                            archivedProjectMembershipList.length > 99 ? "99+" : archivedProjectMembershipList.length + ""
                                        )}
                                    </Button>
                                    {archivedVisible && (
                                        <div className={styles.archivedList}>
                                            {archivedProjectMembershipList.map((projectMemberDto) => (
                                                <BasicProjectButton
                                                    key={`project-button-${projectMemberDto.projectId}`}
                                                    workspace={workspace}
                                                    project={projectMemberDto.project}
                                                />
                                            ))}
                                        </div>
                                    )}
                                </div>
                            )}
                    </>
                )}
            </div>
        </div>
    );
};

export default BasicProjectList;
