import { Geist, Geist_Mono } from "next/font/google";
import "./globals.css";
import Navbar from "@/components/Navbar";
import { UserProvider } from "@/context/UserContext";
import { AdminContextProvider } from "@/context/AdminContext";
import { LoaderProvider } from "@/context/LoaderContext";
import GlobalLoader from "@/loader/GlobalLoader";
import { RemitterProvider } from "@/context/RemitterContext";

const geistSans = Geist({
  variable: "--font-geist-sans",
  subsets: ["latin"],
});

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

export const metadata = {
  title: "Grow-Karo",
  description: "created by Anand",
  icons: {
    icon: "/growkarologo.webp",
    shortcut: "/growkarologo.webp",
    apple: "/growkarologo.webp",
  },
};

export default function RootLayout({ children }) {
  return (
    <html
      lang="en"
      className={`${geistSans.variable} ${geistMono.variable} h-full antialiased scrollbar-thin scrollbar-thumb-teal-500 scrollbar-track-transparent`}
    >
      <body className="min-h-full flex flex-col">
        <LoaderProvider>
          <AdminContextProvider>
            <RemitterProvider>
              <UserProvider>
                <Navbar />
                {children}
                <GlobalLoader />
              </UserProvider>
            </RemitterProvider>
          </AdminContextProvider>
        </LoaderProvider>
      </body>
    </html>
  );
}
