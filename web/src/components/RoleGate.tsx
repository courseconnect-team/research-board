'use client';

import React from 'react';
import { useMe } from '@/api/hooks';
import type { Role } from '@/api/types';
import EmptyState from './EmptyState';

/**
 * Hides a page from roles that can't use it. The API enforces the same
 * rules; this only avoids showing a page full of 403s.
 */
export default function RoleGate({
  roles,
  children,
}: {
  roles: Role[];
  children: React.ReactNode;
}) {
  const me = useMe();
  if (!me.data) return null;
  if (!roles.includes(me.data.role)) {
    return (
      <EmptyState
        title="Not available"
        message="Your account doesn't have access to this page."
      />
    );
  }
  return <>{children}</>;
}
