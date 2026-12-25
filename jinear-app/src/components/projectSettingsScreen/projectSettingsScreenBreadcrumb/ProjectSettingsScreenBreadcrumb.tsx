import Breadcrumb from "@/components/breadcrumb/Breadcrumb";
import BreadcrumbLink from "@/components/breadcrumb/BreadcrumbLink";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";

interface ProjectSettingsScreenBreadcrumbProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
}

const ProjectSettingsScreenBreadcrumb: React.FC<ProjectSettingsScreenBreadcrumbProps> = ({workspace, project}) => {
    const {t} = useTranslation();

    return (
        <Breadcrumb>
            <BreadcrumbLink label={workspace.title} url={`/${workspace.username}`}/>
            <BreadcrumbLink label={project.name} url={`/${workspace?.username}/${project.username}`}/>
            <BreadcrumbLink label={t("taskBoardListScreenBreadcrumbLabel")}
                            url={`/${workspace.username}/${project.username}/settings`}/>
        </Breadcrumb>
    );
};

export default ProjectSettingsScreenBreadcrumb;
