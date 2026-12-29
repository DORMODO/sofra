import AuthButton from "@/components/auth-button";
import { AppAuthProvider } from "@/providers/app-auth-provider";
import { AppContextProvider } from "@/providers/app-context-provider";
import "@/styles/globals.css";

import { Citrus } from "lucide-react";
import Link from "next/link";
import type React from "react"; // Import React



export const metadata = {
  title: "Sofra · Restaurant Guide",
  description: "Discover and review local restaurants",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <AppAuthProvider>
      <AppContextProvider>
        <html lang="en">
          <body id="top" className="font-sans">
            <header className="topbar">
              <Link href="/" className="wordmark"><Citrus size={33} strokeWidth={2.4}/>Sofra</Link>
              <nav><Link href="/#explore">Explore</Link><AuthButton/></nav>
            </header>
            {process.env.NEXT_PUBLIC_SOFRA_DEMO === "true" && (
              <p className="text-center text-sm px-3 pb-4 text-muted-foreground">
                Live demo · Fictional restaurants · Your reviews stay in this browser for 24 hours.
              </p>
            )}
            {children}
            <footer className="guide-footer"><span>Sofra</span><a href="#top">Back to top ↑</a></footer>
          </body>
        </html>
      </AppContextProvider>
    </AppAuthProvider>
  );
}
