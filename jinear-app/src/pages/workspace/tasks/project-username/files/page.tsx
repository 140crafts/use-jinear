import ProjectFileList from "@/components/projectFilesScreen/ProjectFileList";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import React from "react";
import styles from "./index.module.css";
import {useParams} from "react-router-dom";

interface FilesScreenProps {
}

const FilesScreen: React.FC<FilesScreenProps> = ({}) => {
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

    return <div className={styles.container}>{project && <ProjectFileList projectId={project.projectId}/>}</div>;
};

export default FilesScreen;
