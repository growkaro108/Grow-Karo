"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import Image from "next/image";
import { Download, ImageOff, X } from "lucide-react";
import { resolveMediaUrl } from "@/api/apiClient";
import { errorMessage } from "@/components/Message";
import GeneratedBondCertificate, {
  CertificateLoadingState,
} from "./GeneratedBondCertificate";

export default function ImageLightbox({
  bond,
  onClose,
  userData,
  profileLoading,
  profileError,
}) {
  const [downloading, setDownloading] = useState(false);
  const [imgError, setImgError] = useState(false);
  const [imgLoading, setImgLoading] = useState(true);
  const [systemCertificateReady, setSystemCertificateReady] = useState(false);
  const certificateRef = useRef(null);
  const mainImage = resolveMediaUrl(bond.bondImageURL);
  const uploadedPdf = resolveMediaUrl(bond.bondPdfUrl);
  const uploadedImage = imgError ? null : mainImage;
  const canDownload = Boolean(
    uploadedPdf || uploadedImage || (bond.isApproved && systemCertificateReady),
  );

  useEffect(() => {
    const onKey = (event) => event.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  const setCertificateRef = useCallback((element) => {
    certificateRef.current = element;
    setSystemCertificateReady(Boolean(element));
  }, []);

  const handleDownload = useCallback(async () => {
    setDownloading(true);
    try {
      if (uploadedPdf || uploadedImage) {
        const downloadUrl = uploadedPdf || uploadedImage;
        const response = await fetch(downloadUrl);
        if (!response.ok) throw new Error("Failed to download bond");
        const blob = await response.blob();
        const url = URL.createObjectURL(blob);
        const link = document.createElement("a");
        link.href = url;
        link.download = uploadedPdf
          ? `${bond.bondNumber || "bond"}.pdf`
          : `${bond.bondNumber || "bond-image"}.png`;
        document.body.appendChild(link);
        link.click();
        link.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      } else {
        if (!certificateRef.current) {
          throw new Error("The generated bond certificate is not ready yet.");
        }
        if (document.fonts?.ready) await document.fonts.ready;
        const { downloadSvgAsPdf } = await import("@/app/dashboard/malik/utils");
        await downloadSvgAsPdf(
          certificateRef.current,
          bond.bondNumber || bond.userSchemeId || "bond-certificate",
          { scale: 3 },
        );
      }
    } catch (error) {
      console.error("Failed to download bond certificate:", error);
      errorMessage("Couldn't download the bond certificate. Please try again.");
    } finally {
      setDownloading(false);
    }
  }, [
    bond.bondNumber,
    bond.userSchemeId,
    uploadedImage,
    uploadedPdf,
  ]);

  return (
    <div
      className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-label={`${bond.bondNumber || "Bond"} image preview`}
    >
      <div
        className="bg-white rounded-2xl shadow-xl max-w-2xl w-full overflow-hidden"
        onClick={(event) => event.stopPropagation()}
      >
        <div className="flex items-center justify-between px-5 py-4 border-b border-slate-100">
          <div>
            <p className="text-sm font-semibold text-slate-800">
              {bond.bondNumber || "N/A"}
            </p>
            <p className="text-xs text-slate-500">{bond.schemeName}</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close preview"
            className="p-1.5 rounded-full text-slate-400 hover:bg-slate-100"
          >
            <X size={18} />
          </button>
        </div>
        <div className="p-6 flex items-center justify-center bg-slate-50 min-h-70">
          {imgError || !mainImage ? (
            bond.isApproved ? (
              <div className="max-h-[65vh] w-full max-w-lg overflow-y-auto rounded-lg bg-white shadow-sm">
                <GeneratedBondCertificate
                  ref={setCertificateRef}
                  bond={bond}
                  userData={userData}
                  loading={profileLoading}
                  className="w-full"
                />
              </div>
            ) : (
            <div className="flex flex-col items-center gap-2 text-slate-400">
              <ImageOff size={32} />
              <span className="text-xs">Bond certificate is not available yet</span>
            </div>
            )
          ) : (
            <div className="relative w-full h-80 max-h-[50vh]">
              {imgLoading && (
                <div className="absolute inset-0 flex items-center justify-center bg-slate-100">
                  <div className="w-full max-w-[18rem]">
                    <CertificateLoadingState />
                    <p className="mt-3 text-center text-xs font-medium text-slate-500">
                      Loading uploaded bond…
                    </p>
                  </div>
                </div>
              )}
              <Image
                src={mainImage}
                alt={bond.bondNumber || "Bond proof"}
                fill
                unoptimized
                sizes="(max-width: 640px) 100vw, 500px"
                onLoad={() => setImgLoading(false)}
                onError={() => {
                  setImgError(true);
                  setImgLoading(false);
                }}
                className={`object-contain rounded-lg transition-opacity ${imgLoading ? "opacity-0" : "opacity-100"}`}
              />
            </div>
          )}
        </div>
        {profileError && (
          <p role="alert" className="px-5 pb-3 text-center text-xs text-amber-700">
            Saved profile details could not be loaded; this certificate may be incomplete.
          </p>
        )}
        <div className="flex justify-end gap-2 px-5 py-4 border-t border-slate-100">
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 text-sm font-medium text-slate-600 hover:bg-slate-100 rounded-lg"
          >
            Close
          </button>
          <button
            type="button"
            onClick={handleDownload}
            disabled={!canDownload || downloading}
            className="flex items-center gap-2 px-4 py-2 text-sm font-medium text-white bg-indigo-600 hover:bg-indigo-700 disabled:opacity-50 rounded-lg"
          >
            <Download size={16} />
            {downloading ? "Downloading..." : "Download"}
          </button>
        </div>
      </div>
    </div>
  );
}
