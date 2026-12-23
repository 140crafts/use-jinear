import AccountProfileInfo from "@/components/accountProfileInfo/AccountProfileInfo";
import type {PlainAccountProfileDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./TaskOwnerInfo.module.css";

interface TaskOwnerAndAssigneeInfoProps {
    createdDate: Date;
    owner?: PlainAccountProfileDto | null;
    viaClientName?: string | null;
}

const TaskOwnerAndAssigneeInfo: React.FC<TaskOwnerAndAssigneeInfoProps> = ({createdDate, owner, viaClientName}) => {
    const {t} = useTranslation();

    return <div className={styles.container}>{owner && <AccountProfileInfo {...owner} viaClientName={viaClientName}/>}</div>;
};

export default TaskOwnerAndAssigneeInfo;
