import Button, {ButtonVariants} from "@/components/button";
import LastSelectedProjectRecorder from "@/components/lastSelectedProjectRecorder/LastSelectedProjectRecorder";
import {useWorkspaceFromName} from "@/hooks/useWorkspaceFromName";
import useTranslation from "@/locales/useTranslation";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import React from "react";
import {Outlet, useParams} from "react-router-dom";
import styles from "./ProjectRouteLayout.module.scss";

const ProjectRouteLayout: React.FC = () => {
    const {t} = useTranslation();
    const {workspaceName, projectUsername} = useParams();
    const workspace = useWorkspaceFromName(workspaceName);
    const {currentData: projectsResponse, isFetching} = useRetrieveWorkspaceProjectsQuery(workspace?.workspaceId ?? "", {
        skip: workspace == null
    });

    const workspaceHasProject = projectsResponse?.data.some((project) => project.username == projectUsername);
    const isProjectNotFound = projectsResponse != null && !isFetching && !workspaceHasProject;

    if (isProjectNotFound) {
        return (
            <div className={styles.projectNotFound}>
                <span>{t("projectNotFoundText")}</span>
                <Button href={`/${workspaceName}/tasks/all-projects`} variant={ButtonVariants.filled}>
                    {t("projectNotFoundAllProjectsButtonLabel")}
                </Button>
            </div>
        );
    }

    return (
        <>
            <LastSelectedProjectRecorder/>
            <Outlet/>
        </>
    );
};

export default ProjectRouteLayout;
