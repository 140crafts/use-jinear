"use client";

import { useRef } from "react";
import { LuMaximize2, LuX } from "react-icons/lu";
import {
  PRODUCT_MEDIA_DISPLAY_HEIGHT,
  PRODUCT_MEDIA_DISPLAY_WIDTH,
  productImageFallbackUrlOf,
  productImageSourceSetOf,
} from "@/lib/productMedia";
import styles from "./ProductMedia.module.scss";

const LIGHTBOX_IMAGE_SIZES = "100vw";

interface ProductPictureProps {
  imageName: string;
  alt: string;
  sizes: string;
  imageClassName: string;
}

const ProductPicture = ({ imageName, alt, sizes, imageClassName }: ProductPictureProps) => (
  <picture>
    <source type="image/avif" srcSet={productImageSourceSetOf(imageName, "avif")} sizes={sizes} />
    <source type="image/webp" srcSet={productImageSourceSetOf(imageName, "webp")} sizes={sizes} />
    <img
      className={imageClassName}
      src={productImageFallbackUrlOf(imageName)}
      alt={alt}
      width={PRODUCT_MEDIA_DISPLAY_WIDTH}
      height={PRODUCT_MEDIA_DISPLAY_HEIGHT}
      loading="lazy"
      decoding="async"
    />
  </picture>
);

interface ProductImageProps {
  imageName: string;
  alt: string;
  sizes: string;
  zoomButtonClassName?: string;
}

const ProductImage = ({ imageName, alt, sizes, zoomButtonClassName }: ProductImageProps) => {
  const lightboxRef = useRef<HTMLDialogElement>(null);
  const openLightbox = () => lightboxRef.current?.showModal();
  const closeLightbox = () => lightboxRef.current?.close();

  return (
    <>
      <button
        type="button"
        className={zoomButtonClassName ? `${styles.zoomButton} ${zoomButtonClassName}` : styles.zoomButton}
        onClick={openLightbox}
        aria-label={`Open a larger view: ${alt}`}
      >
        <ProductPicture imageName={imageName} alt={alt} sizes={sizes} imageClassName={styles.media} />
        <span className={styles.zoomHint} aria-hidden="true">
          <LuMaximize2 />
        </span>
      </button>
      <dialog ref={lightboxRef} className={styles.lightbox} onClick={closeLightbox} aria-label={alt}>
        <button type="button" className={styles.lightboxClose} onClick={closeLightbox} aria-label="Close the larger view">
          <LuX />
        </button>
        <ProductPicture imageName={imageName} alt={alt} sizes={LIGHTBOX_IMAGE_SIZES} imageClassName={styles.lightboxImage} />
      </dialog>
    </>
  );
};

export default ProductImage;
