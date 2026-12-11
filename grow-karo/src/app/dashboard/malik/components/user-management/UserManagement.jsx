import React, { useCallback, useEffect, useMemo, useState } from "react";
import Toolbar from "./Toolbar";
import { errorMessage } from "@/components/Message";
import {
  createManualUser,
  fetchAllUsers,
} from "../../../../../../services/malikService";
import { TableRowLoader } from "@/loader/TableRowLoader";
import dynamic from "next/dynamic";
import { sanitizePayload, sanitizeQuery, validatePayload } from "./format";
// import { AddUser } from "./AddUser";
const AddUser = dynamic(() => import("./AddUser"), {
  loading: () => (
    <div className="p-4 h-7 w-7 z-60 animate-pulse justify-center flex items-center text-center text-slate-400"></div>
  ),
  ssr: false,
});

const AddBulkUserModal = dynamic(() => import("./AddBulkUserModal"), {
  loading: () => (
    <div className="p-4 h-7 w-7 z-60 animate-pulse justify-center flex items-center text-center text-slate-400"></div>
  ),
  ssr: false,
});

const UserDrawer = dynamic(() => import("./UserDrawer"), {
  //use professional loading skeleton for this drawer, as it is a large component and takes time to load
  loading: () => (
    <div className="p-4 h-7 w-7 z-60 animate-pulse justify-center flex items-center text-center text-slate-400"></div>
  ),
  ssr: false,
});
const UserCardList = dynamic(() => import("./UserCardList"), {
  //use professional loading skeleton for this cardlist, to look like a card is loading, as it is a large component and takes time to load
  loading: () => (
    <div className="p-4 h-7 w-7 z-60 animate-pulse justify-center flex items-center text-center text-slate-400"></div>
  ),
  ssr: false,
});
const UserTable = dynamic(() => import("./UserTable"), {
  loading: () => <TableRowLoader colspan={5} loading={"user Details"} />,
  ssr: false,
});

const EMPTY_NEW_USER = {
  name: "",
  email: "",
  phone: "",
  passwordHash: "",
  dob: "",
  maritalStatus: "Single",
  aadharNo: "",
  address: "",
};

export default function UserManagement() {
  const [query, setQuery] = useState("");
  const [statusFilter, setStatusFilter] = useState("all");
  const [schemeFilter, setSchemeFilter] = useState("all");
  const [sortDesc, setSortDesc] = useState(true);
  const [selected, setSelected] = useState(null);
  const [users, setUsers] = useState([]);
  const [schemes, setSchemes] = useState([]);
  const [showAddUserModal, setShowAddUserModal] = useState(false);
  const [showBulkUserModal, setShowBulkUserModal] = useState(false);
  const [newUserForm, setNewUserForm] = useState(EMPTY_NEW_USER);
  const [creatingUser, setCreatingUser] = useState(false);
  // Pagination
  const [currentPage, setCurrentPage] = useState(1);
  const [pageSize, setPageSize] = useState(5);
  const [totalUsers, setTotalUsers] = useState(0);
  const [loading, setLoading] = useState(false);
  // debounce only the `query` value itself — everything downstream reacts to
  // the debounced value instead of the raw keystroke-by-keystroke one
  const [debouncedQuery, setDebouncedQuery] = useState(query);

  const filtered = useMemo(() => {
    // Parse and normalize admin emails ONCE outside the filter loop
    const adminEmails =
      process.env.NEXT_PUBLIC_ADMIN_EMAILS?.split(",")
        .map((e) => e.trim().toLowerCase())
        .filter(Boolean) ?? [];
    const lowerQuery = query ? query.toLowerCase() : "";

    return users.filter((u) => {
      const userEmail = u.email?.toLowerCase() ?? "";

      // 1. Immediately exclude admin users
      if (adminEmails.includes(userEmail)) {
        return false;
      }

      // 2. Check query match across name, email, or id
      const matchesQuery =
        !lowerQuery ||
        u.name?.toLowerCase().includes(lowerQuery) ||
        userEmail.includes(lowerQuery) ||
        (u.userId ?? u.id)?.toLowerCase().includes(lowerQuery);

      // Scheme filtering is performed by the paginated API, which has scheme IDs.
      const matchesStatus = statusFilter === "all" || u.status === statusFilter;
      return matchesQuery && matchesStatus;
    });
  }, [query, users, statusFilter]);

  const fetchAllUser = useCallback(
    async (signal) => {
      setLoading(true);
      try {
        const res = await fetchAllUsers(
          debouncedQuery,
          currentPage,
          pageSize,
          schemeFilter,
          sortDesc,
          { signal },
        );
        if (!res || !Array.isArray(res.content)) {
          setUsers([]);
          return;
        }
        // console.log(res)
        setUsers(res.content);
        setTotalUsers(res.totalElements);
      } catch (e) {
        if (e.name === "AbortError" || e.name === "CanceledError") return;
        console.warn(e);
        // errorMessage("something went wrong, try later..");
      } finally {
        setLoading(false);
      }
    },
    [currentPage, pageSize, debouncedQuery, schemeFilter, sortDesc],
  );
  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedQuery(sanitizeQuery(query));
    }, 700); // adjust delay to taste
    return () => clearTimeout(timer);
  }, [query]);

  useEffect(() => {
    const controller = new AbortController();
    // This effect starts the request; fetchAllUser updates loading as part of its lifecycle.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    fetchAllUser(controller.signal);
    return () => controller.abort();
  }, [fetchAllUser]);

  const updateNewUserForm = (event) => {
    const { name, value } = event.target;
    setNewUserForm((current) => ({ ...current, [name]: value }));
  };

  const handleCreateManualUser = async (event) => {
    event.preventDefault();

    const name = newUserForm.name.trim();
    const email = newUserForm.email.trim();
    const phone = newUserForm.phone.trim();
    const passwordHash = newUserForm.passwordHash.trim();

    if (!name || !email || !phone || !passwordHash) {
      errorMessage("Name, email, phone, and password are required.");
      return;
    }

    setCreatingUser(true);
    // console.log(newUserForm);
    const sanitizedPayload = sanitizePayload(newUserForm);
    const validationResult = validatePayload(sanitizedPayload);

    if (!validationResult.isValid) {
      errorMessage(validationResult.errors.join(" "));
      setCreatingUser(false);
      return;
    }
    // console.log("Sanitized Payload:", sanitizedPayload);
    // console.log(validationResult);

    try {
      const response = await createManualUser(newUserForm);
      if (!response) {
        return;
      }

      setShowAddUserModal(false);
      setNewUserForm(EMPTY_NEW_USER);
      await fetchAllUser();
    } catch (error) {
      console.error("Failed to create manual user:", error);
      errorMessage(error.message || "Unable to add user right now.");
    } finally {
      setCreatingUser(false);
    }
  };

  return (
    <div className={`min-h-screen bg-inherit font-sans md:zoom-[0.9] ${loading ? "cursor-wait" : ""}`}>
      <style>{`
        @import url('https://fonts.googleapis.com/css2?family=Space+Grotesk:wght@500;600;700&family=Inter:wght@400;500;600&display=swap');
        .font-sans { font-family: 'Inter', ui-sans-serif, system-ui, sans-serif; }
      `}</style>

      <div className="mx-auto max-w-6xl">
        <Toolbar
          query={query}
          onQueryChange={(value) => {
            setQuery(value);
            setCurrentPage(1);
          }}
          statusFilter={statusFilter}
          onStatusChange={setStatusFilter}
          schemeFilter={schemeFilter}
          onSchemeChange={(value) => {
            setSchemeFilter(value);
            setCurrentPage(1);
          }}
          sortDesc={sortDesc}
          onToggleSort={() => {
            setSortDesc((value) => !value);
            setCurrentPage(1);
          }}
          onAddUserClick={() => setShowAddUserModal(true)}
          onAddBulkUserClick={() => setShowBulkUserModal(true)}
          loading={loading}
          schemes={schemes}
        />

        {/* <p className="mb-3 text-sm text-slate-400">
          {filtered.length} user{filtered.length !== 1 ? "s" : ""} found
        </p> */}

        <UserTable
          users={filtered}
          onSelect={setSelected}
          currentPage={currentPage}
          loading={loading}
          pageSize={pageSize}
          totalItems={totalUsers}
          onPageChange={setCurrentPage}
          onPageSizeChange={setPageSize}
        />
        {/* on mobile size */}
        <UserCardList users={filtered} onSelect={setSelected} />
      </div>

      {showAddUserModal && (
        <AddUser
          handleCreateManualUser={handleCreateManualUser}
          newUserForm={newUserForm}
          updateNewUserForm={updateNewUserForm}
          setShowAddUserModal={setShowAddUserModal}
          creatingUser={creatingUser}
        />
      )}

      {showBulkUserModal && (
        <AddBulkUserModal
          isOpen={showBulkUserModal}
          onClose={() => setShowBulkUserModal(false)}
          onUsersAdded={fetchAllUser}
        />
      )}

      <UserDrawer
        user={selected}
        onClose={() => setSelected(null)}
        onSaved={async () => {
          await fetchAllUser();
          setSelected(null);
        }}
        schemes={schemes}
        setSchemes={setSchemes}
      />
    </div>
  );
}
