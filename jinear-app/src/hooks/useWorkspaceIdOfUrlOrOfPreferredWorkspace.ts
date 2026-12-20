import {useAccountsPreferredWorkspaceIfLoggedIn} from "@/hooks/useAccountsPreferredWorkspaceIfLoggedIn";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import {useLocation} from "react-router-dom";

export const useWorkspaceIdOfUrlOrOfPreferredWorkspace = (): string | undefined => {
    const {pathname} = useLocation();
    const workspaceUsernameFromUrl = pathname.split("/")?.[1];
    const workspaceFromUrl = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceUsernameFromUrl));
    const preferredWorkspace = useAccountsPreferredWorkspaceIfLoggedIn();
    return (workspaceFromUrl ?? preferredWorkspace)?.workspaceId;
};
