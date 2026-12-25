import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import Logger from "@/util/logger";
import React, {useState} from "react";
import styles from "./LastActivitiesList.module.css";
import LastActivitiesScreenHeader from "./lastActivitiesScreenHeader/LastActivitiesScreenHeader";
import LastProjectActivitiesList from "./lastProjectActivitiesList/LastProjectActivitiesList";
import LastWorkspaceActivitiesList from "./lastWorkspaceActivitiesList/LastWorkspaceActivitiesList";

interface LastActivitiesListProps {
    workspace: WorkspaceDto;
}

const logger = Logger("LastActivitiesList");

const LastActivitiesList: React.FC<LastActivitiesListProps> = ({workspace}) => {
    const [filterBy, setFilterBy] = useState<ProjectDto>();
    return (
        <div className={styles.container}>
            <LastActivitiesScreenHeader workspace={workspace} filterBy={filterBy} setFilterBy={setFilterBy}/>
            <div className="spacer-h-2"/>
            {filterBy ? (
                <LastProjectActivitiesList workspaceId={filterBy.workspaceId} projectId={filterBy.projectId}/>
            ) : (
                <LastWorkspaceActivitiesList workspaceId={workspace.workspaceId}/>
            )}
        </div>
    );
};

export default LastActivitiesList;
