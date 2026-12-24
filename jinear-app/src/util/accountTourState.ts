import type {AccountDto, AccountTourState} from "@/model/be/jinear-core";

const DEFAULT_TOUR_STATE: AccountTourState = "NOT_OFFERED";

const TOUR_STATES_BY_FLAG_VALUE: Record<number, AccountTourState> = {
    0: "NOT_OFFERED",
    1: "WAITING",
    2: "COMPLETED",
    3: "SKIPPED"
};

export const tourStateOf = (account?: AccountDto | null): AccountTourState => {
    const tourStateFlag = account?.accountFlags?.find((accountFlag) => accountFlag.flagType == "TOUR_STATE");
    return tourStateFlag ? TOUR_STATES_BY_FLAG_VALUE[tourStateFlag.flagValue] ?? DEFAULT_TOUR_STATE : DEFAULT_TOUR_STATE;
};
