import { useSyncExternalStore } from 'react';

let pendingPathname: string | null = null;
const listeners = new Set<() => void>();

export const setPendingNavigationPathname = (pathname: string | null) => {
  if (pendingPathname === pathname) {
    return;
  }
  pendingPathname = pathname;
  listeners.forEach((listener) => listener());
};

const subscribe = (listener: () => void) => {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
};

export const usePendingNavigationPathname = () =>
  useSyncExternalStore(
    subscribe,
    () => pendingPathname,
    () => null,
  );
