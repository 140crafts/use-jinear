import {randomBytes} from "node:crypto";
import type {
    AccountDto,
    AccountRetrieveResponse,
    AccountTourStateUpdateRequest,
    AdminAccountCreateRequest,
    AdminAccountListingResponse,
    AdminProjectMemberAddRequest,
    AdminWorkspaceInitializeRequest,
    AdminWorkspaceListingResponse,
    AdminWorkspaceMemberAddRequest,
    BaseResponse,
    PageDto,
    SetCommunicationPermissionsRequest,
    ProjectDto,
    ProjectIconAndIconColorChangeRequest,
    ProjectInitializeRequest,
    ProjectListingResponse,
    ProjectMemberListingResponse,
    ProjectMemberRoleType,
    ProjectResponse,
    UpdatePasswordRequest,
    WorkspaceAccountRoleType,
    WorkspaceBaseResponse,
    WorkspaceDto
} from "@jinear-core/types";
import type {Company, CompanyPerson} from "./company";
import type {DemoFile} from "./content/demoFiles";
import {JinearRequestError, type JinearSession, logIn} from "./jinearSession";
import type {PersonRole, Scenario, ScenarioProject} from "./scenario";

export interface SeededPerson extends CompanyPerson {
    password: string;
    accountId: string;
}

export interface SeededProject {
    projectId: string;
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
    companyProject: SeededProject;
    projects: SeededProject[];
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
        throw new Error(`A project in the scenario uses the role ${role}, but no person has that role.`);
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

const PROJECT_ROLE_BY_WORKSPACE_ROLE: Record<WorkspaceAccountRoleType, ProjectMemberRoleType> = {
    OWNER: "ADMIN",
    ADMIN: "ADMIN",
    MEMBER: "MEMBER",
    GUEST: "GUEST"
};

const retrieveProjectMemberAccountIds = async (owner: JinearSession, projectId: string): Promise<Set<string>> => {
    const projectMembers = await retrieveAllPages(async (page) => {
        const response = await owner.send<ProjectMemberListingResponse>("GET", `v1/project/member/list/${projectId}?page=${page}`);
        return response.data;
    });
    return new Set(projectMembers.map((projectMember) => projectMember.accountId));
};

const retrieveProjectsThatSyncWithWorkspace = async (owner: JinearSession, workspace: WorkspaceDto): Promise<ProjectDto[]> => {
    const response = await owner.send<ProjectListingResponse>("GET", `v1/project/from-workspace/${workspace.workspaceId}`);
    return response.data.filter((project) => project.joinMethod === "SYNC_MEMBERS_WITH_WORKSPACE");
};

const addMissingPeopleToProject = async ({admin}: SeedContext, owner: JinearSession, project: ProjectDto, people: SeededPerson[]) => {
    const memberAccountIds = await retrieveProjectMemberAccountIds(owner, project.projectId);
    const missingPeople = people.filter((person) => !memberAccountIds.has(person.accountId));
    for (const person of missingPeople) {
        const memberRequest: AdminProjectMemberAddRequest = {
            accountId: person.accountId,
            role: PROJECT_ROLE_BY_WORKSPACE_ROLE[person.workspaceRole]
        };
        await admin.send<BaseResponse>("POST", `v1/admin/project/${project.projectId}/member`, memberRequest);
    }
};

const seededProjectOf = ({projectId, name, username, tag}: ProjectDto): SeededProject => ({projectId, name, username, tag});

// jinear-core syncs a project with the workspace only when the project is created, not when a member joins the workspace later.
const addPeopleToCompanyProject = async (context: SeedContext, owner: JinearSession, workspace: WorkspaceDto, people: SeededPerson[]): Promise<SeededProject> => {
    const [companyProject] = await retrieveProjectsThatSyncWithWorkspace(owner, workspace);
    if (!companyProject) {
        throw new Error("jinear-core did not create the default project of the workspace.");
    }
    await addMissingPeopleToProject(context, owner, companyProject, people);
    return seededProjectOf(companyProject);
};

const uploadProjectImage = async (owner: JinearSession, projectId: string, imageType: "profile-picture" | "cover-image", image: DemoFile) => {
    const formData = new FormData();
    formData.append("file", new Blob([new Uint8Array(image.bytes)], {type: image.contentType}), image.fileName);
    await owner.send<BaseResponse>("POST", `v1/project/media/${projectId}/${imageType}`, formData);
};

const COMPANY_PROJECT_IMAGE_KEY = "appIcon";

const requireDemoFile = (demoFiles: Map<string, DemoFile>, key: string): DemoFile => {
    const demoFile = demoFiles.get(key);
    if (!demoFile) {
        throw new Error(`There is no demo file ${key}.`);
    }
    return demoFile;
};

const createProject = async (scenario: Scenario, owner: JinearSession, workspace: WorkspaceDto, project: ScenarioProject): Promise<SeededProject> => {
    const projectRequest: ProjectInitializeRequest = {
        workspaceId: workspace.workspaceId,
        name: project.name,
        username: project.username,
        tag: project.tag,
        visibility: "VISIBLE",
        joinMethod: "FROM_PROJECT_ADMIN",
        taskVisibility: "VISIBLE_TO_ALL_PROJECT_MEMBERS",
        locale: scenario.locale
    };
    const response = await owner.send<ProjectResponse>("POST", "v1/project", projectRequest);
    const iconRequest: ProjectIconAndIconColorChangeRequest = {icon: project.icon, iconColor: project.iconColor};
    await owner.send<BaseResponse>("PUT", `v1/project/${response.data.projectId}/icon`, iconRequest);
    return seededProjectOf(response.data);
};

const addPeopleToProject = async ({admin}: SeedContext, seededProject: SeededProject, project: ScenarioProject, people: SeededPerson[]) => {
    for (const member of project.members) {
        const memberRequest: AdminProjectMemberAddRequest = {
            accountId: personWithRole(people, member.role).accountId,
            role: member.projectRole
        };
        await admin.send<BaseResponse>("POST", `v1/admin/project/${seededProject.projectId}/member`, memberRequest);
    }
};

const createProjectsWithMembers = async (context: SeedContext, owner: JinearSession, workspace: WorkspaceDto, people: SeededPerson[], demoFiles: Map<string, DemoFile>): Promise<SeededProject[]> => {
    const seededProjects: SeededProject[] = [];
    for (const project of context.scenario.projects) {
        const seededProject = await createProject(context.scenario, owner, workspace, project);
        if (project.coverFileKey) {
            await uploadProjectImage(owner, seededProject.projectId, "cover-image", requireDemoFile(demoFiles, project.coverFileKey));
        }
        await addPeopleToProject(context, seededProject, project, people);
        seededProjects.push(seededProject);
    }
    return seededProjects;
};

export const seedWorkspace = async (
    apiUrl: string,
    adminEmail: string,
    adminPassword: string,
    scenario: Scenario,
    company: Company,
    demoFiles: Map<string, DemoFile>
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
    const companyProject = await addPeopleToCompanyProject(context, owner, workspace, people);
    await uploadProjectImage(owner, companyProject.projectId, "profile-picture", requireDemoFile(demoFiles, COMPANY_PROJECT_IMAGE_KEY));
    console.log(`Created the workspace ${workspace.username} with ${people.length} members.`);
    const projects = await createProjectsWithMembers(context, owner, workspace, people, demoFiles);
    console.log(`Created ${projects.length} projects: ${projects.map((project) => project.name).join(", ")}.`);
    const result: SeedResult = {
        apiUrl,
        workspace: {workspaceId: workspace.workspaceId, title: workspace.title, handle: workspace.username},
        people,
        companyProject,
        projects
    };
    return {result, admin, sessionsByRole};
};
