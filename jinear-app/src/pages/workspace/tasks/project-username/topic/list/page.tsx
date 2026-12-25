import React from "react";
import {Navigate, useParams} from "react-router-dom";

const ProjectTopicListScreen: React.FC = () => {
    const {workspaceName, projectUsername} = useParams();
    const projectSettingsTopicsTabPath = `/${workspaceName}/tasks/${encodeURIComponent(projectUsername ?? "")}/settings?tab=topics`;

    return <Navigate to={projectSettingsTopicsTabPath} replace/>;
};

export default ProjectTopicListScreen;
