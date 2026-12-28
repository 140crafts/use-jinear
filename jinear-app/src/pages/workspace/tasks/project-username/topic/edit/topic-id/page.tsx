import TopicForm from "@/components/form/topicForm/TopicForm";
import SectionTitle from "@/components/sectionTitle/SectionTitle";
import TopicScreenNavigationBar from "@/components/topicScreen/topicScreenNavigationBar/TopicScreenNavigationBar";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {useRetrieveTopicQuery} from "@/store/api/topicApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./index.module.css";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";
import {useParams} from "react-router-dom";

interface EditTopicScreenProps {
}

const EditTopicScreen: React.FC<EditTopicScreenProps> = ({}) => {
    const {t} = useTranslation();
    const params = useParams();
    const topicId: string = params?.topicId as string;
    const workspaceName: string = params?.workspaceName as string;
    const projectUsername: string = params?.projectUsername as string;

    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const {data: projectsResponse} = useRetrieveWorkspaceProjectsQuery(workspace?.workspaceId || "", {skip: workspace == null});
    const project = projectsResponse?.data.find((projectDto) => projectDto.username == projectUsername);

    const {
        data: topicResponse,
        isLoading: isTopicResponseLoading,
        isSuccess: isTopicResponseSuccess,
    } = useRetrieveTopicQuery(topicId, {skip: topicId == null});

    return (
        <div className={styles.container}>
            <TopicScreenNavigationBar workspaceUsername={workspaceName} projectUsername={projectUsername}/>
            <div className={styles.content}>
                <SectionTitle
                    title={t("topicEditScreenTitle")}
                    description={t("topicEditScreenDescription")}
                />
                {isTopicResponseLoading && (
                    <div className={styles.loadingContainer}>
                        <CircularLoading size={21}/>
                    </div>
                )}

                {!isTopicResponseLoading && isTopicResponseSuccess && workspace && project && (
                    <div className={styles.formContainer}>
                        <TopicForm
                            workspace={workspace}
                            project={project}
                            topicId={topicResponse?.data.topicId}
                            color={topicResponse?.data.color}
                            taskName={topicResponse?.data.name}
                            taskTag={topicResponse?.data.tag}
                            placement="page"
                        />
                    </div>
                )}
            </div>
        </div>
    );
};

export default EditTopicScreen;
