'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { Badge, Box, Tab, Tabs, Typography } from '@mui/material';
import { usePendingFacultyCount } from '@/api/hooks';
import RoleGate from '@/components/RoleGate';
import { brand } from '@/theme/theme';

export default function AdminLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const pending = usePendingFacultyCount(true);
  const tab = pathname.startsWith('/admin/users') ? '/admin/users' : '/admin/faculty-requests';

  return (
    <RoleGate roles={['ADMIN']}>
      <Typography variant="h4" component="h1" sx={{ fontWeight: 700, color: brand.ink, mb: 2 }}>
        Admin
      </Typography>
      <Box sx={{ borderBottom: 1, borderColor: 'divider', mb: 3 }}>
        <Tabs value={tab}>
          <Tab
            value="/admin/faculty-requests"
            component={Link}
            href="/admin/faculty-requests"
            label={
              <Badge color="secondary" badgeContent={pending.data?.pending ?? 0} sx={{ pr: 1.5 }}>
                Faculty requests
              </Badge>
            }
          />
          <Tab value="/admin/users" component={Link} href="/admin/users" label="Users" />
        </Tabs>
      </Box>
      {children}
    </RoleGate>
  );
}
