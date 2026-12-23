import type {IconType} from "react-icons/lib";
import {LuBot} from "react-icons/lu";
import {RiClaudeFill, RiGeminiFill, RiOpenaiFill, RiPerplexityFill} from "react-icons/ri";
import {VscCopilot, VscVscode} from "react-icons/vsc";

interface KnownClient {
    icon: IconType;
    namePattern: RegExp;
    domains: string[];
}

const KNOWN_CLIENTS: KnownClient[] = [
    {icon: RiClaudeFill, namePattern: /^claude\b/i, domains: ["claude.ai", "claude.com", "anthropic.com"]},
    {icon: RiOpenaiFill, namePattern: /^(chatgpt|openai|codex)\b/i, domains: ["chatgpt.com", "openai.com"]},
    {icon: RiGeminiFill, namePattern: /^gemini\b/i, domains: ["gemini.google.com"]},
    {icon: RiPerplexityFill, namePattern: /^perplexity\b/i, domains: ["perplexity.ai"]},
    {icon: VscVscode, namePattern: /^(visual studio code|vs ?code)\b/i, domains: ["vscode.dev"]},
    {icon: VscCopilot, namePattern: /^(github |microsoft )?copilot\b/i, domains: ["copilot.microsoft.com"]}
];

const HOST_PATTERN = /^[a-z0-9-]+(\.[a-z0-9-]+)+$/i;

const isHostOfDomain = (host: string, domain: string) => host == domain || host.endsWith(`.${domain}`);

export const retrieveIconOfConnectedClient = (clientNameOrHost: string): IconType => {
    const nameOrHost = clientNameOrHost.trim().toLowerCase();
    const knownClient = HOST_PATTERN.test(nameOrHost)
        ? KNOWN_CLIENTS.find(({domains}) => domains.some((domain) => isHostOfDomain(nameOrHost, domain)))
        : KNOWN_CLIENTS.find(({namePattern}) => namePattern.test(nameOrHost));
    return knownClient?.icon ?? LuBot;
};
