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

const IONICONS_CIRCLE_GLYPH_SHARE_OF_ICON_BOX = 416 / 512;
const LUCIDE_GLYPH_SHARE_OF_ICON_BOX = 22 / 24;
const SCALE_THAT_MAKES_LUCIDE_GLYPH_AS_LARGE_AS_IONICONS_CIRCLE_GLYPH =
    IONICONS_CIRCLE_GLYPH_SHARE_OF_ICON_BOX / LUCIDE_GLYPH_SHARE_OF_ICON_BOX;
const STYLE_OF_ICON_FROM_ICON_MAP = {transform: `scale(${SCALE_THAT_MAKES_LUCIDE_GLYPH_AS_LARGE_AS_IONICONS_CIRCLE_GLYPH})`};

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
    const style = iconOfKnownName ? STYLE_OF_ICON_FROM_ICON_MAP : undefined;

    return <Icon size={size} color={color} className={className} style={style}/>;
};

export default CustomIcon;
