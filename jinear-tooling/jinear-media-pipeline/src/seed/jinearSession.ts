import type {AuthResponse, BaseResponse, LocaleType, LoginWithPasswordRequest} from "@jinear-core/types";

export type HttpMethod = "GET" | "POST" | "PUT" | "DELETE";

export interface JinearSession {
    email: string;
    token: string;
    send: <TResponse>(method: HttpMethod, path: string, body?: unknown) => Promise<TResponse>;
}

export class JinearRequestError extends Error {
    constructor(readonly status: number, readonly errorCode: string | undefined, message: string) {
        super(message);
    }
}

interface PreparedBody {
    headers: Record<string, string>;
    body?: string | FormData;
}

const REQUESTS_PER_MINUTE_PER_ACCOUNT = 90;
const LOGINS_PER_MINUTE_PER_IP = 20;
const RATE_LIMITED_STATUS = 429;
const RATE_LIMITED_RETRY_WAIT_MILLIS = 2_000;
const RATE_LIMITED_MAX_RETRIES = 30;

const sleep = (millis: number) => new Promise((resolve) => setTimeout(resolve, millis));

const createThrottle = (requestsPerMinute: number) => {
    const minimumGapMillis = Math.ceil(60_000 / requestsPerMinute);
    let nextAllowedAt = 0;
    return async () => {
        const now = Date.now();
        const waitMillis = nextAllowedAt - now;
        nextAllowedAt = Math.max(now, nextAllowedAt) + minimumGapMillis;
        if (waitMillis > 0) {
            await sleep(waitMillis);
        }
    };
};

const waitForLoginTurn = createThrottle(LOGINS_PER_MINUTE_PER_IP);

const preparedBodyOf = (body: unknown): PreparedBody => {
    if (body === undefined || body instanceof FormData) {
        return {headers: {}, body};
    }
    return {headers: {"Content-Type": "application/json"}, body: JSON.stringify(body)};
};

const withToken = (preparedBody: PreparedBody, token: string | null): PreparedBody =>
    token === null ? preparedBody : {...preparedBody, headers: {...preparedBody.headers, Authorization: `Bearer ${token}`}};

const parseBodyOrNull = (text: string): Partial<BaseResponse> | null => {
    if (text.length === 0) {
        return null;
    }
    try {
        return JSON.parse(text);
    } catch {
        return null;
    }
};

const readResponse = async <TResponse>(method: HttpMethod, path: string, response: Response): Promise<TResponse> => {
    const text = await response.text();
    const body = parseBodyOrNull(text);
    if (!response.ok) {
        const reason = body?.consumerErrorMessage || body?.errorCode || text.slice(0, 300);
        throw new JinearRequestError(response.status, body?.errorCode, `${method} ${path} failed with ${response.status}: ${reason}`);
    }
    return body as TResponse;
};

const sendRequest = async <TResponse>(
    apiUrl: string,
    waitForTurn: () => Promise<void>,
    method: HttpMethod,
    path: string,
    preparedBody: PreparedBody
): Promise<TResponse> => {
    const url = new URL(path, `${apiUrl.replace(/\/+$/, "")}/`);
    for (let attempt = 0; ; attempt += 1) {
        await waitForTurn();
        const response = await fetch(url, {method, headers: preparedBody.headers, body: preparedBody.body});
        const rateLimitedAndCanRetry = response.status === RATE_LIMITED_STATUS && attempt < RATE_LIMITED_MAX_RETRIES;
        if (!rateLimitedAndCanRetry) {
            return readResponse<TResponse>(method, path, response);
        }
        await sleep(RATE_LIMITED_RETRY_WAIT_MILLIS);
    }
};

export const logIn = async (apiUrl: string, email: string, password: string, locale: LocaleType): Promise<JinearSession> => {
    const loginRequest: LoginWithPasswordRequest = {email, password, locale};
    const authResponse = await sendRequest<AuthResponse>(apiUrl, waitForLoginTurn, "POST", "v1/auth/password/email", preparedBodyOf(loginRequest));
    const token = authResponse.token;
    const waitForAccountTurn = createThrottle(REQUESTS_PER_MINUTE_PER_ACCOUNT);
    return {
        email,
        token,
        send: (method, path, body) => sendRequest(apiUrl, waitForAccountTurn, method, path, withToken(preparedBodyOf(body), token))
    };
};

export const putToPresignedUrl = async (presignedUrl: string, contentType: string, bytes: Uint8Array) => {
    const response = await fetch(presignedUrl, {method: "PUT", headers: {"Content-Type": contentType}, body: new Uint8Array(bytes)});
    if (!response.ok) {
        const text = await response.text();
        throw new Error(`The file upload to the storage failed with ${response.status}: ${text.slice(0, 300)}`);
    }
};
