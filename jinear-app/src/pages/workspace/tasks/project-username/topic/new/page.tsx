import TopicForm from "@/components/form/topicForm/TopicForm";
import SectionTitle from "@/components/sectionTitle/SectionTitle";
import TopicScreenNavigationBar from "@/components/topicScreen/topicScreenNavigationBar/TopicScreenNavigationBar";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./index.module.css";
import {useParams} from "react-router-dom";

interface NewTopicPageProps {
}

const NewTopicPage: React.FC<NewTopicPageProps> = ({}) => {
    const {t} = useTranslation();
    const params = useParams();
    const workspaceName: string = params?.workspaceName as string;
    const projectUsername: string = params?.projectUsername as string;

    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const {data: projectsResponse} = useRetrieveWorkspaceProjectsQuery(workspace?.workspaceId || "", {
        skip: workspace == null,
    });
    const project = projectsResponse?.data.find((projectDto) => projectDto.username == projectUsername);

    return (
        <div className={styles.container}>
            <TopicScreenNavigationBar workspaceUsername={workspaceName} projectUsername={projectUsername}/>
            <div className={styles.content}>
                <SectionTitle
                    title={t("newTopicScreenTitle")}
                    description={t("newTopicScreenDescription")}
                />
                {workspace && project && (
                    <div className={styles.formContainer}>
                        <TopicForm workspace={workspace} project={project} placement="page"/>
                    </div>
                )}
            </div>
        </div>
    );
};

export default NewTopicPage;
