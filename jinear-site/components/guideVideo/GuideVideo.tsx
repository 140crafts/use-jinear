import { guideVideoPosterUrlOf, guideVideoUrlOf } from "@/lib/guides";
import styles from "./GuideVideo.module.scss";

const GUIDE_VIDEO_WIDTH = 1920;
const GUIDE_VIDEO_HEIGHT = 1080;

interface GuideVideoProps {
  videoName: string;
  title: string;
}

const GuideVideo = ({ videoName, title }: GuideVideoProps) => (
  <video
    className={styles.video}
    src={guideVideoUrlOf(videoName)}
    poster={guideVideoPosterUrlOf(videoName)}
    width={GUIDE_VIDEO_WIDTH}
    height={GUIDE_VIDEO_HEIGHT}
    aria-label={title}
    preload="none"
    controls
    playsInline
  />
);

export default GuideVideo;
