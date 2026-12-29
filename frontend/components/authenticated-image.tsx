"use client";

import Image, { ImageProps } from "next/image";
import { useAuth } from "react-oidc-context";
import { useEffect, useState } from "react";

export default function AuthenticatedImage({src, alt, ...rest}: ImageProps) {
  const {user, isAuthenticated} = useAuth();
  const token = isAuthenticated ? user?.access_token : undefined;
  const [image, setImage] = useState<{path:string; url:string}>();
  const path = typeof src === "string" && src.startsWith("/api/photos/") ? src : "";
  useEffect(() => {
    setImage(undefined);
    if (!path || !token) return;
    const controller = new AbortController();
    let url: string | undefined;
    fetch(path, { signal: controller.signal, redirect: "error",
      headers: {Authorization: "Bearer " + token} })
      .then(async response => {
        if (!response.ok) return;
        const blob = await response.blob();
        if (controller.signal.aborted) return;
        url = URL.createObjectURL(blob);
        setImage({path, url});
      }).catch(() => setImage(current => controller.signal.aborted ? current : undefined));
    return () => {
      controller.abort();
      if (url) URL.revokeObjectURL(url);
    };
  }, [path, token]);
  const fallback = "/hero-image.jpg";
  const source = path ? (token && image?.path === path ? image.url : fallback) : src;
  return <Image {...rest} src={source} alt={source === fallback ? "" : alt} unoptimized />;
}
