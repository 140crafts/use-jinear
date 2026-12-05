export interface DemoDay {
    workdays: number;
    hour?: number;
}

const DAY_MILLIS = 24 * 60 * 60 * 1000;
const HOUR_MILLIS = 60 * 60 * 1000;
const ALL_DAY_HOUR_UTC = 12;
const SATURDAY = 6;
const SUNDAY = 0;

export const day = (workdays: number, hour?: number): DemoDay => ({workdays, hour});

const isWeekend = (dayStartMillis: number) => {
    const weekDay = new Date(dayStartMillis).getUTCDay();
    return weekDay === SATURDAY || weekDay === SUNDAY;
};

const startOfTodayUtc = (now: Date) => Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate());

const addWorkdays = (dayStartMillis: number, workdays: number) => {
    const step = workdays < 0 ? -DAY_MILLIS : DAY_MILLIS;
    let remaining = Math.abs(workdays);
    let current = dayStartMillis;
    while (remaining > 0) {
        current += step;
        if (!isWeekend(current)) {
            remaining -= 1;
        }
    }
    return current;
};

export const dateOf = (now: Date, demoDay: DemoDay): Date => {
    const dayStartMillis = addWorkdays(startOfTodayUtc(now), demoDay.workdays);
    return new Date(dayStartMillis + (demoDay.hour ?? ALL_DAY_HOUR_UTC) * HOUR_MILLIS);
};

export const hasTimeOfDay = (demoDay: DemoDay | undefined) => demoDay?.hour !== undefined;
