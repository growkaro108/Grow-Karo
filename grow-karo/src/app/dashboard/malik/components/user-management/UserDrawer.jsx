import React, {
  use,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import {
  X,
  Mail,
  Phone,
  Calendar,
  HandCoins,
  User,
  Pencil,
  IdCardIcon,
} from "lucide-react";
import StatusPill from "./StatusPill";
// import SchemeManagementPanel from "./SchemeManagementPanel";
const SchemeManagementPanel = dynamic(() => import("./SchemeManagementPanel"), {
  loading: () => (
    <div className="border border-gray-400 rounded-2xl border-dashed animate-pulse h-[90%] w-[90%] mx-auto" />
  ),
  ssr: false,
});
// import EnrolledSchemes from "./EnrolledSchemes";
// import AddUser from "./AddUser";
//dynamic lazy load of add user form to avoid SSR issues with react-hook-form  with proper skeleton
const AddUser = dynamic(() => import("./AddUser"), {
  loading: () => (
    <div className="fixed inset-0 z-50 h-[90vh] w-lg flex items-center justify-center bg-slate-900/70 px-4 backdrop-blur-sm animate-pulse"></div>
  ),
  ssr: false,
});
import {
  calculateMaturityDate,
  calculateMaturityDateInMonths,
  buildSipSchedule,
  currency,
  initials,
  isValidDate,
  toDateInputValue,
  toDateKey,
  formatEvery4Digits,
  validationRules,
  validateScheduleInputs,
} from "./format";
import dynamic from "next/dynamic";
import TabLoader from "@/loader/TabLoader";
import { getAllPlans } from "@/api/generalApi";
import { errorMessage } from "@/components/Message";
import {
  addBond,
  addManualUserScheme,
  createAdminUserNominee,
  deleteAdminUserNominee,
  fetchAdminUserNominees,
  getUserProfile,
  updateAdminUserNominee,
  updateUserSchemeDetails,
  updateUserSchemeLedger,
  updateAdminUserProfile,
} from "../../../../../../services/malikService";
import Toast from "../SchemeAproval/components/Toast";
import { adminContext } from "@/context/AdminContext";
import { formatDate } from "../Activity/activityLogShared";

const CertificateLightbox = dynamic(() => import("../Certificatelightbox"), {
  loading: () => (
    <div className="fixed inset-0 z-60 mt-16 flex items-center justify-center p-4 sm:p-8 border border-gray-400 rounded-2xl border-dashed animate-pulse h-[70%] w-[90%] mx-auto" />
  ),
  ssr: false,
});
const EnrolledSchemes = dynamic(() => import("./EnrolledSchemes"), {
  loading: () => (
    <div className="mb-3 flex items-center justify-between border border-gray-400 rounded-2xl border-dashed animate-pulse h-[90%] w-[90%] mx-auto" />
  ),
  ssr: false,
});
/* ------------------------------------------------------------------ */
/* Ledger config: one description for both profit and redeem ledgers   */
/* ------------------------------------------------------------------ */
const LEDGER = {
  profit: {
    key: "profitLedger",
    amount: "profitAmount",
    date: "profitDate",
    blank: () => ({ profitAmount: "", profitDate: "", paid: true }),
    blankExisting: () => ({ profitAmount: "0", profitDate: "", paid: true }),
  },
  redeem: {
    key: "reedemLedger",
    amount: "redeemAmount",
    date: "redeemDate",
    blank: () => ({ redeemAmount: "0", redeemDate: "" }),
    blankExisting: () => ({ redeemAmount: "0", redeemDate: "" }),
  },
};

const emptyForm = (schemeId = "") => ({
  schemeId,
  nomineeId: "",
  paidAmount: 50000,
  paidDate: "",
  maturityDate: "",
  profitPercentage: "",
  tenureMonths: "",
  profitLedger: [LEDGER.profit.blank()],
  reedemLedger: [LEDGER.redeem.blank()],
  sipLedger: [],
  dailyDepositLedger: [],
});

const emptyNominee = { name: "", relation: "", aadhaarNo: "", phone: "" };
const MAX_BOND_FILE_SIZE_BYTES = 2 * 1024 * 1024;
const TARGET_BOND_IMAGE_SIZE_BYTES = 1.5 * 1024 * 1024;
const MAX_SOURCE_IMAGE_SIZE_BYTES = 3 * 1024 * 1024;

async function prepareBondUpload(file) {
  if (
    file.type === "application/pdf" ||
    /\.pdf$/i.test(file.name) ||
    file.size <= TARGET_BOND_IMAGE_SIZE_BYTES
  ) {
    return file;
  }

  if (!file.type.startsWith("image/")) {
    throw new Error("Only JPG, PNG, WEBP, or PDF files are allowed.");
  }

  let bitmap;
  let imageUrl;
  try {
    if (typeof createImageBitmap === "function") {
      bitmap = await createImageBitmap(file);
    } else {
      imageUrl = URL.createObjectURL(file);
      bitmap = await new Promise((resolve, reject) => {
        const image = new Image();
        image.onload = () => resolve(image);
        image.onerror = () =>
          reject(new Error("Could not read the selected image."));
        image.src = imageUrl;
      });
    }

    const maxDimension = 2000;
    let width = bitmap.width;
    let height = bitmap.height;
    const initialScale = Math.min(1, maxDimension / Math.max(width, height));
    width = Math.round(width * initialScale);
    height = Math.round(height * initialScale);

    const canvas = document.createElement("canvas");
    const context = canvas.getContext("2d");
    if (!context) throw new Error("Could not prepare the selected image.");

    // टेक्स्ट की क्लेरिटी बनाए रखने के लिए क्वालिटी कभी भी 0.80 से नीचे न जाए
    const qualityLevels = [0.9, 0.85, 0.8];

    while (true) {
      canvas.width = width;
      canvas.height = height;
      // टेक्स्ट को और शार्प रेंडर करने के लिए
      context.imageSmoothingEnabled = true;
      context.imageSmoothingQuality = "high";
      context.drawImage(bitmap, 0, 0, width, height);

      for (const quality of qualityLevels) {
        const compressed = await new Promise((resolve, reject) => {
          // JPEG की जगह WEBP का उपयोग करें ताकि टेक्स्ट धुंधला न हो
          canvas.toBlob(
            (blob) =>
              blob
                ? resolve(blob)
                : reject(new Error("Could not compress the selected image.")),
            "image/webp",
            quality,
          );
        });
        if (
          compressed.size <= TARGET_BOND_IMAGE_SIZE_BYTES &&
          compressed.size < file.size
        ) {
          const name = file.name.replace(/\.[^.]+$/, "") || "bond";
          return new File([compressed], `${name}.webp`, {
            type: "image/webp",
            lastModified: file.lastModified,
          });
        }
      }

      const longestSide = Math.max(width, height);
      if (longestSide <= 900) {
        if (file.size <= MAX_BOND_FILE_SIZE_BYTES) return file;
        throw new Error(
          "This image cannot be reduced to the target size while keeping text readable. Please choose a smaller image.",
        );
      }

      // साइज ज्यादा होने पर क्वालिटी गिराने के बजाय इमेज का साइज (Dimensions) थोड़ा और घटाएं
      const scale = 0.8;
      width = Math.max(1, Math.round(width * scale));
      height = Math.max(1, Math.round(height * scale));
    }
  } finally {
    bitmap?.close?.();
    if (imageUrl) URL.revokeObjectURL(imageUrl);
  }
}

// Convert ledger rows from the form into the API shape. Rows with no date and
// no amount are dropped; ids are kept so existing rows are updated, not duplicated.
const normalizeLedgerEntries = (entries, type) => {
  const { amount, date } = LEDGER[type];
  return (entries ?? []).reduce((acc, entry) => {
    if (!entry) return acc;
    const rawAmount = entry[amount];
    const rawDate = entry[date];
    const value = rawAmount === "" || rawAmount == null ? 0 : Number(rawAmount);
    const hasAmount = Number.isFinite(value) && value > 0;
    if (!rawDate && !hasAmount) return acc;
    acc.push({
      ...(entry.id ? { id: entry.id } : {}),
      [amount]: Number.isFinite(value) ? value : 0,
      [date]: rawDate || null,
      ...(type === "profit" ? { paid: entry.paid ?? true } : {}),
    });
    return acc;
  }, []);
};

// Ledger rows -> editable form rows
const toFormLedger = (entries, type) => {
  const { amount, date, blank } = LEDGER[type];
  if (!entries?.length) return [blank()];
  return entries.map((entry) => ({
    id: entry.id,
    [amount]: entry[amount] ?? "0",
    [date]: toDateInputValue(entry[date]),
    ...(type === "profit" ? { paid: entry.paid ?? true } : {}),
  }));
};

const makeSipSchedule = (startDate, scheme) => {
  return buildSipSchedule(startDate, scheme);
};

const normalizeSipLedger = (entries) =>
  (entries ?? []).map((entry) => ({
    installmentDate: entry.installmentDate || entry.dueDate || null,
    dueDate: entry.dueDate || entry.installmentDate || null,
    paidDate: entry.paidDate || null,
    dueAmount: Number(entry.dueAmount),
    paidAmount: Number(entry.paidAmount || 0),
  }));

const calculateSchemeMaturity = (startDate, scheme) => {
  if (scheme?.planType === "PENSION") {
    return calculateMaturityDateInMonths(startDate, scheme.tenureMonths);
  }
  if (isMonthly(scheme)) {
    return calculateMaturityDateInMonths(startDate, scheme.tenureMonths);
  }
  if (
    !["SIP", "DAILY_DEPOSIT"].includes(scheme?.planType) ||
    !Number(scheme.tenureMonths)
  ) {
    return calculateMaturityDate(startDate, scheme?.tenure);
  }
  if (!startDate) return "";

  const [year, month, day] = startDate.split("-").map(Number);
  if (!year || !month || !day) return "";
  const monthStart = new Date(
    Date.UTC(year, month - 1 + Number(scheme.tenureMonths), 1),
  );
  const lastDay = new Date(
    Date.UTC(monthStart.getUTCFullYear(), monthStart.getUTCMonth() + 1, 0),
  ).getUTCDate();
  monthStart.setUTCDate(Math.min(day, lastDay));
  return [
    monthStart.getUTCFullYear(),
    String(monthStart.getUTCMonth() + 1).padStart(2, "0"),
    String(monthStart.getUTCDate()).padStart(2, "0"),
  ].join("-");
};

const isQuarterlyFd = (scheme) =>
  String(scheme?.planType ?? "").toUpperCase() === "FD" &&
  String(scheme?.payoutFrequency ?? "")
    .trim()
    .toLowerCase() === "quarterly";

const isMonthly = (scheme) =>
  String(scheme?.planType ?? "").toUpperCase() === "FD" &&
  String(scheme?.payoutFrequency ?? "")
    .trim()
    .toLowerCase() === "monthly";

const usesCustomMonthlyTerms = (scheme) =>
  scheme?.planType === "PENSION" || isMonthly(scheme);

const getSchemeTenureMonths = (scheme) =>
  Number(scheme?.tenureMonths) ||
  (Number(scheme?.tenure) > 0
    ? Math.max(1, Math.round(Number(scheme.tenure) / 30))
    : "");

const buildQuarterlyProfitLedger = (
  paidAmountValue,
  paidDate,
  maturityDate,
  scheme,
  overrides = {},
) => {
  const paidAmount = Number(paidAmountValue);

  const minimumAmount = Number(scheme?.minimumAmount);
  const maximumAmountValue = scheme?.maximumAmount;
  const maximumAmount =
    maximumAmountValue == null ? null : Number(maximumAmountValue);

  const safeOverrides = overrides ?? {};
  const profitPercentage = Number(
    safeOverrides.profitPercentage ?? scheme?.profitPercentage,
  );
  const tenureMonths = Number(safeOverrides.tenureMonths);

  const validation = validateScheduleInputs({
    scheme,
    overrides: safeOverrides,
    paidAmountValue,
    paidAmount,
    minimumAmount,
    maximumAmountValue,
    maximumAmount,
    profitPercentage,
    tenureMonths,
    paidDate,
    maturityDate,
    isValidDate,
  });

  if (!validation.valid) {
    // errorMessage("Schedule validation failed: " + validation.reason);
    console.warn("Schedule validation failed:", validation.reason, {
      allReasons: validation.reasons,
    });
    return [];
  }

  const calculatedProfit = (paidAmount * profitPercentage) / 100;
  if (!Number.isFinite(calculatedProfit)) return [];
  const profitAmount = Number(calculatedProfit.toFixed(2));

  const currentDate = toDateKey(new Date());
  const payouts = [];

  for (let payoutNumber = 1; ; payoutNumber += 1) {
    if (isMonthly(scheme) && payoutNumber > tenureMonths) break;
    const intervalMonths = isQuarterlyFd(scheme)
      ? payoutNumber * 3
      : payoutNumber;
    const profitDate = calculateMaturityDateInMonths(paidDate, intervalMonths);
    if (!profitDate || profitDate > maturityDate) {
      break;
    }
    payouts.push({
      profitAmount,
      profitDate,
      paid: profitDate <= currentDate,
      _autoGenerated: true,
    });
  }

  return payouts;
};

/* ------------------------------------------------------------------ */
/* Main component                                                      */
/* ------------------------------------------------------------------ */
export default function UserDrawer({
  user,
  onClose,
  onSaved,
  schemes,
  setSchemes,
}) {
  const [viewingBond, setViewingBond] = useState(null);
  const [viewUserDetails, setViewUserDetails] = useState(null);

  const [nominees, setNominees] = useState([]);
  const [profileEditOpen, setProfileEditOpen] = useState(false);
  const [profileSaving, setProfileSaving] = useState(false);
  const [profileForm, setProfileForm] = useState({});

  // Shared add / edit form.editingBond === null  -> add mode
  const [form, setForm] = useState(emptyForm);
  const [addFormOpen, setAddFormOpen] = useState(false);
  const [editingBond, setEditingBond] = useState(null);
  const [saving, setSaving] = useState(false);

  const [nomineeForm, setNomineeForm] = useState(emptyNominee);
  const [nomineeFormOpen, setNomineeFormOpen] = useState(false);
  const [nomineeSaving, setNomineeSaving] = useState(false);

  // Per-bond state used by BondCard (quick ledger edit + certificate upload)
  const [ledgerEdits, setLedgerEdits] = useState({});
  const [sipLedgerEdits, setSipLedgerEdits] = useState({}); // SIP installment edits
  const [dailyDepositEdits, setDailyDepositEdits] = useState({});
  const [bondForms, setBondForms] = useState({});
  const [savingBond, setSavingBond] = useState(false);
  const [savingSipLedgerId, setSavingSipLedgerId] = useState(null);

  const formTopRef = useRef(null);
  const { toast, showToast } = use(adminContext);

  const currentUserId = user?.userId || user?.id;
  const isEditing = Boolean(editingBond);

  /* ---------------------------- data loading ---------------------------- */
  useEffect(() => {
    let cancelled = false;
    getAllPlans("userManagement")
      .then((response) => {
        if (cancelled) return;
        const available = response?.data ?? [];
        setSchemes(available);
        setForm((current) => {
          const first = available[0];
          if (current.schemeId || !first?.schemeId) return current;
          return {
            ...current,
            schemeId: first.schemeId,
            maturityDate: calculateSchemeMaturity(current.paidDate, first),
            profitPercentage: usesCustomMonthlyTerms(first)
              ? String(first.profitPercentage ?? "")
              : current.profitPercentage,
            tenureMonths: usesCustomMonthlyTerms(first)
              ? String(getSchemeTenureMonths(first))
              : current.tenureMonths,
          };
        });
      })
      .catch(() => !cancelled && setSchemes([]));
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    if (!user?.userId) return;
    let cancelled = false;
    fetchAdminUserNominees(user.userId)
      .then((list) => !cancelled && setNominees(list))
      .catch(() => !cancelled && setNominees([]));
    return () => {
      cancelled = true;
    };
  }, [user?.userId]);

  const getUserFullDetails = useCallback(async (id) => {
    if (!id) return;
    try {
      const details = await getUserProfile(id);
      if (details) setViewUserDetails(details);
      return details;
    } catch (e) {
      console.error("Error fetching user details", e);
    }
  }, []);

  useEffect(() => {
    getUserFullDetails(currentUserId);
  }, [currentUserId, getUserFullDetails]);

  // Rebuild per-bond ledger edits whenever fresh user data arrives
  useEffect(() => {
    setLedgerEdits(
      Object.fromEntries(
        (user?.enrolledSchemes ?? []).map((bond) => [
          bond.userSchemeId,
          {
            profitLedger: (bond.profitLedger ?? []).map((e) => ({
              id: e.id,
              profitAmount: e.profitAmount ?? "0",
              profitDate: e.profitDate ?? "",
              paid: e.paid ?? true,
            })),
            reedemLedger: (bond.reedemLedger ?? []).map((e) => ({
              id: e.id,
              redeemAmount: e.redeemAmount ?? "0",
              redeemDate: e.redeemDate ?? "",
            })),
          },
        ]),
      ),
    );
    // Build initial SIP ledger edits from existing sipLedger data
    setSipLedgerEdits(
      Object.fromEntries(
        (user?.enrolledSchemes ?? [])
          .filter((b) => b.planType === "SIP" || b.schemeType === "SIP")
          .map((bond) => [
            bond.userSchemeId,
            (
              (bond.sipLedger?.length
                ? bond.sipLedger
                : makeSipSchedule(
                    toDateInputValue(bond.paidDate || bond.enrollmentDate),
                    bond,
                  )) ?? []
            ).map((e) => ({
              ...e,
              paidAmount: e.paidAmount ?? 0,
              paidDate: e.paidDate ?? "",
              dueDate: e.dueDate ?? "",
              installmentDate: e.installmentDate ?? "",
              dueAmount:
                e.dueAmount ?? (bond.sipAmount || bond.paidAmount || 0),
            })),
          ]),
      ),
    );
    setDailyDepositEdits(
      Object.fromEntries(
        (user?.enrolledSchemes ?? [])
          .filter((bond) => bond.planType === "DAILY_DEPOSIT")
          .map((bond) => [
            bond.userSchemeId,
            (bond.dailyDepositLedger ?? []).map((deposit) => ({
              depositId: deposit.depositId ?? "",
              depositDate: deposit.depositDate ?? "",
              depositAmount: deposit.depositAmount ?? "",
              paymentMode: deposit.paymentMode ?? "",
              transactionReference: deposit.transactionReference ?? "",
              proofUrl: deposit.proofUrl ?? "",
              accepted: deposit.accepted !== false,
            })),
          ]),
      ),
    );
  }, [user]);

  /* ------------------------------ derived ------------------------------ */
  // Bonds without a certificate first, then newest first.
  const sortedBonds = useMemo(
    () =>
      [...(user?.enrolledSchemes ?? [])].sort((a, b) => {
        const aNone = a.bondUrl == null;
        const bNone = b.bondUrl == null;
        if (aNone !== bNone) return aNone ? -1 : 1;
        return b.id - a.id;
      }),
    [user],
  );

  const totalPrincipal = useMemo(
    () =>
      (user?.enrolledSchemes ?? []).reduce(
        (sum, b) => sum + (b.paidAmount ?? 0),
        0,
      ),
    [user],
  );

  const selectedScheme = useMemo(
    () => schemes?.find((s) => s.schemeId === form.schemeId),
    [schemes, form.schemeId],
  );

  if (!user) return null;

  /* ------------------------- add / edit form logic ------------------------- */
  const resetForm = () => {
    const first = schemes?.[0];
    setForm({
      ...emptyForm(first?.schemeId ?? ""),
      profitPercentage: usesCustomMonthlyTerms(first)
        ? String(first.profitPercentage ?? "")
        : "",
      tenureMonths: usesCustomMonthlyTerms(first)
        ? String(getSchemeTenureMonths(first))
        : "",
    });
    setEditingBond(null);
    setAddFormOpen(false);
  };

  const updateForm = (event) => {
    const { name, value } = event.target;
    setForm((current) => {
      const updated = { ...current, [name]: value };
      const scheme = schemes.find((item) => item.schemeId === updated.schemeId);
      if (name === "schemeId") {
        updated.profitPercentage = usesCustomMonthlyTerms(scheme)
          ? String(scheme.profitPercentage ?? "")
          : "";
        updated.tenureMonths = usesCustomMonthlyTerms(scheme)
          ? String(getSchemeTenureMonths(scheme))
          : "";
      }
      if (
        name === "paidDate" ||
        name === "schemeId" ||
        ((name === "tenureMonths" || name === "profitPercentage") &&
          usesCustomMonthlyTerms(scheme))
      ) {
        updated.maturityDate = calculateSchemeMaturity(
          updated.paidDate,
          scheme ? { ...scheme, tenureMonths: updated.tenureMonths } : scheme,
        );
      }
      if (name === "paidDate" || name === "schemeId") {
        if (scheme?.planType === "SIP") {
          const generated = makeSipSchedule(updated.paidDate, scheme);
          updated.sipLedger =
            name === "paidDate" && current.sipLedger?.length
              ? current.sipLedger.map((row, index) =>
                  row._autoGenerated && generated[index]
                    ? { ...generated[index], dueAmount: row.dueAmount }
                    : row,
                )
              : generated;
        } else {
          updated.sipLedger = [];
        }
        if (scheme?.planType === "DAILY_DEPOSIT") {
          updated.dailyDepositLedger =
            name === "paidDate" && current.dailyDepositLedger?.length
              ? current.dailyDepositLedger.map((row, index) =>
                  index === 0 && row._autoGenerated
                    ? { ...row, depositDate: updated.paidDate }
                    : row,
                )
              : [
                  {
                    depositDate: updated.paidDate,
                    depositAmount: String(scheme.minimumAmount ?? ""),
                    _autoGenerated: true,
                  },
                ];
        } else {
          updated.dailyDepositLedger = [];
        }
      }
      const ledgerFields = [
        "schemeId",
        "paidAmount",
        "paidDate",
        "maturityDate",
        "profitPercentage",
        "tenureMonths",
      ];
      const shouldBuildFdLedger =
        (isQuarterlyFd(scheme) || isMonthly(scheme)) &&
        (!isEditing || isMonthly(scheme));
      if (shouldBuildFdLedger && ledgerFields.includes(name)) {
        const manualRows = current.profitLedger.filter((entry) => {
          if (isMonthly(scheme) && isEditing) {
            return (
              !entry._autoGenerated &&
              entry.id == null &&
              (entry.profitAmount !== "" || entry.profitDate)
            );
          }
          return (
            !entry._autoGenerated &&
            (entry.id != null || entry.profitAmount !== "" || entry.profitDate)
          );
        });
        updated.profitLedger = [
          ...manualRows,
          ...buildQuarterlyProfitLedger(
            updated.paidAmount,
            updated.paidDate,
            updated.maturityDate,
            scheme,
            isMonthly(scheme)
              ? {
                  profitPercentage: updated.profitPercentage,
                  tenureMonths: updated.tenureMonths,
                }
              : undefined,
          ),
        ];
      }
      return updated;
    });
  };

  const updateSipFormInstallment = (index, field, value) =>
    setForm((current) => ({
      ...current,
      sipLedger: current.sipLedger.map((row, rowIndex) =>
        rowIndex === index
          ? {
              ...row,
              [field]: value,
              ...(field === "installmentDate" ? { dueDate: value } : {}),
              _autoGenerated: false,
            }
          : row,
      ),
    }));

  const addSipFormInstallment = () => {
    setForm((current) => ({
      ...current,
      sipLedger: [
        ...current.sipLedger,
        {
          installmentDate: "",
          dueDate: "",
          paidDate: "",
          dueAmount: "",
          paidAmount: "0",
          _autoGenerated: false,
        },
      ],
    }));
    showToast("New row added...", "success");
  };

  const removeSipFormInstallment = (index) =>
    setForm((current) => ({
      ...current,
      sipLedger: current.sipLedger.filter((_, rowIndex) => rowIndex !== index),
    }));

  const updateDailyDepositForm = (index, field, value) =>
    setForm((current) => ({
      ...current,
      dailyDepositLedger: current.dailyDepositLedger.map((deposit, rowIndex) =>
        rowIndex === index
          ? { ...deposit, [field]: value, _autoGenerated: false }
          : deposit,
      ),
    }));

  const addDailyDepositForm = () =>
    setForm((current) => ({
      ...current,
      dailyDepositLedger: [
        ...current.dailyDepositLedger,
        { depositDate: "", depositAmount: "", _autoGenerated: false },
      ],
    }));

  const removeDailyDepositForm = (index) =>
    setForm((current) => ({
      ...current,
      dailyDepositLedger: current.dailyDepositLedger.filter(
        (_, rowIndex) => rowIndex !== index,
      ),
    }));

  const updateFormLedger = (type) => (index, field, value) =>
    setForm((current) => ({
      ...current,
      [LEDGER[type].key]: current[LEDGER[type].key].map((entry, i) =>
        i === index ? { ...entry, [field]: value } : entry,
      ),
    }));
  //if value is provided, use it; otherwise, add a blank row
  const addFormLedgerRow = (type) => (value) =>
    setForm((current) => {
      const key = LEDGER[type].key;
      const newRow = value !== undefined ? value : LEDGER[type].blank();

      return {
        ...current,
        [key]: [...current[key], newRow],
      };
    });

  // Edit button on a bond: load it into the shared form
  const startEditingScheme = (bond) => {
    const matched =
      schemes.find((s) => s.schemeId === bond.schemeId) ??
      schemes.find((s) => s.schemeName === bond.schemeName);
    const paidDate = toDateInputValue(bond.paidDate);
    const installments =
      bond.sipLedger?.length > 0
        ? bond.sipLedger
        : matched?.planType === "SIP"
          ? makeSipSchedule(paidDate, matched)
          : [];

    setEditingBond(bond);
    setForm({
      schemeId: matched?.schemeId ?? "",
      nomineeId: bond.nominee?.nomineeId ?? "",
      paidAmount: String(bond.paidAmount ?? ""),
      paidDate,
      maturityDate: toDateInputValue(bond.maturityDate),
      profitPercentage: String(
        bond.profitPercentage ?? matched?.profitPercentage ?? "",
      ),
      tenureMonths: String(
        bond.tenureMonths ?? getSchemeTenureMonths(matched) ?? "",
      ),
      profitLedger: toFormLedger(bond.profitLedger, "profit"),
      reedemLedger: toFormLedger(bond.reedemLedger, "redeem"),
      sipLedger: installments.map((entry) => ({
        ...entry,
        installmentDate: toDateInputValue(
          entry.installmentDate || entry.dueDate,
        ),
        dueDate: toDateInputValue(entry.dueDate || entry.installmentDate),
        paidDate: toDateInputValue(entry.paidDate),
        dueAmount: String(entry.dueAmount ?? ""),
        paidAmount: String(entry.paidAmount ?? 0),
        _autoGenerated: false,
      })),
      dailyDepositLedger: (bond.dailyDepositLedger ?? []).map((deposit) => ({
        depositId: deposit.depositId ?? "",
        depositDate: toDateInputValue(deposit.depositDate),
        depositAmount: String(deposit.depositAmount ?? ""),
        paymentMode: deposit.paymentMode ?? "",
        transactionReference: deposit.transactionReference ?? "",
        proofUrl: deposit.proofUrl ?? "",
        accepted: deposit.accepted !== false,
        _autoGenerated: false,
      })),
    });
    setAddFormOpen(true);
    setTimeout(
      () =>
        formTopRef.current?.scrollIntoView({
          behavior: "smooth",
          block: "start",
        }),
      50,
    );
  };

  const validateForm = () => {
    if (!form.schemeId) return "Please select a scheme first.";
    if (!form.nomineeId)
      return "Please add or select a nominee before saving the scheme.";
    if (!form.paidDate) return "Please choose a valid paid date.";
    if (!form.maturityDate) return "Please choose a valid maturity date.";
    const scheme = schemes.find((item) => item.schemeId === form.schemeId);
    if (usesCustomMonthlyTerms(scheme)) {
      const interestPercentage = Number(form.profitPercentage);
      const tenureMonths = Number(form.tenureMonths);
      if (
        form.profitPercentage === "" ||
        !Number.isFinite(interestPercentage) ||
        interestPercentage < 0
      ) {
        return scheme?.planType === "PENSION"
          ? "Monthly interest percentage must be zero or greater."
          : "Monthly profit percentage must be zero or greater.";
      }
      if (
        form.tenureMonths === "" ||
        !Number.isInteger(tenureMonths) ||
        tenureMonths < 1
      ) {
        return scheme?.planType === "PENSION"
          ? "Pension term must be a positive whole number of months."
          : "Monthly FD term must be a positive whole number of months.";
      }
      if (
        form.maturityDate !==
        calculateMaturityDateInMonths(form.paidDate, tenureMonths)
      ) {
        return scheme?.planType === "PENSION"
          ? "Maturity date must match the contracted pension term."
          : "Maturity date must match the selected monthly FD term.";
      }
    }
    const day = (v) => String(v || "").slice(0, 10); // "2026-02-20T00:00:00" -> "2026-02-20"

    if (scheme?.planType === "DAILY_DEPOSIT") {
      if (
        form.maturityDate !==
        calculateMaturityDateInMonths(form.paidDate, scheme.tenureMonths)
      ) {
        return "Daily Deposit maturity date must match the scheme term.";
      }
      if (!form.dailyDepositLedger.length) {
        return "Add at least one Daily Deposit.";
      }

      const start = day(form.paidDate);
      const end = day(form.maturityDate);
      const depositsPerDay = new Map();
      for (const [index, deposit] of form.dailyDepositLedger.entries()) {
        const amount = Number(deposit.depositAmount);
        const date = day(deposit.depositDate);
        if (!deposit.depositDate || date < start || date >= end) {
          return `Deposit ${index + 1}: date must be on or after enrollment and before maturity.`;
        }
        if (
          !Number.isFinite(amount) ||
          amount < Number(scheme.minimumAmount) ||
          amount > 2000
        ) {
          return `Deposit ${index + 1}: amount must be at least ${currency(Number(scheme.minimumAmount))} and no more than ₹2,000.`;
        }
        depositsPerDay.set(date, (depositsPerDay.get(date) || 0) + amount);
      }
      for (const [date, amount] of depositsPerDay) {
        if (amount > 2000) {
          return `${date}: deposits total ${currency(amount)}, above the ₹2,000 daily limit.`;
        }
      }
    } else if (scheme?.planType === "SIP") {
      if (!form.sipLedger.length) return "Add at least one SIP installment.";

      if (scheme.sipFrequency === "DAILY") {
        const start = day(form.paidDate);
        const end = day(form.maturityDate);
        const perDay = new Map();

        for (const [i, row] of form.sipLedger.entries()) {
          const amount = Number(row.paidAmount || 0);
          if (amount === 0) continue; // empty day, nothing to validate
          const n = `Row ${i + 1}`;
          if (!Number.isFinite(amount) || amount < 0)
            return `${n}: amount is not valid.`;
          if (!row.paidDate) return `${n}: payment date is missing.`;
          const d = day(row.paidDate);
          if (d < start)
            return `${n}: ${d} is before the bond start (${start}).`;
          if (d >= end)
            return `${n}: ${d} is on or after the maturity date (${end}).`;
          perDay.set(d, (perDay.get(d) || 0) + amount);
        }
        for (const [d, total] of perDay) {
          if (total > 2000)
            return `${d}: deposits total ${currency(total)}, above the ₹2,000 daily limit.`;
        }
      } else {
        const bad = form.sipLedger.some((row) => {
          const paid = Number(row.paidAmount || 0);
          return (
            !row.installmentDate ||
            !Number.isFinite(paid) ||
            paid < 0 ||
            !Number.isFinite(Number(row.dueAmount)) ||
            Number(row.dueAmount) < Number(scheme.minimumAmount) ||
            Number(row.dueAmount) > Number(scheme.maximumAmount)
          );
        });
        if (bad) {
          return `Each SIP installment needs a date and an amount between ${currency(scheme.minimumAmount)} and ${currency(scheme.maximumAmount)}.`;
        }
      }
    } else if (!form.paidAmount || Number(form.paidAmount) <= 0) {
      return "Paid amount must be greater than zero.";
    }
    return null;
  };

  const saveScheme = async (event) => {
    event.preventDefault();
    const problem = validateForm();
    if (problem) {
      errorMessage(problem);
      return;
    }

    setSaving(true);
    const base = {
      schemeId: form.schemeId,
      nomineeId: form.nomineeId,
      paidAmount:
        selectedScheme?.planType === "DAILY_DEPOSIT"
          ? form.dailyDepositLedger.reduce(
              (total, deposit) =>
                total +
                (deposit.accepted === false
                  ? 0
                  : Number(deposit.depositAmount || 0)),
              0,
            )
          : selectedScheme?.planType === "SIP"
            ? form.sipLedger.reduce(
                (total, row) => total + Number(row.paidAmount || 0),
                0,
              )
            : Number(form.paidAmount),
      paidDate: form.paidDate,
      maturityDate: form.maturityDate,
      ...(usesCustomMonthlyTerms(selectedScheme)
        ? {
            profitPercentage: Number(form.profitPercentage),
            tenureMonths: Number(form.tenureMonths),
          }
        : {}),
    };
    const ledgers = {
      profitLedger: normalizeLedgerEntries(form.profitLedger, "profit"),
      reedemLedger: normalizeLedgerEntries(form.reedemLedger, "redeem"),
    };

    try {
      let saved;
      if (isEditing) {
        const id = editingBond.userSchemeId;
        saved = await updateUserSchemeDetails(id, base);
        if (saved) {
          const includeSipLedger =
            selectedScheme?.planType === "SIP" ||
            editingBond.planType === "SIP" ||
            editingBond.schemeType === "SIP";
          const includeDailyDepositLedger =
            selectedScheme?.planType === "DAILY_DEPOSIT" ||
            editingBond.planType === "DAILY_DEPOSIT";
          if (
            selectedScheme?.planType === "PENSION" ||
            editingBond.planType === "PENSION"
          ) {
            saved = true;
          } else {
            saved = await updateUserSchemeLedger(id, {
              ...ledgers,
              ...(includeSipLedger
                ? { sipLedger: normalizeSipLedger(form.sipLedger) }
                : {}),
              ...(includeDailyDepositLedger
                ? {
                    dailyDepositLedger: form.dailyDepositLedger
                      .filter(
                        (deposit) =>
                          deposit.depositDate || deposit.depositAmount,
                      )
                      .map((deposit) => ({
                        depositId: deposit.depositId || null,
                        depositDate: deposit.depositDate,
                        depositAmount: Number(deposit.depositAmount),
                        paymentMode: deposit.paymentMode || null,
                        transactionReference:
                          deposit.transactionReference || null,
                        proofUrl: deposit.proofUrl || null,
                      })),
                  }
                : {}),
            });
          }
        }
      } else {
        saved = await addManualUserScheme({
          userId: user.userId,
          ...base,
          ...ledgers,
          ...(selectedScheme?.planType === "SIP"
            ? { sipLedger: normalizeSipLedger(form.sipLedger) }
            : {}),
          ...(selectedScheme?.planType === "DAILY_DEPOSIT"
            ? {
                dailyDepositLedger: form.dailyDepositLedger.map((deposit) => ({
                  depositId: deposit.depositId || null,
                  depositDate: deposit.depositDate,
                  depositAmount: Number(deposit.depositAmount),
                  paymentMode: deposit.paymentMode || null,
                  transactionReference: deposit.transactionReference || null,
                  proofUrl: deposit.proofUrl || null,
                })),
              }
            : {}),
        });
      }
      if (saved) {
        resetForm();
        await onSaved?.();
      }
    } catch (error) {
      errorMessage(error?.message || "Failed to save scheme");
    } finally {
      setSaving(false);
    }
  };

  /* ------------------------------- nominee ------------------------------- */
  const updateNomineeForm = (event) =>
    setNomineeForm((current) => ({
      ...current,
      [event.target.name]: event.target.value,
    }));

  const saveNominee = async () => {
    const { name, relation, aadhaarNo, phone } = nomineeForm;
    if (!name.trim() || !relation.trim() || !aadhaarNo || !phone) {
      errorMessage("Please fill all nominee details.");
      return;
    }
    setNomineeSaving(true);
    try {
      const nominee = await createAdminUserNominee(user.userId, nomineeForm);
      if (nominee) {
        setNominees((current) => [...current, nominee]);
        setForm((current) => ({ ...current, nomineeId: nominee.nomineeId }));
        setNomineeForm(emptyNominee);
        setNomineeFormOpen(false);
      }
    } finally {
      setNomineeSaving(false);
    }
  };

  /* ---------------- quick ledger edit on existing BondCards ---------------- */
  const updateExistingLedger = (userSchemeId, type, index, field, value) =>
    setLedgerEdits((current) => {
      const key = LEDGER[type].key;
      return {
        ...current,
        [userSchemeId]: {
          ...current[userSchemeId],
          [key]: (current[userSchemeId]?.[key] ?? []).map((entry, i) =>
            i === index ? { ...entry, [field]: value } : entry,
          ),
        },
      };
    });

  const addExistingLedgerRow = (userSchemeId, type) =>
    setLedgerEdits((current) => {
      const key = LEDGER[type].key;
      return {
        ...current,
        [userSchemeId]: {
          ...current[userSchemeId],
          [key]: [
            ...(current[userSchemeId]?.[key] ?? []),
            LEDGER[type].blankExisting(),
          ],
        },
      };
    });

  const saveLedger = async (userSchemeId) => {
    const saved = await updateUserSchemeLedger(
      userSchemeId,
      ledgerEdits[userSchemeId] ?? {},
    );
    if (saved) await onSaved?.();
  };

  /* ----------------------- SIP installment ledger ----------------------- */
  const updateSipInstallment = (userSchemeId, index, field, value) =>
    setSipLedgerEdits((current) => {
      const rows = [...(current[userSchemeId] ?? [])];
      rows[index] = {
        ...(rows[index] || {}),
        [field]: value,
        ...(field === "installmentDate" ? { dueDate: value } : {}),
      };
      return { ...current, [userSchemeId]: rows };
    });

  const addSipInstallmentRow = (userSchemeId) => {
    setSipLedgerEdits((current) => ({
      ...current,
      [userSchemeId]: [
        ...(current[userSchemeId] ?? []),
        {
          installmentDate: "",
          dueDate: "",
          paidDate: "",
          dueAmount: 0,
          paidAmount: 0,
        },
      ],
    }));
    Toast("New row added..", "success");
  };

  const saveSipLedger = async (userSchemeId) => {
    const bond = user?.enrolledSchemes?.find(
      (item) => item.userSchemeId === userSchemeId,
    );

    const installments = sipLedgerEdits[userSchemeId] ?? [];

    if (!installments.length) {
      errorMessage("Please include at least one SIP installment.");
      return;
    }

    const minimumAmount = Number(bond?.minimumAmount ?? 0);
    const maximumAmount = Number(bond?.maximumAmount ?? Number.MAX_VALUE);
    const isNotDaily = bond?.sipFrequency?.toUpperCase() !== "DAILY";

    let failureReason = "";
    const hasInvalidRow = installments.some((row, i) => {
      const dueAmount = Number(row.dueAmount);
      const paidAmount = Number(row.paidAmount || 0);
      const hasDate = Boolean(row.installmentDate || row.dueDate);

      if (isNotDaily && !hasDate) {
        failureReason = `Row ${i + 1}: Missing installment date for a non-daily scheme.`;
        return true;
      }
      if (!Number.isFinite(dueAmount) || dueAmount < 0) {
        failureReason = `Row ${i + 1}: Due amount (${row.dueAmount}) is invalid or negative.`;
        return true;
      }
      if (isNotDaily && minimumAmount > 0 && dueAmount < minimumAmount) {
        failureReason = `Row ${i + 1}: Due amount (${dueAmount}) is less than scheme minimum (${minimumAmount}).`;
        return true;
      }
      if (isNotDaily && dueAmount > maximumAmount) {
        failureReason = `Row ${i + 1}: Due amount (${dueAmount}) exceeds scheme maximum (${maximumAmount}).`;
        return true;
      }
      if (!Number.isFinite(paidAmount) || paidAmount < 0) {
        failureReason = `Row ${i + 1}: Paid amount (${row.paidAmount}) is invalid or negative.`;
        return true;
      }
      if (!isNotDaily && paidAmount > 0 && !row.paidDate) {
        failureReason = `Row ${i + 1}: Missing payment date for a paid installment.`;
        return true;
      }
      return false;
    });

    if (hasInvalidRow) {
      console.error("SIP Ledger Validation Failed:", failureReason);
      errorMessage(
        failureReason ||
          "Enter an installment date and a valid due and paid amount for every row.",
      );
      return;
    }

    setSavingSipLedgerId(userSchemeId);
    try {
      const payload = {
        sipLedger: installments.map((row) => ({
          installmentDate: row.installmentDate || row.dueDate,
          dueDate: row.dueDate || row.installmentDate,
          paidDate: row.paidDate || null,
          dueAmount: Number(row.dueAmount),
          paidAmount: Number(row.paidAmount),
        })),
      };

      const saved = await updateUserSchemeLedger(userSchemeId, payload);
      if (saved) {
        await onSaved?.();
      }
    } catch (error) {
      errorMessage(error?.message || "Failed to save SIP installments.");
    } finally {
      setSavingSipLedgerId(null);
    }
  };

  const updateDailyDeposit = (userSchemeId, index, field, value) =>
    setDailyDepositEdits((current) => {
      const deposits = [...(current[userSchemeId] ?? [])];
      deposits[index] = { ...deposits[index], [field]: value };
      return { ...current, [userSchemeId]: deposits };
    });

  const addDailyDeposit = (userSchemeId) =>
    setDailyDepositEdits((current) => ({
      ...current,
      [userSchemeId]: [
        ...(current[userSchemeId] ?? []),
        { depositDate: "", depositAmount: "" },
      ],
    }));

  const removeDailyDeposit = (userSchemeId, index) =>
    setDailyDepositEdits((current) => ({
      ...current,
      [userSchemeId]: (current[userSchemeId] ?? []).filter(
        (_, rowIndex) => rowIndex !== index,
      ),
    }));

  const saveDailyDeposits = async (userSchemeId) => {
    const bond = user?.enrolledSchemes?.find(
      (item) => item.userSchemeId === userSchemeId,
    );
    const deposits = (dailyDepositEdits[userSchemeId] ?? []).filter(
      (deposit) => deposit.depositDate || deposit.depositAmount !== "",
    );
    if (!bond || !deposits.length) {
      errorMessage("Add at least one valid daily deposit.");
      return;
    }

    const startDate = toDateInputValue(bond.paidDate);
    const maturityDate = toDateInputValue(bond.maturityDate);
    const dailyTotals = new Map();
    for (const [index, deposit] of deposits.entries()) {
      const amount = Number(deposit.depositAmount);
      if (
        !deposit.depositDate ||
        !Number.isFinite(amount) ||
        amount < Number(bond.minimumAmount) ||
        amount > 2000
      ) {
        errorMessage(
          `Deposit ${index + 1} must be dated and between ${currency(Number(bond.minimumAmount))} and ₹2,000.`,
        );
        return;
      }
      if (
        (startDate && deposit.depositDate < startDate) ||
        (maturityDate && deposit.depositDate >= maturityDate)
      ) {
        errorMessage(`Deposit ${index + 1} must fall within the scheme term.`);
        return;
      }
      dailyTotals.set(
        deposit.depositDate,
        (dailyTotals.get(deposit.depositDate) ?? 0) + amount,
      );
    }
    const overLimit = [...dailyTotals].find(([, amount]) => amount > 2000);
    if (overLimit) {
      errorMessage(
        `Deposits on ${overLimit[0]} exceed the ₹2,000 daily limit.`,
      );
      return;
    }

    setSavingSipLedgerId(userSchemeId);
    try {
      const saved = await updateUserSchemeLedger(userSchemeId, {
        dailyDepositLedger: deposits.map((deposit) => ({
          depositId: deposit.depositId || null,
          depositDate: deposit.depositDate,
          depositAmount: Number(deposit.depositAmount),
          paymentMode: deposit.paymentMode || null,
          transactionReference: deposit.transactionReference || null,
          proofUrl: deposit.proofUrl || null,
        })),
      });
      if (saved) await onSaved?.();
    } catch (error) {
      errorMessage(error?.message || "Failed to save daily deposits.");
    } finally {
      setSavingSipLedgerId(null);
    }
  };

  /* ------------------------------ bond upload ------------------------------ */
  const updateBondForm = (userSchemeId, field, value) =>
    setBondForms((current) => ({
      ...current,
      [userSchemeId]: { ...current[userSchemeId], [field]: value },
    }));

  const updateBond = async (bond) => {
    const details = bondForms[bond.userSchemeId] ?? {};
    if (!details.bondNumber && !details.image) return;

    setSavingBond(true);
    const payload = new FormData();
    if (details.bondNumber) payload.append("bondNumber", details.bondNumber);
    try {
      if (details.image) {
        payload.append("image", await prepareBondUpload(details.image));
      }
      const saved = await addBond(
        user.userId,
        bond.userSchemeId,
        payload,
        true,
      );
      if (saved) await onSaved?.();
    } catch (error) {
      errorMessage(
        error?.message || "Failed to save bond details. Please try again.",
      );
      console.error("Failed to save bond details:", error);
    } finally {
      setSavingBond(false);
    }
  };

  const onViewBond = async (bond) => {
    setViewingBond(bond);
    if (!viewUserDetails) await getUserFullDetails(currentUserId);
  };

  const updateProfileForm = (event) => {
    const { name, value, type, checked } = event.target;
    setProfileForm((current) => ({
      ...current,
      [name]: type === "checkbox" ? checked : value,
    }));
  };

  const saveUserProfile = async (event) => {
    event.preventDefault();
    setProfileSaving(true);
    try {
      const updated = await updateAdminUserProfile(currentUserId, {
        name: profileForm.name.trim(),
        phone: profileForm.phone.trim(),
        dob: profileForm.dob || null,
        maritalStatus: profileForm.maritalStatus || "",
        aadharNo: profileForm.aadharNo.trim(),
        address: profileForm.address.trim(),
        guardianName: profileForm["guardian.name"].trim(),
        guardianRelation: profileForm["guardian.relation"].trim(),
        bankName: profileForm.bankName.trim(),
        accountNumber: profileForm.accountNumber.trim(),
        ifscCode: profileForm.ifscCode.trim().toUpperCase(),
        accountHolderName: profileForm.accountHolderName.trim(),
        active: profileForm.active,
      });
      if (!updated) return;
      setViewUserDetails(updated);
      setProfileEditOpen(false);
      await onSaved?.();
    } catch (error) {
      errorMessage(error?.message || "Failed to update user details.");
    } finally {
      setProfileSaving(false);
    }
  };

  const openProfileEditor = async () => {
    try {
      const [details, userNominees] = await Promise.all([
        viewUserDetails ?? getUserFullDetails(currentUserId),
        fetchAdminUserNominees(currentUserId),
      ]);
      if (details) setViewUserDetails(details);
      setNominees(Array.isArray(userNominees) ? userNominees : []);
      setProfileForm({
        name: details?.name ?? user?.name ?? "",
        email: details?.email ?? user?.email ?? "",
        phone: details?.phone ?? user?.phone ?? "",
        dob: toDateInputValue(details?.dob),
        maritalStatus: details?.maritalStatus ?? "",
        aadharNo: details?.aadhaarNo ?? details?.aadharNo ?? "",
        address: details?.address ?? "",
        "guardian.name": details?.gaurdianName ?? details?.guardianName ?? "",
        "guardian.relation": details?.guardianRelation ?? "",
        bankName: details?.bankName ?? "",
        accountNumber: details?.accountNo ?? details?.accountNumber ?? "",
        ifscCode: details?.ifsc ?? details?.ifscCode ?? "",
        accountHolderName: details?.accountHolderName ?? "",
        active: user?.isActive ?? user?.active ?? user?.status !== "Inactive",
      });
      setProfileEditOpen(true);
    } catch (error) {
      errorMessage(error?.message || "Failed to load user details.");
    }
  };

  const saveUserNominee = async (nomineeId, nominee) => {
    try {
      const updated = await updateAdminUserNominee(currentUserId, nomineeId, {
        name: nominee.name.trim(),
        relation: nominee.relation.trim(),
        aadhaarNo: nominee.aadhaarNo.trim(),
        phone: nominee.phone.trim(),
      });
      if (!updated) return;
      setNominees((current) =>
        current.map((item) =>
          item.nomineeId === nomineeId ? { ...item, ...updated } : item,
        ),
      );
    } catch (error) {
      errorMessage(error?.message || "Failed to update nominee.");
    }
  };

  const removeUserNominee = async (nomineeId) => {
    try {
      const deleted = await deleteAdminUserNominee(currentUserId, nomineeId);
      if (deleted) {
        setNominees((current) =>
          current.filter((item) => item.nomineeId !== nomineeId),
        );
        setForm((current) =>
          current.nomineeId === nomineeId
            ? { ...current, nomineeId: "" }
            : current,
        );
      }
    } catch (error) {
      errorMessage(error?.message || "Failed to delete nominee.");
    }
  };

  /* --------------------------------- render --------------------------------- */
  const showLedgers =
    selectedScheme?.planType === "PENSION" ||
    selectedScheme?.payoutFrequency !== "tenure-complete";

  return (
    <div className="fixed inset-0 z-50 flex justify-end">
      <div
        className="absolute inset-0 bg-black/60 backdrop-blur-[2px]"
        onClick={onClose}
      />
      <div className="relative flex h-full w-full flex-col bg-[#111827] shadow-2xl shadow-black/50 sm:w-110 animate-[slideIn_.25s_ease-out]">
        <style>{`@keyframes slideIn { from { transform: translateX(100%); } to { transform: translateX(0); } }`}</style>

        {/* Header */}
        <div className="flex items-start justify-between border-b border-slate-800 px-6 py-5">
          <div className="flex items-center gap-3">
            <div className="flex h-12 w-12 items-center justify-center rounded-full bg-teal-500 font-[Space_Grotesk] text-sm font-semibold text-slate-950">
              {initials(user.name)}
            </div>
            <div>
              <h2 className="font-[Space_Grotesk] text-lg font-semibold text-slate-100">
                {user.name}
              </h2>
              <p className="text-[10px] text-slate-500">{user.id}</p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="rounded-full p-2 text-slate-500 transition hover:bg-white/5 hover:text-slate-200 focus:outline-none focus-visible:ring-2 focus-visible:ring-teal-500"
            aria-label="Close panel"
          >
            <X className="h-5 w-5 transition-transform duration-300 hover:rotate-90 hover:cursor-pointer hover:text-white" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto px-6 py-5">
          {/* Contact + status */}
          <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
            <span className="inline-flex items-center gap-1.5 text-sm text-slate-400">
              <Calendar className="h-3.5 w-3.5" /> Joined {user.joined}
            </span>
            <StatusPill status={user.status} />
          </div>

          <div className="mb-6 space-y-2 rounded-xl border border-slate-800 bg-white/2 p-4">
            <div className="flex items-center gap-2 text-sm text-slate-300">
              <HandCoins className="h-4 w-4 text-slate-500" />
              <span className="font-medium">
                Total invested:{" "}
                <span className="text-slate-100">
                  {currency(totalPrincipal)}
                </span>
              </span>
            </div>
            <div className="flex items-center gap-2 text-sm text-slate-300">
              <Mail className="h-4 w-4 text-slate-500" /> {user.email}
            </div>
            <div className="flex items-center gap-2 text-sm text-slate-300">
              <IdCardIcon className="h-4 w-4 text-slate-500" />
              {user.aadhaarNo.length == 12
                ? formatEvery4Digits(user.aadhaarNo)
                : "N/A"}
            </div>
            <div className="flex items-center gap-2 text-sm text-slate-300">
              <Phone className="h-4 w-4 text-slate-500" />
              <span className="font-semibold text-slate-100">+91</span>{" "}
              {user.phone || "N/A"}
            </div>
            <button
              type="button"
              onClick={openProfileEditor}
              className="mt-2 flex w-full items-center justify-center gap-2 rounded-lg border border-teal-700/70 px-3 py-2 text-sm font-medium text-teal-300 transition hover:bg-teal-500/10"
            >
              <Pencil className="h-4 w-4" />
              Edit user details
            </button>
          </div>

          <SchemeManagementPanel
            formTopRef={formTopRef}
            isEditing={isEditing}
            editingBond={editingBond}
            form={form}
            addFormOpen={addFormOpen}
            setAddFormOpen={setAddFormOpen}
            updateForm={updateForm}
            schemes={schemes}
            selectedScheme={selectedScheme}
            sipLedger={form.sipLedger}
            onSipInstallmentChange={updateSipFormInstallment}
            onAddSipInstallment={addSipFormInstallment}
            onRemoveSipInstallment={removeSipFormInstallment}
            dailyDepositLedger={form.dailyDepositLedger}
            onDailyDepositChange={updateDailyDepositForm}
            onAddDailyDeposit={addDailyDepositForm}
            onRemoveDailyDeposit={removeDailyDepositForm}
            nominees={nominees}
            nomineeFormOpen={nomineeFormOpen}
            setNomineeFormOpen={setNomineeFormOpen}
            nomineeForm={nomineeForm}
            updateNomineeForm={updateNomineeForm}
            saveNominee={saveNominee}
            nomineeSaving={nomineeSaving}
            updateFormLedger={updateFormLedger}
            addFormLedgerRow={addFormLedgerRow}
            showLedgers={showLedgers}
            saveScheme={saveScheme}
            saving={saving}
            resetForm={resetForm}
          />

          <EnrolledSchemes
            bonds={sortedBonds}
            user={user}
            ledgerEdits={ledgerEdits}
            bondForms={bondForms}
            nominees={nominees}
            onProfitFieldChange={(id, index, field, value) =>
              updateExistingLedger(id, "profit", index, field, value)
            }
            onRedeemFieldChange={(id, index, field, value) =>
              updateExistingLedger(id, "redeem", index, field, value)
            }
            onAddProfitRow={(id) => addExistingLedgerRow(id, "profit")}
            onAddRedeemRow={(id) => addExistingLedgerRow(id, "redeem")}
            onSaveLedgers={saveLedger}
            sipLedgerEdits={sipLedgerEdits}
            onSipInstallmentChange={updateSipInstallment}
            onAddSipInstallment={addSipInstallmentRow}
            onSaveSipLedger={saveSipLedger}
            dailyDepositEdits={dailyDepositEdits}
            onDailyDepositChange={updateDailyDeposit}
            onAddDailyDeposit={addDailyDeposit}
            onRemoveDailyDeposit={removeDailyDeposit}
            onSaveDailyDeposits={saveDailyDeposits}
            savingSipLedgerId={savingSipLedgerId}
            onStartEditingScheme={startEditingScheme}
            onBondFormChange={updateBondForm}
            onSaveBond={updateBond}
            onViewBond={onViewBond}
            savingBond={savingBond}
            setSavingBond={setSavingBond}
            viewUser={viewUserDetails}
            logoUrl="/logo.png"
            watermarkUrl="/logo.png"
            stampUrl="/stamp.png"
            profilePhoto="/profile.jpg"
          />
        </div>

        {/* <div className="border-t border-slate-800 px-6 py-4">
          <button className="flex w-full items-center justify-center gap-2 rounded-lg bg-teal-500 px-4 py-2.5 text-sm font-medium text-slate-950 transition hover:bg-teal-400 focus:outline-none focus-visible:ring-2 focus-visible:ring-teal-500 focus-visible:ring-offset-2 focus-visible:ring-offset-[#111827]">
            <User className="h-4 w-4" /> Manage Users here
          </button>
        </div> */}
      </div>

      <CertificateLightbox
        key={viewingBond?.userSchemeId || viewingBond?.id || "none"}
        bond={viewingBond}
        userName={user?.name}
        userData={viewUserDetails}
        scheme={viewingBond?.schemeName || viewingBond?.scheme || user?.scheme}
        onClose={() => setViewingBond(null)}
      />
      {profileEditOpen && (
        <AddUser
          isEditing
          newUserForm={profileForm}
          updateNewUserForm={updateProfileForm}
          setShowAddUserModal={setProfileEditOpen}
          handleCreateManualUser={saveUserProfile}
          creatingUser={profileSaving}
          nominees={nominees}
          onSaveNominee={saveUserNominee}
          onDeleteNominee={removeUserNominee}
          active={profileForm.active}
        />
      )}
    </div>
  );
}
