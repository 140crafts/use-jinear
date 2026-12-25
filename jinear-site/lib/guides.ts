import { GUIDE_MEDIA_URL } from "@/utils/constants";
import { createCollection, type Entry, type EntryFrontmatter, type EntryMeta } from "./content";

export interface GuideFrontmatter extends EntryFrontmatter {
  order: number;
  videoName?: string;
}

export type GuideMeta = EntryMeta<GuideFrontmatter>;
export type Guide = Entry<GuideFrontmatter>;

const guides = createCollection<GuideFrontmatter>("guides");

const byGuideOrder = (left: GuideMeta, right: GuideMeta) => left.order - right.order;

export const getGuide = guides.getEntry;
export const getPublishedGuideSlugs = guides.getPublishedSlugs;
export const getAllGuides = (): GuideMeta[] => guides.getAll().sort(byGuideOrder);
export const getAllGuidesWithContent = (): Guide[] => guides.getAllWithContent().sort(byGuideOrder);
export const guideVideoUrlOf = (videoName: string) => `${GUIDE_MEDIA_URL}/${videoName}.mp4`;
export const guideVideoPosterUrlOf = (videoName: string) => `${GUIDE_MEDIA_URL}/${videoName}-poster.webp`;
