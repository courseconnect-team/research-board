'use client';

import {
  Accordion,
  AccordionDetails,
  AccordionSummary,
  Alert,
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Link as MuiLink,
  Stack,
  Typography,
} from '@mui/material';
import ExpandMoreIcon from '@mui/icons-material/ExpandMore';
import toast from 'react-hot-toast';
import { useListingApplications, useUpdateApplicationStatus } from '@/api/hooks';
import type { Application, ApplicationStatus, Listing } from '@/api/types';
import { formatDate, formatInstant } from '@/lib/format';
import { brand } from '@/theme/theme';
import EmptyState from '../EmptyState';
import StatusChip from '../StatusChip';

const ANSWER_LABELS: [string, string][] = [
  ['phone', 'Phone'],
  ['department', 'Department'],
  ['degree', 'Degree'],
  ['gpa', 'GPA'],
  ['graduationDate', 'Graduation date'],
  ['weeklyHours', 'Weekly hours'],
];

function ApplicantRow({ app, listingId }: { app: Application; listingId: string }) {
  const update = useUpdateApplicationStatus(listingId);
  const a = app.answers;
  const name = [a.firstName, a.lastName].filter(Boolean).join(' ') || app.applicant.name;

  const decide = async (status: ApplicationStatus) => {
    try {
      await update.mutateAsync({ id: app.id, status });
      if (status === 'APPROVED') toast.success(`Approved ${name}. They'll get an email.`);
      else if (status === 'DENIED') toast.success(`Denied ${name}. They'll get an email.`);
      else toast.success(`Moved ${name} back to pending.`);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not update the application.');
    }
  };

  return (
    <Accordion disableGutters sx={{ border: `1px solid ${brand.border}`, boxShadow: 'none', '&:before': { display: 'none' } }}>
      <AccordionSummary expandIcon={<ExpandMoreIcon />}>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, width: '100%', pr: 1 }}>
          <Box sx={{ flexGrow: 1, minWidth: 0 }}>
            <Typography sx={{ fontWeight: 600 }} noWrap>
              {name}
            </Typography>
            <Typography variant="caption" color="text.secondary">
              {app.applicant.email} · Applied {formatInstant(app.submittedAt)}
            </Typography>
          </Box>
          <StatusChip status={app.status} />
        </Box>
      </AccordionSummary>
      <AccordionDetails>
        <Stack spacing={2}>
          <Box sx={{ display: 'grid', gap: 1.5, gridTemplateColumns: { xs: '1fr 1fr', sm: 'repeat(3, 1fr)' } }}>
            {ANSWER_LABELS.map(([key, label]) =>
              a[key] != null && a[key] !== '' ? (
                <Box key={key}>
                  <Typography variant="caption" color="text.secondary">
                    {label}
                  </Typography>
                  <Typography variant="body2">
                    {key === 'graduationDate' ? formatDate(String(a[key])) : String(a[key])}
                  </Typography>
                </Box>
              ) : null
            )}
          </Box>
          {app.resumeUrl && (
            <MuiLink href={app.resumeUrl} target="_blank" rel="noopener noreferrer">
              View resume
            </MuiLink>
          )}
          {typeof a.qualifications === 'string' && (
            <Box>
              <Typography variant="caption" color="text.secondary">
                Qualifications
              </Typography>
              <Typography variant="body2" sx={{ whiteSpace: 'pre-wrap' }}>
                {a.qualifications}
              </Typography>
            </Box>
          )}
          <Box sx={{ display: 'flex', gap: 1, justifyContent: 'flex-end', flexWrap: 'wrap' }}>
            {app.status !== 'PENDING' && (
              <Button size="small" onClick={() => decide('PENDING')} disabled={update.isPending}>
                Move back to pending
              </Button>
            )}
            <Button
              size="small"
              color="error"
              variant="outlined"
              onClick={() => decide('DENIED')}
              disabled={update.isPending || app.status === 'DENIED'}
            >
              Deny
            </Button>
            <Button
              size="small"
              color="success"
              variant="contained"
              onClick={() => decide('APPROVED')}
              disabled={update.isPending || app.status === 'APPROVED'}
            >
              Approve
            </Button>
          </Box>
        </Stack>
      </AccordionDetails>
    </Accordion>
  );
}

/** The listing's applicants; approving or denying emails the student. */
export default function ApplicantsDialog({
  listing,
  onClose,
}: {
  listing: Listing | null;
  onClose: () => void;
}) {
  const apps = useListingApplications(listing?.id);

  return (
    <Dialog open={!!listing} onClose={onClose} fullWidth maxWidth="md" scroll="paper">
      <DialogTitle>
        Applicants
        {listing && (
          <Typography variant="body2" color="text.secondary">
            {listing.title}
          </Typography>
        )}
      </DialogTitle>
      <DialogContent dividers>
        {apps.isLoading ? (
          <Box sx={{ display: 'grid', placeItems: 'center', py: 6 }}>
            <CircularProgress />
          </Box>
        ) : apps.isError ? (
          <Alert severity="error">Couldn&apos;t load applicants.</Alert>
        ) : !apps.data?.length ? (
          <EmptyState title="No applicants yet" message="Applications will appear here as students apply." />
        ) : (
          <Stack spacing={1}>
            {apps.data.map((app) => (
              <ApplicantRow key={app.id} app={app} listingId={listing!.id} />
            ))}
          </Stack>
        )}
      </DialogContent>
      <DialogActions sx={{ px: 3, py: 2 }}>
        <Button onClick={onClose}>Close</Button>
      </DialogActions>
    </Dialog>
  );
}
