import {useAllProjectMembers} from "@/hooks/useAllProjectMembers";
import {useState} from "react";

export const useProjectMemberSearch = (projectId: string) => {
    const [searchedUsername, setSearchedUsername] = useState("");
    const allMembers = useAllProjectMembers(projectId);
    const membersWithSearchedUsername = allMembers?.filter((member) =>
        member.account.username?.toLowerCase().includes(searchedUsername.trim().toLowerCase())
    );

    return {searchedUsername, setSearchedUsername, allMembers, membersWithSearchedUsername};
};
