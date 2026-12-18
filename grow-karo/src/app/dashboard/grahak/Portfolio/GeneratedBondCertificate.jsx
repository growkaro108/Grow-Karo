"use client";

import { forwardRef, lazy, Suspense, useEffect } from "react";

const CERTIFICATES = {
  PENSION: lazy(() => import("@/certificate/PensionCertificate")),
  SIP: lazy(() => import("../../malik/components/SIPBondCertificate")),
  DAILY_DEPOSIT: lazy(() => import("@/certificate/DailyDepositCertificate")),
  QUARTERLY: lazy(() => import("@/certificate/QuaterlyplanCertificate")),
  DEFAULT: lazy(() => import("../../malik/components/Bondcertificate")),
};

export function CertificateLoadingState({ className = "" }) {
  return (
    <div
      role="status"
      aria-label="Generating bond certificate"
      className={`relative mx-auto aspect-[0.7] w-full overflow-hidden rounded-lg border border-amber-200 bg-[#fffdf8] p-4 shadow-sm ${className}`}
    >
      <div
        aria-hidden="true"
        className="absolute inset-0 animate-pulse bg-gradient-to-br from-white via-amber-50/50 to-white"
      />
      <div className="relative space-y-4">
        <div className="flex items-start justify-between border-b border-amber-100 pb-3">
          <div className="h-10 w-10 rounded bg-slate-200/80" />
          <div className="space-y-2 text-right">
            <div className="ml-auto h-4 w-32 max-w-full rounded bg-slate-200/80" />
            <div className="ml-auto h-2.5 w-24 max-w-full rounded bg-slate-100" />
          </div>
        </div>
        <div className="mx-auto h-3 w-1/2 rounded bg-amber-100" />
        <div className="space-y-2">
          {Array.from({ length: 6 }, (_, index) => (
            <div
              key={index}
              className="h-7 rounded-sm border border-amber-100 bg-white/80"
            />
          ))}
        </div>
        <div className="space-y-2 border-t border-amber-100 pt-3">
          <div className="h-2.5 w-full rounded bg-slate-100" />
          <div className="h-2.5 w-4/5 rounded bg-slate-100" />
        </div>
      </div>
      <span className="sr-only">Generating your bond certificate…</span>
    </div>
  );
}

function getCertificateType(bond) {
  const planType = String(bond?.planType || bond?.schemeType || "").toUpperCase();
  const payoutFrequency = String(
    bond?.payoutFrequency || bond?.payoutCycle || "",
  ).toUpperCase();

  if (planType === "PENSION") return "PENSION";
  if (planType === "SIP") return "SIP";
  if (planType === "DAILY_DEPOSIT") return "DAILY_DEPOSIT";
  if (planType === "FD" && payoutFrequency === "QUARTERLY") return "QUARTERLY";
  return "DEFAULT";
}

const GeneratedBondCertificate = forwardRef(function GeneratedBondCertificate({
  bond,
  userData,
  className,
  loading = false,
}, ref) {
  if (loading) {
    return <CertificateLoadingState className={className} />;
  }

  const certificateType = getCertificateType(bond);
  const Certificate = CERTIFICATES[certificateType];
  const stampUrl =
    certificateType === "DAILY_DEPOSIT" || certificateType === "QUARTERLY"
      ? "/stamp-removebg.png"
      : "/stamp.png";


  return (
    <Suspense fallback={<CertificateLoadingState className={className} />}>
      <Certificate
        ref={ref}
        bond={bond}
        userData={userData}
        userName={userData?.name}
        scheme={bond?.schemeName}
        logoUrl="/logo.png"
        watermarkUrl="/logo.png"
        stampUrl={stampUrl}
        profilePhoto="/profile.jpg"
        className={className}
      />
    </Suspense>
  );
});

export default GeneratedBondCertificate;
