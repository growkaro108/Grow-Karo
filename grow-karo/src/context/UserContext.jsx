"use client";
import react, {
  createContext,
  useCallback,
  useEffect,
  useMemo,
  useState,
} from "react";
import {
  allRounderMessage,
  confirmMessage,
  errorMessage,
  infoMessage,
  successMessage,
} from "@/components/Message";
import { useRouter } from "next/navigation";
import {
  deleteSecureCookie,
  getSecureCookie,
  setSecureCookie,
} from "./cookiesManagement";
import {
  getAllUsersScheme,
  getAllUserTransaction,
  getNominees,
  logoutApi,
} from "../../services/grahakService";
import { employeeLogout } from "@/api/employeeApi";
import { useLoader } from "./LoaderContext";
import { storage } from "../../services/storageService";
import { getAllPlans } from "@/api/generalApi";

export const userContext = createContext({});
export const UserProvider = ({ children }) => {
  const [authUser, setAuthUser] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [portfolio, setPortfolio] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [nominees, setNominees] = useState(null);
  const [nomineeId, setNomineeId] = useState("");
  const [schemes, setSchemes] = useState([]);
  const [hasPendingWithdrawal, setHasPendingWithdrawal] = useState(false);

  const { showLoader, hideLoader } = useLoader();

  const router = useRouter();

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        setIsLoading(true);
        const user = await getSecureCookie("authUser");
        if (!cancelled && user?.data) {
          setAuthUser(user.data);
        }
      } catch (err) {
        console.error("Failed to load auth user cookie", err);
      } finally {
        if (!cancelled) setIsLoading(false);
      }
    })();

    return () => {
      cancelled = true;
    };
  }, []);

  const updateAuthUser = useCallback(async (user) => {
    if (!user) return;
    const status = await deleteSecureCookie("authUser");
    if (status.success) {
      const status = await setSecureCookie("authUser", user);
      if (status.success) {
        setAuthUser(user);
      }
    }
  }, []);

  const fetchPortfolio = useCallback(async () => {
    const userId = authUser?.id;
    if (!userId) return;
    try {
      setIsLoading(true);
      const response = await getAllUsersScheme(authUser?.id);
      // console.log(response.data);
      if (response.status === "success" && response.data) {
        setPortfolio(response.data);
      } else {
        allRounderMessage(response);
        setPortfolio([]);
      }
    } catch (error) {
      errorMessage("something went wrong");
      setPortfolio([]);
      console.error("Error fetching holdings:", error);
    } finally {
      setTimeout(() => {
        setIsLoading(false);
      }, 300);
    }
  }, [authUser]);

  const updateUserPortfolio = useCallback((newPortfolio) => {
    setPortfolio(newPortfolio);
  }, []);

  const FetchTransactions = useCallback(async () => {
    const userId = authUser?.id;
    if (!userId) return;
    try {
      // console.log("called")

      const storedTransactions = storage.getWithTTL(
        "transactions",
        null,
        "local",
      );
      if (storedTransactions) {
        setTransactions(storedTransactions);
        return;
      }
      setIsLoading(true);
      const res = await getAllUserTransaction(userId);
      if (res.status === "success") {
        //set transaction to storage with ttl of 1 min
        storage.setWithTTL("transactions", res.data, "local", 60);
        setTransactions(res.data);
        return;
      } else {
        errorMessage(res.message);
        console.table(res);
        return;
      }
    } catch (error) {
      console.log(error);
    } finally {
      setIsLoading(false);
    }
  }, [authUser]);

  const getAllSchemes = useCallback(
    async (category) => {
      try {
        // console.log("scheme fetched from context");
        const storedSchemes = storage.getWithTTL(
          `schemes:${category}`,
          null,
          "session",
        );
        if (storedSchemes) {
          setSchemes(storedSchemes);
          return;
        }
        showLoader("Getting best scheme for you...");
        const response = await getAllPlans(category);
        // console.log("Api called")
        if (response.status === "success") {
          storage.setWithTTL(
            `schemes:${category}`,
            response.data,
            "session",
            60,
          );
          setSchemes(response.data ?? []);
        } else {
          allRounderMessage(response);
        }
      } catch (error) {
        console.error("Failed to fetch plans:", error);
        errorMessage("Something went wrong..");
      } finally {
        hideLoader();
      }
    },
    [hideLoader, showLoader],
  );

  const logout = useCallback(async () => {
    
    try {
      if (authUser?.id && authUser?.name) {
        let response = await confirmMessage(
          "you want to logout",
          "Are you sure?",
        );
        if (response) {
          showLoader("Logging out...");
          if (authUser?.role === "EMPLOYEE") {
            await employeeLogout();
          } else {
            const response = await logoutApi(authUser?.id, authUser?.name);
            if (response.status !== "success") {
              errorMessage("Logout failed", "Logout");
              return;
            }
          }
          await deleteSecureCookie("authToken");
          const status = await deleteSecureCookie("authUser");
          if (typeof window !== "undefined") {
            localStorage.clear();
          }
          if (status.success) {
            setAuthUser(null);
            router.replace("/auth");
            router.refresh();
            // console.log(authUser)
            successMessage("Logout successfully", "Logout");
          } else {
            errorMessage("Logout failed", "Logout");
          }
        } else {
          infoMessage("Logout cancelled...");
        }
      } else {
        infoMessage("No user logged in...");
        router.push("/");
      }
    } catch (error) {
      console.error("logout error:", error);
    } finally {
      hideLoader();
    }
  }, [authUser, hideLoader, router, showLoader]);

  const getUserDataFromContext = useCallback(async () => {
    if (authUser !== null) return authUser;
    try {
      const user = await getSecureCookie("authUser");
      if (user?.data) {
        setAuthUser(user.data);
      }
      return user?.data ?? null;
    } catch (error) {
      console.error("Failed to get data", error);
      return null;
    }
  }, [authUser]);

  const FetchNominees = useCallback(async () => {
    if (!authUser?.id) return;
    try {
      // setIsLoading(true);
      const res = await getNominees(authUser?.id);
      // console.log(res);
      res ? setNominees(res) : setNominees([]);
    } catch (error) {
      console.log(error);
      setNominees([]);
    }
  }, [authUser]);

  const contexValue = useMemo(
    () => ({
      authUser,
      setAuthUser,
      isLoading,
      setIsLoading,
      logout,
      getUserDataFromContext,
      portfolio,
      updateUserPortfolio,
      fetchPortfolio,
      transactions,
      FetchTransactions,
      updateAuthUser,
      nominees,
      FetchNominees,
      nomineeId,
      setNomineeId,
      getAllSchemes,
      setSchemes,
      schemes,
      hasPendingWithdrawal,
      setHasPendingWithdrawal,
    }),
    [
      authUser,
      isLoading,
      logout,
      getUserDataFromContext,
      portfolio,
      updateUserPortfolio,
      fetchPortfolio,
      transactions,
      FetchTransactions,
      updateAuthUser,
      nominees,
      FetchNominees,
      nomineeId,
      getAllSchemes,
      schemes,
      hasPendingWithdrawal,
    ],
  );
  return (
    <userContext.Provider value={contexValue}>{children}</userContext.Provider>
  );
};
