import React from "react";
import {Navigate, useParams} from "react-router-dom";

const TeamTopicListScreen: React.FC = () => {
    const {workspaceName, teamUsername} = useParams();
    const teamSettingsTopicsTabPath = `/${workspaceName}/tasks/${encodeURIComponent(teamUsername ?? "")}/settings?tab=topics`;

    return <Navigate to={teamSettingsTopicsTabPath} replace/>;
};

export default TeamTopicListScreen;
