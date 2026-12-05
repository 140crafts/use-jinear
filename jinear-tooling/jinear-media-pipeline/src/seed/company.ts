import {createHash} from "node:crypto";
import type {WorkspaceAccountRoleType} from "@jinear-core/types";
import {FIRST_NAMES, LAST_NAMES} from "./namePool";
import type {PersonRole, Scenario} from "./scenario";

export interface CompanyPerson {
    role: PersonRole;
    workspaceRole: WorkspaceAccountRoleType;
    username: string;
    email: string;
}

export interface Company {
    name: string;
    handle: string;
    people: CompanyPerson[];
}

const MINIMUM_HANDLE_LENGTH = 3;
const EMAIL_TOP_LEVEL_DOMAIN = "example";

const handleOf = (companyName: string): string => {
    const handle = companyName
        .normalize("NFD")
        .replace(/[̀-ͯ]/g, "")
        .toLowerCase()
        .replace(/ı/g, "i")
        .replace(/[^a-z0-9]+/g, "-")
        .replace(/^-+|-+$/g, "");
    if (handle.length < MINIMUM_HANDLE_LENGTH) {
        throw new Error(`The company name "${companyName}" must have at least ${MINIMUM_HANDLE_LENGTH} letters or digits.`);
    }
    return handle;
};

const rankOf = (handle: string, name: string): string => createHash("sha256").update(`${handle}:${name}`).digest("hex");

const shuffledFor = (handle: string, names: readonly string[]): string[] =>
    names
        .map((name) => ({name, rank: rankOf(handle, name)}))
        .sort((left, right) => left.rank.localeCompare(right.rank))
        .map(({name}) => name);

export const companyOf = (seedScenario: Scenario, companyName: string): Company => {
    const name = companyName.trim();
    const handle = handleOf(name);
    const firstNames = shuffledFor(handle, FIRST_NAMES);
    const lastNames = shuffledFor(handle, LAST_NAMES);
    const people = seedScenario.people.map((person, index) => {
        const username = `${firstNames[index]}.${lastNames[index]}`;
        return {...person, username, email: `${username}@${handle}.${EMAIL_TOP_LEVEL_DOMAIN}`};
    });
    return {name, handle, people};
};
