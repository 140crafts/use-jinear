import type {AppIconEnumType} from "@/be/jinear-core";
import React from "react";
import type {IconType} from "react-icons/lib";
import {ICON_MAP} from "./iconMap";

interface CustomIconProps {
    icon?: AppIconEnumType | null;
    hexColorWithoutHash?: string | null;
    fallbackIcon: IconType;
    size?: number;
    className?: string;
}

const CustomIcon: React.FC<CustomIconProps> = ({
                                                   icon,
                                                   hexColorWithoutHash,
                                                   fallbackIcon,
                                                   size,
                                                   className
                                               }) => {
    const iconOfKnownName = icon ? ICON_MAP[icon] : undefined;
    const Icon = iconOfKnownName ?? fallbackIcon;
    const color = hexColorWithoutHash ? `#${hexColorWithoutHash}` : undefined;

    return <Icon size={size} color={color} className={className}/>;
};

export default CustomIcon;
