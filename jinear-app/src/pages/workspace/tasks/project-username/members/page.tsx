import ProjectMemberList from "@/components/projectMembersScreen/projectMemberList/ProjectMemberList";
import ProjectMembersScreenHeader from "@/components/projectMembersScreen/projectMembersScreenHeader/ProjectMembersScreenHeader";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./index.module.css";
import {useParams} from "react-router-dom";

interface ProjectMembersScreenProps {
}

const ProjectMembersScreen: React.FC<ProjectMembersScreenProps> = ({}) => {
    const {t} = useTranslation();
    const params = useParams();
    const workspaceName: string = params?.workspaceName as string;
    const projectUsername: string = params?.projectUsername as string;

    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const {
        data: projectsResponse,
        isFetching: isProjectsFetching
    } = useRetrieveWorkspaceProjectsQuery(workspace?.workspaceId || "", {
        skip: workspace == null,
    });
    const project = projectsResponse?.data.find((projectDto) => projectDto.username == projectUsername);

    return (
        <div className={styles.container}>
            {workspace && project && <ProjectMembersScreenHeader workspace={workspace} project={project}/>}
            {project && <ProjectMemberList projectId={project.projectId}/>}
        </div>
    );
};

export default ProjectMembersScreen;
