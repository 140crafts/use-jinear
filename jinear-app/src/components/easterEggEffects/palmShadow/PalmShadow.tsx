import {useThemeSettings} from "@/components/themeProvider/ThemeProvider";
import React from "react";
import styles from "./PalmShadow.module.css";

interface PalmFrond {
    angle: number;
    length: number;
    droop: number;
}

const LIGHT_MASK_ID = "palm-shadow-light-mask";
const BLUR_FILTER_ID = "palm-shadow-blur";
const LEAFLETS_PER_SIDE = 26;
const LEAFLET_WIDTH_RATIO = 0.06;
const CROWN = {x: 1480, y: -60};
const FRONDS: PalmFrond[] = [
    {angle: 172, length: 900, droop: 230},
    {angle: 146, length: 1040, droop: 170},
    {angle: 117, length: 900, droop: 90},
    {angle: 88, length: 700, droop: 20},
];

const toRadians = (degrees: number) => degrees * Math.PI / 180;

const leafletPath = (startX: number, startY: number, direction: number, length: number) => {
    const alongX = Math.cos(direction) * length;
    const alongY = Math.sin(direction) * length;
    return `M${startX} ${startY}`
        + `Q${startX + alongX * 0.45 - alongY * LEAFLET_WIDTH_RATIO} ${startY + alongY * 0.45 + alongX * LEAFLET_WIDTH_RATIO} ${startX + alongX} ${startY + alongY}`
        + `Q${startX + alongX * 0.45 + alongY * LEAFLET_WIDTH_RATIO} ${startY + alongY * 0.45 - alongX * LEAFLET_WIDTH_RATIO} ${startX} ${startY}Z`;
};

const frondPath = ({angle, length, droop}: PalmFrond) => {
    const direction = toRadians(angle);
    const pointAt = (progress: number) => ({
        x: CROWN.x + Math.cos(direction) * length * progress,
        y: CROWN.y + Math.sin(direction) * length * progress + droop * progress * progress,
    });
    const leaflets = Array.from({length: LEAFLETS_PER_SIDE}, (_, index) => {
        const progress = 0.12 + 0.88 * index / (LEAFLETS_PER_SIDE - 1);
        const {x, y} = pointAt(progress);
        const stemDirection = Math.atan2(Math.sin(direction) * length + 2 * droop * progress, Math.cos(direction) * length);
        const leafletLength = length * 0.34 * Math.sin(Math.PI * (0.2 + 0.68 * progress));
        const spread = toRadians(58 - 30 * progress);
        return leafletPath(x, y, stemDirection - spread, leafletLength) + leafletPath(x, y, stemDirection + spread, leafletLength);
    });
    const middle = pointAt(0.5);
    const tip = pointAt(1);
    const controlX = 2 * middle.x - (CROWN.x + tip.x) / 2;
    const controlY = 2 * middle.y - (CROWN.y + tip.y) / 2;
    const stem = `M${CROWN.x - 7} ${CROWN.y}Q${controlX} ${controlY} ${tip.x} ${tip.y}Q${controlX + 6} ${controlY + 6} ${CROWN.x + 7} ${CROWN.y}Z`;
    return stem + leaflets.join("");
};

const FROND_PATHS = FRONDS.map(frondPath);

const PalmShadow: React.FC = () => {
    const {theme} = useThemeSettings();
    const fronds = FROND_PATHS.map((path, index) => <path key={index} d={path}/>);

    return (
        <svg className={styles.palm} viewBox={"0 0 1600 1000"} preserveAspectRatio={"xMaxYMin slice"}>
            <filter id={BLUR_FILTER_ID} filterUnits={"userSpaceOnUse"} x={-400} y={-400} width={2400} height={1800}>
                <feGaussianBlur stdDeviation={3}/>
            </filter>
            {theme.appearance == "light" ?
                <g className={styles.shadow} filter={`url(#${BLUR_FILTER_ID})`}>{fronds}</g> :
                <>
                    <mask id={LIGHT_MASK_ID} maskUnits={"userSpaceOnUse"} x={-400} y={-400} width={2400} height={1800}>
                        <rect x={-400} y={-400} width={2400} height={1800} fill={"white"}/>
                        <g fill={"black"} filter={`url(#${BLUR_FILTER_ID})`}>{fronds}</g>
                    </mask>
                    <rect className={styles.light} x={-400} y={-400} width={2400} height={1800} mask={`url(#${LIGHT_MASK_ID})`}/>
                </>}
        </svg>
    );
};

export default PalmShadow;
