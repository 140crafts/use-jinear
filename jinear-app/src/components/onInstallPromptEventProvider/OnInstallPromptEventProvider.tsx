import React, {createContext, useContext, useEffect, useMemo, useState} from "react";
import Logger from "@/util/logger";

interface BeforeInstallPromptEvent extends Event {
    prompt: () => Promise<{outcome: "accepted" | "dismissed"}>;
}

interface InstallPrompt {
    isInstallPromptAvailable: boolean;
    showInstallPrompt: () => Promise<boolean>;
}

interface OnInstallPromptEventProviderProps {
    children: React.ReactNode | React.ReactNode[];
}

const InstallPromptContext = createContext<InstallPrompt>({
    isInstallPromptAvailable: false,
    showInstallPrompt: async () => false
});

export const useInstallPrompt = () => useContext(InstallPromptContext);

const logger = Logger("OnInstallPromptEventProvider");

const OnInstallPromptEventProvider: React.FC<OnInstallPromptEventProviderProps> = ({children}) => {
    const [installPromptEvent, setInstallPromptEvent] = useState<BeforeInstallPromptEvent | null>(null);

    useEffect(() => {
        const keepInstallPromptEvent = (event: Event) => {
            event.preventDefault();
            setInstallPromptEvent(event as BeforeInstallPromptEvent);
        };
        const clearInstallPromptEvent = () => setInstallPromptEvent(null);

        window.addEventListener("beforeinstallprompt", keepInstallPromptEvent);
        window.addEventListener("appinstalled", clearInstallPromptEvent);
        return () => {
            window.removeEventListener("beforeinstallprompt", keepInstallPromptEvent);
            window.removeEventListener("appinstalled", clearInstallPromptEvent);
        };
    }, []);

    const installPrompt = useMemo<InstallPrompt>(() => ({
        isInstallPromptAvailable: installPromptEvent != null,
        showInstallPrompt: async () => {
            if (!installPromptEvent) {
                return false;
            }
            try {
                const {outcome} = await installPromptEvent.prompt();
                return outcome == "accepted";
            } catch (error) {
                logger.error({message: "The install prompt could not be shown.", error});
                return false;
            } finally {
                // The browser accepts only one prompt() call per event.
                setInstallPromptEvent(null);
            }
        }
    }), [installPromptEvent]);

    return <InstallPromptContext.Provider value={installPrompt}>{children}</InstallPromptContext.Provider>;
};

export default OnInstallPromptEventProvider;
