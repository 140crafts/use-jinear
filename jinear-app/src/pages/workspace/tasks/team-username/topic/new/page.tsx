import TopicForm from "@/components/form/topicForm/TopicForm";
import SectionTitle from "@/components/sectionTitle/SectionTitle";
import TopicScreenNavigationBar from "@/components/topicScreen/topicScreenNavigationBar/TopicScreenNavigationBar";
import {useRetrieveWorkspaceTeamsQuery} from "@/store/api/teamApi";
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
    const teamUsername: string = params?.teamUsername as string;

    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const {data: teamsResponse} = useRetrieveWorkspaceTeamsQuery(workspace?.workspaceId || "", {
        skip: workspace == null,
    });
    const team = teamsResponse?.data.find((teamDto) => teamDto.username == teamUsername);

    return (
        <div className={styles.container}>
            <TopicScreenNavigationBar workspaceUsername={workspaceName} teamUsername={teamUsername}/>
            <div className={styles.content}>
                <SectionTitle
                    title={t("newTopicScreenTitle")}
                    description={t("newTopicScreenDescription")}
                />
                {workspace && team && (
                    <div className={styles.formContainer}>
                        <TopicForm workspace={workspace} team={team} placement="page"/>
                    </div>
                )}
            </div>
        </div>
    );
};

export default NewTopicPage;
