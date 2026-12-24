import {randomBytes} from "node:crypto";
import type {
    AccountDto,
    AccountRetrieveResponse,
    AccountTourStateUpdateRequest,
    AdminAccountCreateRequest,
    AdminAccountListingResponse,
    AdminTeamMemberAddRequest,
    AdminWorkspaceInitializeRequest,
    AdminWorkspaceListingResponse,
    AdminWorkspaceMemberAddRequest,
    BaseResponse,
    PageDto,
    SetCommunicationPermissionsRequest,
    TeamDto,
    TeamInitializeRequest,
    TeamListingResponse,
    TeamMemberListingResponse,
    TeamMemberRoleType,
    TeamResponse,
    UpdatePasswordRequest,
    WorkspaceAccountRoleType,
    WorkspaceBaseResponse,
    WorkspaceDto
} from "@jinear-core/types";
import type {Company, CompanyPerson} from "./company";
import {JinearRequestError, type JinearSession, logIn} from "./jinearSession";
import type {PersonRole, Scenario, ScenarioTeam} from "./scenario";

export interface SeededPerson extends CompanyPerson {
    password: string;
    accountId: string;
}

export interface SeededTeam {
    teamId: string;
    name: string;
    username: string;
    tag: string;
}

export interface SeedResult {
    apiUrl: string;
    workspace: {
        workspaceId: string;
        title: string;
        handle: string;
    };
    people: SeededPerson[];
    companyTeam: SeededTeam;
    teams: SeededTeam[];
}

export interface SeededWorkspace {
    result: SeedResult;
    admin: JinearSession;
    sessionsByRole: Map<PersonRole, JinearSession>;
}

interface SeedContext {
    apiUrl: string;
    scenario: Scenario;
    company: Company;
    admin: JinearSession;
}

const retrieveAllPages = async <TItem>(retrievePage: (page: number) => Promise<PageDto<TItem>>): Promise<TItem[]> => {
    const items: TItem[] = [];
    for (let page = 0; ; page += 1) {
        const pageDto = await retrievePage(page);
        items.push(...pageDto.content);
        if (!pageDto.hasNext) {
            return items;
        }
    }
};

const retrieveAllAccounts = (admin: JinearSession): Promise<AccountDto[]> =>
    retrieveAllPages(async (page) => {
        const response = await admin.send<AdminAccountListingResponse>("GET", `v1/admin/account/list?page=${page}`);
        return response.data;
    });

const retrieveAllWorkspaces = (admin: JinearSession): Promise<WorkspaceDto[]> =>
    retrieveAllPages(async (page) => {
        const response = await admin.send<AdminWorkspaceListingResponse>("GET", `v1/admin/workspace/list?page=${page}`);
        return response.data;
    });

const retrieveAllAccountsAsInstanceAdmin = async (admin: JinearSession): Promise<AccountDto[]> => {
    try {
        return await retrieveAllAccounts(admin);
    } catch (error) {
        const accessDenied = error instanceof JinearRequestError && (error.status === 401 || error.status === 403);
        if (accessDenied) {
            throw new Error(`${admin.email} can log in, but it is not an instance admin. Use an account with the instance ADMIN role.`);
        }
        throw error;
    }
};

const stopIfCompanyIsAlreadyOnInstance = async ({company, admin}: SeedContext) => {
    const accounts = await retrieveAllAccountsAsInstanceAdmin(admin);
    const workspaces = await retrieveAllWorkspaces(admin);
    const takenEmails = new Set(accounts.map((account) => account.email));
    const takenUsernames = new Set([
        ...accounts.map((account) => account.username),
        ...workspaces.map((workspace) => workspace.username)
    ]);
    const companyUsernames = [company.handle, ...company.people.map((person) => person.username)];
    const takenCompanyEmails = company.people
        .map((person) => person.email)
        .filter((email) => takenEmails.has(email));
    const takenCompanyUsernames = companyUsernames.filter((username) => takenUsernames.has(username));
    if (takenCompanyEmails.length > 0 || takenCompanyUsernames.length > 0) {
        throw new Error(
            `This instance already has some of the names of ${company.name} (${[...takenCompanyEmails, ...takenCompanyUsernames].join(", ")}). ` +
            "Set JINEAR_SEED_COMPANY to another company name, or use a fresh instance."
        );
    }
};

const createPerson = async ({scenario, admin}: SeedContext, companyPerson: CompanyPerson): Promise<SeededPerson> => {
    const password = randomBytes(18).toString("base64url");
    const createRequest: AdminAccountCreateRequest = {email: companyPerson.email, password, locale: scenario.locale};
    const response = await admin.send<AccountRetrieveResponse>("POST", "v1/admin/account", createRequest);
    return {...companyPerson, password, accountId: response.data.accountId};
};

const createPeople = async (context: SeedContext): Promise<SeededPerson[]> => {
    const people: SeededPerson[] = [];
    for (const companyPerson of context.company.people) {
        people.push(await createPerson(context, companyPerson));
    }
    return people;
};

const logInAsEachPerson = async ({apiUrl, scenario}: SeedContext, people: SeededPerson[]): Promise<Map<PersonRole, JinearSession>> => {
    const sessionsByRole = new Map<PersonRole, JinearSession>();
    for (const person of people) {
        sessionsByRole.set(person.role, await logIn(apiUrl, person.email, person.password, scenario.locale));
    }
    return sessionsByRole;
};

const sessionOf = (sessionsByRole: Map<PersonRole, JinearSession>, person: SeededPerson): JinearSession => {
    const session = sessionsByRole.get(person.role);
    if (!session) {
        throw new Error(`There is no session for ${person.username}.`);
    }
    return session;
};

const stopMailAndKeepInboxNotifications = async (sessionsByRole: Map<PersonRole, JinearSession>) => {
    const inboxOnlyPermissions: SetCommunicationPermissionsRequest = {email: false, pushNotification: true};
    for (const session of sessionsByRole.values()) {
        await session.send<BaseResponse>("POST", "v1/account/communication-permission", inboxOnlyPermissions);
    }
};

const confirmPassword = async (session: JinearSession, person: SeededPerson) => {
    const passwordRequest: UpdatePasswordRequest = {currentPassword: person.password, newPassword: person.password};
    await session.send<BaseResponse>("POST", "v1/account/password/update", passwordRequest);
};

const skipTour = async (session: JinearSession) => {
    const tourStateRequest: AccountTourStateUpdateRequest = {tourState: "SKIPPED"};
    await session.send<BaseResponse>("PUT", "v1/account/flag/tour-state", tourStateRequest);
};

const closeFirstLoginModals = async (sessionsByRole: Map<PersonRole, JinearSession>, people: SeededPerson[]) => {
    for (const person of people) {
        const session = sessionOf(sessionsByRole, person);
        await confirmPassword(session, person);
        await skipTour(session);
    }
};

const ownerOf = (people: SeededPerson[]): SeededPerson => {
    const owner = people.find((person) => person.workspaceRole === "OWNER");
    if (!owner) {
        throw new Error("The scenario has no person with the OWNER workspace role.");
    }
    return owner;
};

const personWithRole = (people: SeededPerson[], role: PersonRole): SeededPerson => {
    const person = people.find((seededPerson) => seededPerson.role === role);
    if (!person) {
        throw new Error(`A team in the scenario uses the role ${role}, but no person has that role.`);
    }
    return person;
};

const createWorkspace = async ({scenario, company, admin}: SeedContext, people: SeededPerson[]): Promise<WorkspaceDto> => {
    const workspaceRequest: AdminWorkspaceInitializeRequest = {
        title: company.name,
        description: scenario.workspaceDescription,
        handle: company.handle,
        visibility: "HIDDEN_UNLISTED",
        joinType: "NEVER",
        ownerAccountId: ownerOf(people).accountId,
        locale: scenario.locale
    };
    const response = await admin.send<WorkspaceBaseResponse>("POST", "v1/admin/workspace", workspaceRequest);
    return response.data;
};

const addPeopleToWorkspace = async ({admin}: SeedContext, workspace: WorkspaceDto, people: SeededPerson[]) => {
    const peopleOtherThanOwner = people.filter((person) => person.workspaceRole !== "OWNER");
    for (const person of peopleOtherThanOwner) {
        const memberRequest: AdminWorkspaceMemberAddRequest = {accountId: person.accountId, role: person.workspaceRole};
        await admin.send<BaseResponse>("POST", `v1/admin/workspace/${workspace.workspaceId}/member`, memberRequest);
    }
};

const TEAM_ROLE_BY_WORKSPACE_ROLE: Record<WorkspaceAccountRoleType, TeamMemberRoleType> = {
    OWNER: "ADMIN",
    ADMIN: "ADMIN",
    MEMBER: "MEMBER",
    GUEST: "GUEST"
};

const retrieveTeamMemberAccountIds = async (owner: JinearSession, teamId: string): Promise<Set<string>> => {
    const teamMembers = await retrieveAllPages(async (page) => {
        const response = await owner.send<TeamMemberListingResponse>("GET", `v1/team/member/list/${teamId}?page=${page}`);
        return response.data;
    });
    return new Set(teamMembers.map((teamMember) => teamMember.accountId));
};

const retrieveTeamsThatSyncWithWorkspace = async (owner: JinearSession, workspace: WorkspaceDto): Promise<TeamDto[]> => {
    const response = await owner.send<TeamListingResponse>("GET", `v1/team/from-workspace/${workspace.workspaceId}`);
    return response.data.filter((team) => team.joinMethod === "SYNC_MEMBERS_WITH_WORKSPACE");
};

const addMissingPeopleToTeam = async ({admin}: SeedContext, owner: JinearSession, team: TeamDto, people: SeededPerson[]) => {
    const memberAccountIds = await retrieveTeamMemberAccountIds(owner, team.teamId);
    const missingPeople = people.filter((person) => !memberAccountIds.has(person.accountId));
    for (const person of missingPeople) {
        const memberRequest: AdminTeamMemberAddRequest = {
            accountId: person.accountId,
            role: TEAM_ROLE_BY_WORKSPACE_ROLE[person.workspaceRole]
        };
        await admin.send<BaseResponse>("POST", `v1/admin/team/${team.teamId}/member`, memberRequest);
    }
};

const seededTeamOf = ({teamId, name, username, tag}: TeamDto): SeededTeam => ({teamId, name, username, tag});

// jinear-core syncs a team with the workspace only when the team is created, not when a member joins the workspace later.
const addPeopleToCompanyTeam = async (context: SeedContext, owner: JinearSession, workspace: WorkspaceDto, people: SeededPerson[]): Promise<SeededTeam> => {
    const [companyTeam] = await retrieveTeamsThatSyncWithWorkspace(owner, workspace);
    if (!companyTeam) {
        throw new Error("jinear-core did not create the default team of the workspace.");
    }
    await addMissingPeopleToTeam(context, owner, companyTeam, people);
    return seededTeamOf(companyTeam);
};

const createTeam = async (scenario: Scenario, owner: JinearSession, workspace: WorkspaceDto, team: ScenarioTeam): Promise<SeededTeam> => {
    const teamRequest: TeamInitializeRequest = {
        workspaceId: workspace.workspaceId,
        name: team.name,
        username: team.username,
        tag: team.tag,
        visibility: "VISIBLE",
        joinMethod: "FROM_TEAM_ADMIN",
        taskVisibility: "VISIBLE_TO_ALL_TEAM_MEMBERS",
        locale: scenario.locale
    };
    const response = await owner.send<TeamResponse>("POST", "v1/team", teamRequest);
    return seededTeamOf(response.data);
};

const addPeopleToTeam = async ({admin}: SeedContext, seededTeam: SeededTeam, team: ScenarioTeam, people: SeededPerson[]) => {
    for (const member of team.members) {
        const memberRequest: AdminTeamMemberAddRequest = {
            accountId: personWithRole(people, member.role).accountId,
            role: member.teamRole
        };
        await admin.send<BaseResponse>("POST", `v1/admin/team/${seededTeam.teamId}/member`, memberRequest);
    }
};

const createTeamsWithMembers = async (context: SeedContext, owner: JinearSession, workspace: WorkspaceDto, people: SeededPerson[]): Promise<SeededTeam[]> => {
    const seededTeams: SeededTeam[] = [];
    for (const team of context.scenario.teams) {
        const seededTeam = await createTeam(context.scenario, owner, workspace, team);
        await addPeopleToTeam(context, seededTeam, team, people);
        seededTeams.push(seededTeam);
    }
    return seededTeams;
};

export const seedWorkspace = async (
    apiUrl: string,
    adminEmail: string,
    adminPassword: string,
    scenario: Scenario,
    company: Company
): Promise<SeededWorkspace> => {
    const admin = await logIn(apiUrl, adminEmail, adminPassword, scenario.locale);
    const context: SeedContext = {apiUrl, scenario, company, admin};
    await stopIfCompanyIsAlreadyOnInstance(context);
    await skipTour(admin);
    const people = await createPeople(context);
    console.log(`Created ${people.length} people: ${people.map((person) => person.username).join(", ")}.`);
    const sessionsByRole = await logInAsEachPerson(context, people);
    await stopMailAndKeepInboxNotifications(sessionsByRole);
    await closeFirstLoginModals(sessionsByRole, people);
    const owner = sessionOf(sessionsByRole, ownerOf(people));
    const workspace = await createWorkspace(context, people);
    await addPeopleToWorkspace(context, workspace, people);
    const companyTeam = await addPeopleToCompanyTeam(context, owner, workspace, people);
    console.log(`Created the workspace ${workspace.username} with ${people.length} members.`);
    const teams = await createTeamsWithMembers(context, owner, workspace, people);
    console.log(`Created ${teams.length} teams: ${teams.map((team) => team.name).join(", ")}.`);
    const result: SeedResult = {
        apiUrl,
        workspace: {workspaceId: workspace.workspaceId, title: workspace.title, handle: workspace.username},
        people,
        companyTeam,
        teams
    };
    return {result, admin, sessionsByRole};
};
