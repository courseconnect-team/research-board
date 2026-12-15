'use client';

import Link from 'next/link';
import {
  Alert,
  Box,
  Button,
  Card,
  CircularProgress,
  Stack,
  Typography,
} from '@mui/material';
import { useMyApplications } from '@/api/hooks';
import EmptyState from '@/components/EmptyState';
import RoleGate from '@/components/RoleGate';
import StatusChip from '@/components/StatusChip';
import { formatInstant } from '@/lib/format';
import { brand } from '@/theme/theme';

function MyApplicationsList() {
  const apps = useMyApplications();

  if (apps.isLoading) {
    return (
      <Box sx={{ display: 'grid', placeItems: 'center', py: 8 }}>
        <CircularProgress />
      </Box>
    );
  }
  if (apps.isError) return <Alert severity="error">Couldn&apos;t load your applications.</Alert>;
  if (!apps.data?.length) {
    return (
      <EmptyState
        title="No applications yet"
        message="When you apply to a research position, you can follow its status here."
        action={
          <Button component={Link} href="/" variant="contained">
            Browse positions
          </Button>
        }
      />
    );
  }

  return (
    <Stack spacing={1.5}>
      {apps.data.map((a) => (
        <Card
          key={a.id}
          sx={{
            p: 2.5,
            borderRadius: '16px',
            border: `1px solid ${brand.border}`,
            boxShadow: 'none',
            display: 'flex',
            alignItems: 'center',
            gap: 2,
            flexWrap: 'wrap',
          }}
        >
          <Box sx={{ flexGrow: 1, minWidth: 220 }}>
            <Typography sx={{ fontWeight: 600 }}>{a.listingTitle}</Typography>
            <Typography variant="body2" color="text.secondary">
              Applied {formatInstant(a.submittedAt)}
              {a.decidedAt ? ` · Decided ${formatInstant(a.decidedAt)}` : ''}
              {!a.listingOpen ? ' · Position no longer posted' : ''}
            </Typography>
          </Box>
          <StatusChip status={a.status} size="medium" />
        </Card>
      ))}
    </Stack>
  );
}

export default function MyApplicationsPage() {
  return (
    <RoleGate roles={['STUDENT']}>
      <Typography variant="h4" component="h1" sx={{ fontWeight: 700, color: brand.ink, mb: 3 }}>
        My applications
      </Typography>
      <MyApplicationsList />
    </RoleGate>
  );
}
