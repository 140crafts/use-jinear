import { createCollection, type Entry, type EntryFrontmatter, type EntryMeta } from "./content";

export interface GuideFrontmatter extends EntryFrontmatter {
  order: number;
  videoId?: string;
}

export type GuideMeta = EntryMeta<GuideFrontmatter>;
export type Guide = Entry<GuideFrontmatter>;

const guides = createCollection<GuideFrontmatter>("guides");

const byGuideOrder = (left: GuideMeta, right: GuideMeta) => left.order - right.order;

export const getGuide = guides.getEntry;
export const getPublishedGuideSlugs = guides.getPublishedSlugs;
export const getAllGuides = (): GuideMeta[] => guides.getAll().sort(byGuideOrder);
export const getAllGuidesWithContent = (): Guide[] => guides.getAllWithContent().sort(byGuideOrder);
export const youTubeThumbnailUrlOf = (videoId: string) => `https://img.youtube.com/vi/${videoId}/maxresdefault.jpg`;
