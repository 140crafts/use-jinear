import cn from "classnames";
import React from "react";
import styles from "./Snow.module.css";

interface SnowLayer {
    id: string;
    className: string;
    tileWidth: number;
    tileHeight: number;
    flakeCount: number;
    minRadius: number;
    maxRadius: number;
}

const LAYERS: SnowLayer[] = [
    {id: "snow-far", className: styles.farLayer, tileWidth: 610, tileHeight: 430, flakeCount: 34, minRadius: 0.75, maxRadius: 1.5},
    {id: "snow-middle", className: styles.middleLayer, tileWidth: 770, tileHeight: 570, flakeCount: 22, minRadius: 1.5, maxRadius: 2.5},
    {id: "snow-near", className: styles.nearLayer, tileWidth: 890, tileHeight: 710, flakeCount: 11, minRadius: 2.5, maxRadius: 4},
];

const randomBetween = (min: number, max: number) => min + Math.random() * (max - min);

const LAYERS_WITH_FLAKES = LAYERS.map(layer => ({
    ...layer,
    flakes: Array.from({length: layer.flakeCount}, () => ({
        x: randomBetween(layer.maxRadius, layer.tileWidth - layer.maxRadius),
        y: randomBetween(layer.maxRadius, layer.tileHeight - layer.maxRadius),
        radius: randomBetween(layer.minRadius, layer.maxRadius),
    })),
}));

const Snow: React.FC = () => (
    <>
        {LAYERS_WITH_FLAKES.map(({id, className, tileWidth, tileHeight, flakes}) => (
            <div key={id} className={cn(styles.layer, className)}>
                <svg
                    className={styles.flakes}
                    style={{"--tile-height": `${tileHeight}px`} as React.CSSProperties}
                >
                    <pattern id={id} width={tileWidth} height={tileHeight} patternUnits={"userSpaceOnUse"}>
                        {flakes.map(({x, y, radius}, index) => <circle key={index} cx={x} cy={y} r={radius}/>)}
                    </pattern>
                    <rect width={"100%"} height={"100%"} fill={`url(#${id})`}/>
                </svg>
            </div>
        ))}
    </>
);

export default Snow;
