import React from 'react';
import styles from './ProjectPanel.module.css';
import TabbedPanel from "@/components/tabbedPanel/TabbedPanel.tsx";
import TabView from "@/components/tabbedPanel/tabView/TabView.tsx";
import useTranslation from "@/locals/useTranslation.ts";
import type {ProjectDto, WorkspaceDto} from "@/be/jinear-core.ts";
import MultiViewTaskList from "@/components/taskLists/multiViewTaskList/MultiViewTaskList.tsx";
import TaskBoardList from "@/components/taskLists/taskBoardList/TaskBoardList.tsx";
import ProjectFileList from "@/components/projectFilesScreen/ProjectFileList.tsx";
import {LuAlignStartHorizontal, LuFolder, LuSquareCheckBig} from "react-icons/lu";
import {hasWorkspaceFilePermissions} from "@/util/permissionHelper.ts";

interface ProjectPanelProps {
    workspace: WorkspaceDto;
    project: ProjectDto
}

const ProjectPanel: React.FC<ProjectPanelProps> = ({workspace, project}) => {
    const {t} = useTranslation();

    return (
        <TabbedPanel>
            <TabView
                name="tasks"
                label={t("tasksScreenBreadcrumbLabel")}
                icon={<LuSquareCheckBig className={'icon'} size={16}/>}
                buttonClass={styles.tabButton}
            >
                <MultiViewTaskList
                    key={project.projectId}
                    workspace={workspace}
                    project={project}
                    workflowStatusBoardClassName={styles.workflowStatusBoard}
                />
            </TabView>

            <TabView
                name="boards"
                label={t("taskBoardsListTitle")}
                icon={<LuAlignStartHorizontal className={'icon'} size={16}/>}
                buttonClass={styles.tabButton}
            >
                <TaskBoardList key={project.projectId} project={project} workspace={workspace}/>
            </TabView>

            {/*hasWorkspaceFilePermissions(workspace)*/}
            <TabView
                name="files"
                label={t("projectFilesListTitle")}
                icon={<LuFolder className={'icon'} size={16}/>}
                buttonClass={styles.tabButton}
            >
                <ProjectFileList projectId={project.projectId}/>
            </TabView>

        </TabbedPanel>
    );
}

export default ProjectPanel;