"use client";

import { use, useCallback, useEffect, useMemo, useState } from "react";
import { fetchUserProfile } from "@/api/userApi";
import { withdrawUserScheme } from "../../../../../services/grahakService";
import { allRounderMessage } from "@/components/Message";
import { userContext } from "@/context/UserContext";
import dynamic from "next/dynamic";
// import ImageLightbox from "./ImageLightbox";
//dessign proper loading screen for ImageLightbox
const ImageLightbox = dynamic(() => import("./ImageLightbox"), {
  loading: () => <div>Loading...</div>,
  ssr: false,
});

// import BondDetails from "./BondDetails";
//design proper loading screen for Bonddetails page
const BondDetails = dynamic(() => import("./BondDetails"), {
  loading: () => <div>Loading...</div>,
  ssr: false,
});

// import PortfolioTable from "./PortfolioTable";
const PortfolioTable = dynamic(() => import("./PortfolioTable"), {
  loading: () => <div>Loading...</div>,
});




export default function Portfolio({ refresh, loading }) {
  const [selectedBond, setSelectedBond] = useState(null);
  const [lightboxBond, setLightboxBond] = useState(null);
  const [profileRequest, setProfileRequest] = useState(null);
  const { authUser, portfolio } = use(userContext);
  const userId = authUser?.id;
  const profileDetails =
    profileRequest?.userId === userId ? profileRequest.data : null;
  const profileLoading = Boolean(userId) && profileRequest?.userId !== userId;
  const profileError =
    profileRequest?.userId === userId ? profileRequest.error : null;
  const certificateUser = useMemo(() => {
    const profile = profileDetails || {};
    return {
      ...authUser,
      ...profile,
      guardianName:
        profile.guardianName ||
        profile.gaurdianName ||
        authUser?.guardianName ||
        authUser?.gaurdianName,
      gaurdianName:
        profile.gaurdianName ||
        profile.guardianName ||
        authUser?.gaurdianName ||
        authUser?.guardianName,
      aadhaarNo:
        profile.aadhaarNo ||
        profile.aadharNo ||
        authUser?.aadhaarNo ||
        authUser?.aadharNo,
      aadharNo:
        profile.aadharNo ||
        profile.aadhaarNo ||
        authUser?.aadharNo ||
        authUser?.aadhaarNo,
      accountNo:
        profile.accountNo || profile.accountNumber || authUser?.accountNumber,
      accountNumber:
        profile.accountNumber || profile.accountNo || authUser?.accountNumber,
      ifsc: profile.ifsc || profile.ifscCode || authUser?.ifscCode,
      ifscCode: profile.ifscCode || profile.ifsc || authUser?.ifscCode,
    };
  }, [authUser, profileDetails]);

  useEffect(() => {
    if (!userId) return undefined;
    let active = true;
    fetchUserProfile(userId)
      .then((response) => {
        if (response?.status !== "success" || !response.data) {
          throw new Error(response?.message || "Could not load user profile.");
        }
        if (active) {
          setProfileRequest({ userId, data: response.data, error: null });
        }
      })
      .catch((error) => {
        if (active) {
          console.error("Could not load profile details for bond certificate:", error);
          setProfileRequest({ userId, data: null, error });
        }
      });
    return () => {
      active = false;
    };
  }, [userId]);

  const sortedHoldings = useMemo(() => [...(portfolio?.holdings || [])].sort((a, b) => Number.parseFloat(b.investmentAmount || 0) - Number.parseFloat(a.investmentAmount || 0)), [portfolio?.holdings]);
  const handleWithdraw = useCallback(async (userSchemeId) => {
    try {
      const response = await withdrawUserScheme(userSchemeId, authUser?.id);
      allRounderMessage(response);
      if (response.status === "success") { await refresh(); setSelectedBond(null); }
    } catch (error) { console.error("Failed to withdraw application:", error); }
  }, [authUser, refresh]);

  return <div className="flex flex-col gap-6 p-1 sm:p-6 bg-slate-50 min-h-screen font-sans">{
    selectedBond ?
      <BondDetails bond={selectedBond}
        onBack={() => setSelectedBond(null)}
        onExpandImage={() => setLightboxBond(selectedBond)}
        onWithdraw={handleWithdraw}
        userData={certificateUser}
        profileLoading={profileLoading} /> :
      <PortfolioTable holdings={sortedHoldings} loading={loading}
        onOpenDetails={setSelectedBond} onOpenLightbox={setLightboxBond}
        userData={certificateUser}
        profileLoading={profileLoading} />}
    {lightboxBond?.schemeName && <ImageLightbox bond={lightboxBond}
      onClose={() => setLightboxBond(null)}
      userData={certificateUser}
      profileLoading={profileLoading}
      profileError={profileError} />}</div>;
}
