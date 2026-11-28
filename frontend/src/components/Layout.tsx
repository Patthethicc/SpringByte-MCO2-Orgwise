import type { ReactNode } from 'react';
import { Outlet } from 'react-router-dom';
import NavBar from './NavBar';

/**
 * Shared signed-in shell: top navigation plus a centred content column.
 *
 * @param props.children optional page; when omitted the router's {@link Outlet} is rendered
 */
export default function Layout({ children }: { children?: ReactNode }) {
  return (
    <div className="min-h-screen bg-gray-50">
      <NavBar />
      <main className="mx-auto max-w-6xl px-4 py-6">{children ?? <Outlet />}</main>
    </div>
  );
}
