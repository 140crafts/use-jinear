import type {AppIconEnumType} from "@/be/jinear-core";
import React from "react";
import type {IconType} from "react-icons/lib";
import {ICON_MAP} from "./iconMap";

interface CustomIconProps {
    icon?: AppIconEnumType | null;
    hexColorWithoutHash?: string | null;
    fallbackIcon: IconType;
    scaleOfIconFromIconMap?: number;
    size?: number;
    className?: string;
}

const CustomIcon: React.FC<CustomIconProps> = ({
                                                   icon,
                                                   hexColorWithoutHash,
                                                   fallbackIcon,
                                                   scaleOfIconFromIconMap,
                                                   size,
                                                   className
                                               }) => {
    const iconOfKnownName = icon ? ICON_MAP[icon] : undefined;
    const Icon = iconOfKnownName ?? fallbackIcon;
    const color = hexColorWithoutHash ? `#${hexColorWithoutHash}` : undefined;
    const iconIsScaled = iconOfKnownName != null && scaleOfIconFromIconMap != null;
    const style = iconIsScaled ? {transform: `scale(${scaleOfIconFromIconMap})`} : undefined;

    return <Icon size={size} color={color} className={className} style={style}/>;
};

export default CustomIcon;
