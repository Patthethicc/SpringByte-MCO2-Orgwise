import type { ReactNode } from 'react';
import { Outlet } from 'react-router-dom';
import NavBar from './NavBar';

/**
 * Provides a consistent navigation and content region for routed pages.
 *
 * @param props.children optional page; when omitted the router's {@link Outlet} is rendered
 * @returns The shared navigation and main landmark with a keyboard skip link.
 */
export default function Layout({ children }: { children?: ReactNode }) {
  return (
    <div className="min-h-screen bg-gray-50">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-10 focus:rounded focus:bg-white focus:px-4 focus:py-2 focus:text-indigo-800"
      >
        Skip to content
      </a>
      <NavBar />
      <main id="main-content" tabIndex={-1} className="mx-auto max-w-6xl px-4 py-6 sm:px-6 sm:py-8">
        {children ?? <Outlet />}
      </main>
    </div>
  );
}
