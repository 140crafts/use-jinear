import React from "react";
import styles from "./index.module.css";
import {useRetrieveWorkspaceProjectsQuery} from "@/api/projectApi";
import {useTypedSelector} from "@/store";
import {selectWorkspaceFromWorkspaceUsername} from "@/slice/accountSlice";
import EndlessScrollList from "@/components/endlessScrollList/EndlessScrollList";
import type {ProjectDto, WorkspaceDto} from "@/be/jinear-core";
import WorkspaceProjectsListItem from "@/components/workspaceProjectsScreen/workspaceProjectsListItem/WorkspaceProjectsListItem";
import useTranslation from "@/locals/useTranslation";
import WorkspaceProjectsListTitle from "@/components/workspaceProjectsScreen/workspaceProjectsListTitle/WorkspaceProjectsListTitle";
import {useParams} from "react-router-dom";

interface ProjectsPageProps {

}

const ProjectsPage: React.FC<ProjectsPageProps> = ({}) => {
    const {t} = useTranslation();
    const params = useParams();
    const workspaceName: string = params?.workspaceName as string;

    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName)) as WorkspaceDto;
    const {
        currentData: projectsResponse,
        isFetching: isProjectsFetching
    } = useRetrieveWorkspaceProjectsQuery(workspace?.workspaceId || "", {
        skip: workspace == null
    });

    const renderItem = (item: ProjectDto) => <WorkspaceProjectsListItem key={`ws-project-${item.projectId}`} project={item}
                                                                  workspace={workspace}/>;

    const activeProjects = projectsResponse?.data?.filter(t => t.projectState == "ACTIVE") || [];
    const archivedProjects = projectsResponse?.data?.filter(t => t.projectState == "ARCHIVED") || [];

    return (
        <div className={styles.container}>
            <EndlessScrollList
                id={"projects-page-list"}
                data={activeProjects}
                isFetching={isProjectsFetching}
                renderItem={renderItem}
                emptyLabel={t("workspaceProjectListEmpty")}
                hasMore={false}
                listTitleComponent={<WorkspaceProjectsListTitle workspace={workspace}
                                                             projectCount={projectsResponse?.data?.length}/>}
            />
            {archivedProjects?.length != 0 &&
                <div className={styles.archivedProjectsContainer}>
                    <EndlessScrollList
                        id={"projects-page-list-archived"}
                        data={archivedProjects}
                        isFetching={isProjectsFetching}
                        renderItem={renderItem}
                        emptyLabel={t("projectsPageArchivedProjectsTitle")}
                        hasMore={false}
                        listTitle={"Archived"}
                    />
                </div>
            }
        </div>
    );
};

export default ProjectsPage;