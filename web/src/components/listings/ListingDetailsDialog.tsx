'use client';

import React from 'react';
import {
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Link as MuiLink,
  Stack,
  Typography,
} from '@mui/material';
import type { Listing } from '@/api/types';
import { brand } from '@/theme/theme';
import { formatDate } from '@/lib/format';
import { ApplyAction } from './ListingCard';
import { departmentGradient } from './departmentGradient';

function Field({ label, value }: { label: string; value: React.ReactNode }) {
  if (!value) return null;
  return (
    <Box>
      <Typography variant="caption" sx={{ color: brand.accent, fontWeight: 700, textTransform: 'uppercase', letterSpacing: 0.4 }}>
        {label}
      </Typography>
      <Typography variant="body2" component="div" sx={{ whiteSpace: 'pre-wrap', mt: 0.25 }}>
        {value}
      </Typography>
    </Box>
  );
}

export default function ListingDetailsDialog({
  listing,
  isStudent,
  onClose,
  onApply,
}: {
  listing: Listing | null;
  isStudent: boolean;
  onClose: () => void;
  onApply: () => void;
}) {
  return (
    <Dialog open={!!listing} onClose={onClose} fullWidth maxWidth="md" scroll="paper">
      {listing && (
        <>
          <Box sx={{ height: 12, background: departmentGradient(listing.department.id) }} />
          <DialogTitle sx={{ pb: 0.5 }}>
            <Typography variant="h5" component="span" sx={{ fontWeight: 700, display: 'block' }}>
              {listing.title}
            </Typography>
            <Typography variant="body2" color="text.secondary">
              {listing.department.fullName}
            </Typography>
          </DialogTitle>
          <DialogContent dividers>
            <Stack spacing={2.5}>
              <Field label="Description" value={listing.description} />
              <Divider />
              <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' } }}>
                <Field label="Nature of job" value={listing.natureOfJob} />
                <Field label="Compensation" value={listing.compensation} />
                <Field label="Hours per week" value={listing.hoursPerWeek} />
                <Field label="Application deadline" value={formatDate(listing.applicationDeadline)} />
                <Field label="Terms" value={listing.terms.join(', ')} />
                <Field label="Student levels" value={listing.studentLevels.join(', ')} />
                <Field label="Faculty contact" value={listing.facultyContact} />
                <Field label="PhD student contact" value={listing.phdStudentContact} />
              </Box>
              <Field label="Prerequisites" value={listing.prerequisites} />
              <Field label="Application requirements" value={listing.applicationRequirements} />
              <Field
                label="Website"
                value={
                  listing.website && (
                    <MuiLink href={listing.website} target="_blank" rel="noopener noreferrer">
                      {listing.website}
                    </MuiLink>
                  )
                }
              />
            </Stack>
          </DialogContent>
          <DialogActions sx={{ px: 3, py: 2, justifyContent: 'space-between' }}>
            <Button onClick={onClose}>Close</Button>
            <ApplyAction listing={listing} isStudent={isStudent} onApply={onApply} />
          </DialogActions>
        </>
      )}
    </Dialog>
  );
}
