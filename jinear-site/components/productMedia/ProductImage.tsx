"use client";

import { useRef } from "react";
import { LuMaximize2, LuX } from "react-icons/lu";
import {
  PRODUCT_MEDIA_DISPLAY_HEIGHT,
  PRODUCT_MEDIA_DISPLAY_WIDTH,
  PRODUCT_PHONE_IMAGE_WIDTHS,
  PRODUCT_PHONE_MEDIA_DISPLAY_HEIGHT,
  PRODUCT_PHONE_MEDIA_DISPLAY_WIDTH,
  PRODUCT_PHONE_MEDIA_QUERY,
  type ProductImageFormat,
  productImageFallbackUrlOf,
  productImageSourceSetOf,
} from "@/lib/productMedia";
import styles from "./ProductMedia.module.scss";

const LIGHTBOX_IMAGE_SIZES = "100vw";

const PHONE_IMAGE_FORMATS: ProductImageFormat[] = ["avif", "webp"];

const PhoneImageSource = ({ phoneImageName, format, sizes }: { phoneImageName: string; format: ProductImageFormat; sizes: string }) => (
  <source
    media={PRODUCT_PHONE_MEDIA_QUERY}
    type={`image/${format}`}
    srcSet={productImageSourceSetOf(phoneImageName, format, PRODUCT_PHONE_IMAGE_WIDTHS)}
    sizes={sizes}
    width={PRODUCT_PHONE_MEDIA_DISPLAY_WIDTH}
    height={PRODUCT_PHONE_MEDIA_DISPLAY_HEIGHT}
  />
);

interface ProductPictureProps {
  imageName: string;
  phoneImageName?: string;
  alt: string;
  sizes: string;
  imageClassName: string;
}

const ProductPicture = ({ imageName, phoneImageName, alt, sizes, imageClassName }: ProductPictureProps) => (
  <picture>
    {phoneImageName &&
      PHONE_IMAGE_FORMATS.map((format) => (
        <PhoneImageSource key={format} phoneImageName={phoneImageName} format={format} sizes={sizes} />
      ))}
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
  phoneImageName?: string;
  alt: string;
  sizes: string;
  zoomButtonClassName?: string;
}

const ProductImage = ({ imageName, phoneImageName, alt, sizes, zoomButtonClassName }: ProductImageProps) => {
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
        <ProductPicture
          imageName={imageName}
          phoneImageName={phoneImageName}
          alt={alt}
          sizes={sizes}
          imageClassName={styles.media}
        />
        <span className={styles.zoomHint} aria-hidden="true">
          <LuMaximize2 />
        </span>
      </button>
      <dialog ref={lightboxRef} className={styles.lightbox} onClick={closeLightbox} aria-label={alt}>
        <button type="button" className={styles.lightboxClose} onClick={closeLightbox} aria-label="Close the larger view">
          <LuX />
        </button>
        <ProductPicture
          imageName={imageName}
          phoneImageName={phoneImageName}
          alt={alt}
          sizes={LIGHTBOX_IMAGE_SIZES}
          imageClassName={styles.lightboxImage}
        />
      </dialog>
    </>
  );
};

export default ProductImage;
