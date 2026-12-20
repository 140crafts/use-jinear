import MultiViewTaskList from "@/components/taskLists/multiViewTaskList/MultiViewTaskList";
import {useActiveTeamsOfAccountInWorkspace} from "@/hooks/useActiveTeamsOfAccountInWorkspace";
import useTranslation from "@/locales/useTranslation";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import {allTasksPathWithUndoneFilter} from "@/util/allTasksHelper";
import React, {useEffect} from "react";
import styles from "./index.module.css";
import {useLocation, useNavigate, useParams} from "react-router-dom";

interface AllTasksPageProps {
}

const AllTasksPage: React.FC<AllTasksPageProps> = ({}) => {
    const {t} = useTranslation();
    const navigate = useNavigate();
    const {search} = useLocation();
    const params = useParams();
    const workspaceName: string = params?.workspaceName as string;
    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const activeTeamsOfAccount = useActiveTeamsOfAccountInWorkspace(workspace?.workspaceId);

    useEffect(() => {
        if (search == "") {
            navigate(allTasksPathWithUndoneFilter(workspaceName), {replace: true});
        }
    }, []);

    return (
        <div className={styles.container}>
            <h2>{t("allTasksScreenTitle")}</h2>
            {workspace && (
                <MultiViewTaskList workspace={workspace} activeTeamsOfAccount={activeTeamsOfAccount}/>
            )}
        </div>
    );
};

export default AllTasksPage;
