import {createHash, randomBytes} from "node:crypto";
import {readFile, writeFile} from "node:fs/promises";
import {join} from "node:path";
import type {DemoLogin} from "../browser/demoBrowser";
import {OUT_FOLDER, type PipelineProfile} from "../pipelineEnvironment";
import {logIn} from "../seed/jinearSession";

export interface McpToolDefinition {
    name: string;
    description: string;
    inputSchema: unknown;
}

export interface McpToolCallResult {
    isError: boolean;
    text: string;
}

export interface McpClient {
    listTools: () => Promise<McpToolDefinition[]>;
    callTool: (toolName: string, toolArguments: Record<string, unknown>) => Promise<McpToolCallResult>;
}

interface StoredMcpAuthorization {
    apiUrl: string;
    accountEmail: string;
    clientId: string;
    accessToken: string;
    expiresAtMillis: number;
}

export interface McpClientIdentity {
    key: string;
    name: string;
    redirectUri: string;
}

const PIPELINE_CLIENT: McpClientIdentity = {key: "", name: "Jinear media pipeline", redirectUri: "http://localhost:8976/callback"};

export const CLAUDE_CLIENT: McpClientIdentity = {key: "claude", name: "Claude", redirectUri: "https://claude.ai/api/mcp/auth_callback"};

const MCP_SCOPES = ["workspace:read", "tasks:read", "tasks:write", "calendar:read", "notes:read", "notes:write", "files:read"];
const TOKEN_EXPIRY_MARGIN_MILLIS = 60_000;

const storedAuthorizationFileOf = (profile: PipelineProfile, client: McpClientIdentity) =>
    join(OUT_FOLDER, `mcp-authorization.${[profile.name, client.key].filter((part) => part.length > 0).join(".")}.json`);

export const mcpCallLogFileOf = (profile: PipelineProfile) => join(OUT_FOLDER, `mcp-calls.${profile.name}.jsonl`);

const base64UrlOf = (bytes: Buffer) => bytes.toString("base64url");

const readJsonOrThrow = async <TBody>(response: Response, description: string): Promise<TBody> => {
    const text = await response.text();
    if (!response.ok) {
        throw new Error(`${description} failed with HTTP ${response.status}: ${text}`);
    }
    return JSON.parse(text) as TBody;
};

const registerClient = async (apiUrl: string, client: McpClientIdentity) => {
    const response = await fetch(`${apiUrl}/v1/oauth/register`, {
        method: "POST",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify({
            client_name: client.name,
            redirect_uris: [client.redirectUri],
            grant_types: ["authorization_code"],
            token_endpoint_auth_method: "none"
        })
    });
    const registration = await readJsonOrThrow<{client_id: string}>(response, "The client registration");
    return registration.client_id;
};

const consentRequestIdOf = async (apiUrl: string, client: McpClientIdentity, clientId: string, codeChallenge: string) => {
    const authorizeUrl = new URL(`${apiUrl}/v1/oauth/authorize`);
    authorizeUrl.search = new URLSearchParams({
        response_type: "code",
        client_id: clientId,
        redirect_uri: client.redirectUri,
        scope: MCP_SCOPES.join(" "),
        state: base64UrlOf(randomBytes(12)),
        code_challenge: codeChallenge,
        code_challenge_method: "S256",
        resource: `${apiUrl}/mcp`
    }).toString();
    const response = await fetch(authorizeUrl, {redirect: "manual"});
    const consentPageUrl = response.headers.get("location");
    const requestId = consentPageUrl ? new URL(consentPageUrl).searchParams.get("request_id") : null;
    if (!requestId) {
        throw new Error(`The authorize request did not redirect to a consent page (HTTP ${response.status}, location ${consentPageUrl}).`);
    }
    return requestId;
};

const authorizationCodeOf = async (apiUrl: string, login: DemoLogin, requestId: string) => {
    const session = await logIn(apiUrl, login.email, login.password, "EN");
    const consent = await session.send<{data: string}>("POST", "v1/oauth/authorize/consent", {requestId, approved: true});
    const code = new URL(consent.data).searchParams.get("code");
    if (!code) {
        throw new Error(`The consent redirect has no code: ${consent.data}`);
    }
    return code;
};

const exchangeCodeForToken = async (apiUrl: string, client: McpClientIdentity, clientId: string, code: string, codeVerifier: string) => {
    const response = await fetch(`${apiUrl}/v1/oauth/token`, {
        method: "POST",
        headers: {"Content-Type": "application/x-www-form-urlencoded"},
        body: new URLSearchParams({grant_type: "authorization_code", code, redirect_uri: client.redirectUri, client_id: clientId, code_verifier: codeVerifier})
    });
    return readJsonOrThrow<{access_token: string; expires_in: number}>(response, "The token exchange");
};

const authorizeNewAccessToken = async (apiUrl: string, client: McpClientIdentity, login: DemoLogin, reusableClientId: string | undefined): Promise<StoredMcpAuthorization> => {
    const clientId = reusableClientId ?? await registerClient(apiUrl, client);
    const codeVerifier = base64UrlOf(randomBytes(32));
    const codeChallenge = base64UrlOf(createHash("sha256").update(codeVerifier).digest());
    const requestId = await consentRequestIdOf(apiUrl, client, clientId, codeChallenge);
    const code = await authorizationCodeOf(apiUrl, login, requestId);
    const token = await exchangeCodeForToken(apiUrl, client, clientId, code, codeVerifier);
    return {apiUrl, accountEmail: login.email, clientId, accessToken: token.access_token, expiresAtMillis: Date.now() + token.expires_in * 1000};
};

const readStoredAuthorizationOrUndefined = async (profile: PipelineProfile, client: McpClientIdentity): Promise<StoredMcpAuthorization | undefined> => {
    try {
        return JSON.parse(await readFile(storedAuthorizationFileOf(profile, client), "utf8")) as StoredMcpAuthorization;
    } catch {
        return undefined;
    }
};

const accessTokenFor = async (profile: PipelineProfile, client: McpClientIdentity, apiUrl: string, login: DemoLogin) => {
    const storedAuthorization = await readStoredAuthorizationOrUndefined(profile, client);
    const storedAuthorizationFitsThisAccount = storedAuthorization?.apiUrl === apiUrl && storedAuthorization.accountEmail === login.email;
    const storedTokenIsFresh = storedAuthorizationFitsThisAccount && storedAuthorization.expiresAtMillis - TOKEN_EXPIRY_MARGIN_MILLIS > Date.now();
    if (storedTokenIsFresh) {
        return storedAuthorization.accessToken;
    }
    const reusableClientId = storedAuthorization?.apiUrl === apiUrl ? storedAuthorization.clientId : undefined;
    const newAuthorization = await authorizeNewAccessToken(apiUrl, client, login, reusableClientId);
    await writeFile(storedAuthorizationFileOf(profile, client), JSON.stringify(newAuthorization, null, 2));
    return newAuthorization.accessToken;
};

interface JsonRpcResponse<TResult> {
    result?: TResult;
    error?: {code: number; message: string};
}

export const openMcpClient = async (profile: PipelineProfile, apiUrl: string, login: DemoLogin, client = PIPELINE_CLIENT): Promise<McpClient> => {
    const accessToken = await accessTokenFor(profile, client, apiUrl, login);
    let nextRequestId = 1;
    const sendJsonRpc = async <TResult>(method: string, params: Record<string, unknown>) => {
        const response = await fetch(`${apiUrl}/mcp`, {
            method: "POST",
            headers: {"Content-Type": "application/json", "Accept": "application/json, text/event-stream", "Authorization": `Bearer ${accessToken}`},
            body: JSON.stringify({jsonrpc: "2.0", id: nextRequestId++, method, params})
        });
        const body = await readJsonOrThrow<JsonRpcResponse<TResult>>(response, `The MCP request ${method}`);
        if (body.error || !body.result) {
            throw new Error(`The MCP request ${method} failed: ${body.error?.message ?? "no result"}`);
        }
        return body.result;
    };
    const listTools = async () => (await sendJsonRpc<{tools: McpToolDefinition[]}>("tools/list", {})).tools;
    const callTool = async (toolName: string, toolArguments: Record<string, unknown>) => {
        const result = await sendJsonRpc<{isError?: boolean; content: {type: string; text?: string}[]}>("tools/call", {name: toolName, arguments: toolArguments});
        const text = result.content.map((part) => part.text ?? "").join("\n");
        return {isError: result.isError === true, text};
    };
    return {listTools, callTool};
};
