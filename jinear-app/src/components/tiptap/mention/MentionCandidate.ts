import type {AccessibleMediaDto} from "@/model/be/jinear-core";

export interface MentionCandidate {
    accountId: string;
    username: string;
    profilePicture?: AccessibleMediaDto | null;
    hasAccess: boolean;
}
