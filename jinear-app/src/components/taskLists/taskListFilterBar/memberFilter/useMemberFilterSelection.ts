import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import {useMembersOfFilterBar} from "./useMembersOfFilterBar";

export type MemberFilterQueryStateKey = "assigneeIds" | "collaboratorIds" | "ownerIds";

export const useMemberFilterSelection = (queryStateKey: MemberFilterQueryStateKey) => {
    const setQueryState = useSetQueryState();
    const {retrieveSelectedAccounts, popMemberPicker} = useMembersOfFilterBar();
    const selectedAccountIds = useQueryState<string[]>(queryStateKey, queryStateArrayParser) ?? [];

    const popPicker = () => {
        popMemberPicker({
            selectedAccountIds,
            onAccountIdsPick: (accountIds) => setQueryState(queryStateKey, queryStateAnyToStringConverter(accountIds))
        });
    };

    return {
        isEmpty: selectedAccountIds.length == 0,
        selectedAccounts: retrieveSelectedAccounts(selectedAccountIds),
        selectedAccountCount: selectedAccountIds.length,
        popPicker
    };
};
