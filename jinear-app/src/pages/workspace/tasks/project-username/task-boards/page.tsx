import TaskListList from "@/components/taskLists/taskBoardList/TaskBoardList";
import { useRetrieveWorkspaceProjectsQuery } from "@/store/api/projectApi";
import { selectWorkspaceFromWorkspaceUsername } from "@/store/slice/accountSlice";
import { useTypedSelector } from "@/store";
import React from "react";
import styles from "./index.module.css";
import {useParams} from "react-router-dom";

interface TaskBoardListScreenProps {}

const TaskBoardListScreen: React.FC<TaskBoardListScreenProps> = ({}) => {
  const params = useParams();
  const workspaceName: string = params?.workspaceName as string;
  const projectUsername: string = params?.projectUsername as string;

  const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
  const { data: projectsResponse, isFetching: isProjectsFetching } = useRetrieveWorkspaceProjectsQuery(workspace?.workspaceId || "", {
    skip: workspace == null,
  });
  const project = projectsResponse?.data.find((projectDto) => projectDto.username == projectUsername);

  return <div className={styles.container}>{project && workspace && <TaskListList project={project} workspace={workspace} />}</div>;
};

export default TaskBoardListScreen;
