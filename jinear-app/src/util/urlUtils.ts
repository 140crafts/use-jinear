// import { ReadonlyURLSearchParams } from "next/navigation";

export const createUrl = (pathname: string, params: URLSearchParams) => {
  //| ReadonlyURLSearchParams
  const paramsString = params.toString();
  const queryString = `${paramsString.length ? "?" : ""}${paramsString}`;

  return `${pathname}${queryString}`;
};

export const ensureStartsWith = (stringToCheck: string, startsWith: string) =>
  stringToCheck.startsWith(startsWith) ? stringToCheck : `${startsWith}${stringToCheck}`;

export const toAppPath = (url: string) => {
  const {pathname, search, hash} = new URL(url, window.location.origin);
  return `${pathname}${search}${hash}`;
};
