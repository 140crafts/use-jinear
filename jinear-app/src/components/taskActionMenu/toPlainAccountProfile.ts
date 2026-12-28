import type {PlainAccountProfileDto, ProjectMemberDto} from "@/model/be/jinear-core";

export const toPlainAccountProfile = ({account}: ProjectMemberDto): PlainAccountProfileDto => ({
    ...account,
    username: account.username ?? ""
});
