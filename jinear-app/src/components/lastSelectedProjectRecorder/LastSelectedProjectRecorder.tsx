import {useWorkspaceAndProjectFromName} from "@/hooks/useWorkspaceAndProjectFromName";
import {useAppDispatch} from "@/store";
import {rememberLastSelectedProject} from "@/store/slice/displayPreferenceSlice";
import React, {useEffect} from "react";
import {useParams} from "react-router-dom";

interface LastSelectedProjectRecorderProps {
}

const LastSelectedProjectRecorder: React.FC<LastSelectedProjectRecorderProps> = ({}) => {
    const dispatch = useAppDispatch();
    const {workspaceName, projectUsername} = useParams();
    const {workspace, project} = useWorkspaceAndProjectFromName(workspaceName, projectUsername);

    const workspaceId = workspace?.workspaceId;
    const projectIsActiveProjectOfWorkspace = project?.workspaceId == workspaceId && project?.projectState == "ACTIVE";
    const activeProjectId = projectIsActiveProjectOfWorkspace ? project?.projectId : undefined;

    useEffect(() => {
        if (workspaceId && activeProjectId) {
            dispatch(rememberLastSelectedProject({workspaceId, projectId: activeProjectId}));
        }
    }, [workspaceId, activeProjectId, dispatch]);

    return null;
};

export default LastSelectedProjectRecorder;
