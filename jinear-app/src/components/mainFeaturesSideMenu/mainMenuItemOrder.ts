export const DEFAULT_MAIN_MENU_ITEM_ORDER = ["calendar", "tasks", "notes", "files", "search"] as const;

export type MainMenuItemKey = typeof DEFAULT_MAIN_MENU_ITEM_ORDER[number];

const isMainMenuItemKey = (key: unknown): key is MainMenuItemKey =>
    (DEFAULT_MAIN_MENU_ITEM_ORDER as readonly unknown[]).includes(key);

export const resolveMainMenuItemOrder = (savedOrder: readonly unknown[] | undefined): MainMenuItemKey[] => {
    const knownSavedKeys = Array.isArray(savedOrder) ? savedOrder.filter(isMainMenuItemKey) : [];
    const resolvedOrder: MainMenuItemKey[] = [...new Set(knownSavedKeys)];
    DEFAULT_MAIN_MENU_ITEM_ORDER.forEach((key, defaultIndex) => {
        if (!resolvedOrder.includes(key)) {
            resolvedOrder.splice(Math.min(defaultIndex, resolvedOrder.length), 0, key);
        }
    });
    return resolvedOrder;
};

export const moveMainMenuItem = (order: readonly MainMenuItemKey[], fromIndex: number, toIndex: number): MainMenuItemKey[] => {
    const movedOrder = [...order];
    const [movedKey] = movedOrder.splice(fromIndex, 1);
    movedOrder.splice(toIndex, 0, movedKey);
    return movedOrder;
};

export const isDefaultMainMenuItemOrder = (order: readonly MainMenuItemKey[]) =>
    order.every((key, index) => key == DEFAULT_MAIN_MENU_ITEM_ORDER[index]);
