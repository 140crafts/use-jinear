import {selectCurrentAccountId} from "@/slice/accountSlice";
import {useTypedSelector} from "@/store";
import {assignmentsPath} from "@/util/allTasksHelper";
import React from "react";
import {Navigate, useParams} from "react-router-dom";

interface AssignedToMeRedirectPageProps {
}

const AssignedToMeRedirectPage: React.FC<AssignedToMeRedirectPageProps> = ({}) => {
    const currentAccountId = useTypedSelector(selectCurrentAccountId);
    const params = useParams();
    const workspaceName: string = params?.workspaceName as string;

    return currentAccountId ? <Navigate to={assignmentsPath(workspaceName, currentAccountId)} replace={true}/> : null;
};

export default AssignedToMeRedirectPage;
