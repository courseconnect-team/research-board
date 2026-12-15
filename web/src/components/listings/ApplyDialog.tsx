'use client';

import { useEffect, useState } from 'react';
import { Controller, useForm } from 'react-hook-form';
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import toast from 'react-hot-toast';
import { useApply, useDepartments, useMe } from '@/api/hooks';
import type { ApplyInput, Listing } from '@/api/types';
import { applyServerErrors, errorCode } from '@/lib/formErrors';

const FIELDS = [
  'firstName',
  'lastName',
  'phone',
  'departmentId',
  'degree',
  'gpa',
  'graduationDate',
  'resumeUrl',
  'qualifications',
  'weeklyHours',
] as const;

const PHONE_RE = /^[\d()+\-.\s]{7,20}$/;
const URL_RE = /^https?:\/\/[\w.-]+\.[a-z]{2,}.*$/i;
const required = (message: string) => ({
  validate: (v: string) => v.trim() !== '' || message,
});

const EMPTY: ApplyInput = {
  firstName: '',
  lastName: '',
  phone: '',
  departmentId: '',
  degree: '',
  gpa: '',
  graduationDate: '',
  resumeUrl: '',
  qualifications: '',
  weeklyHours: '',
};

/**
 * Same fields and rules as CourseConnect's application form (the API checks
 * them again). Profile fields are prefilled and saved back to the profile.
 */
export default function ApplyDialog({
  listing,
  onClose,
}: {
  listing: Listing | null;
  onClose: () => void;
}) {
  const me = useMe();
  const departments = useDepartments();
  const apply = useApply();
  const [error, setError] = useState('');
  const form = useForm<ApplyInput>({ defaultValues: EMPTY });
  const { register, formState: { errors } } = form;

  // Prefill once per opening; background refetches must not wipe what's typed.
  const listingId = listing?.id;
  const profileLoaded = !!me.data;
  useEffect(() => {
    if (!listingId || !me.data) return;
    const p = me.data;
    form.reset({
      ...EMPTY,
      firstName: p.firstName ?? '',
      lastName: p.lastName ?? '',
      phone: p.phone ?? '',
      departmentId: p.departmentId ?? '',
      degree: p.degree ?? '',
      gpa: p.gpa != null ? String(p.gpa) : '',
      graduationDate: p.graduationDate ?? '',
    });
    setError('');
    // eslint-disable-next-line react-hooks/exhaustive-deps -- see comment above
  }, [listingId, profileLoaded, form]);

  const onSubmit = form.handleSubmit(async (values) => {
    if (!listing) return;
    setError('');
    try {
      await apply.mutateAsync({ listingId: listing.id, input: values });
      toast.success('Application submitted!');
      onClose();
    } catch (err) {
      if (errorCode(err) === 'already-applied') {
        toast("You've already applied to this position.");
        onClose();
        return;
      }
      setError(applyServerErrors(err, form.setError, FIELDS));
    }
  });

  const text = (name: (typeof FIELDS)[number]) => ({
    error: !!errors[name],
    helperText: errors[name]?.message,
    fullWidth: true,
  });

  return (
    <Dialog open={!!listing} onClose={apply.isPending ? undefined : onClose} fullWidth maxWidth="sm" scroll="paper">
      <form onSubmit={onSubmit} noValidate>
        <DialogTitle>
          Apply
          {listing && (
            <Typography variant="body2" color="text.secondary">
              {listing.title}
            </Typography>
          )}
        </DialogTitle>
        <DialogContent dividers>
          <Stack spacing={2}>
            <Alert severity="info" variant="outlined">
              You can apply to each position once, so check your answers before submitting.
            </Alert>
            {error && <Alert severity="error">{error}</Alert>}
            <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' } }}>
              <TextField label="First name" {...register('firstName', required('First name is required.'))} {...text('firstName')} />
              <TextField label="Last name" {...register('lastName', required('Last name is required.'))} {...text('lastName')} />
              <TextField
                label="Phone"
                type="tel"
                inputMode="tel"
                {...register('phone', {
                  validate: (v) => {
                    const t = v.trim();
                    if (!t) return 'Phone number is required.';
                    const digits = t.replace(/\D/g, '').length;
                    return (PHONE_RE.test(t) && digits >= 10 && digits <= 15) ||
                      'Enter a valid phone number, e.g. 352-555-1234.';
                  },
                })}
                {...text('phone')}
                helperText={errors.phone?.message ?? 'Example: 352-555-1234'}
              />
              <Controller
                name="departmentId"
                control={form.control}
                rules={{ required: 'Select a department.' }}
                render={({ field }) => (
                  <TextField select label="Department" {...field} {...text('departmentId')}>
                    {(departments.data ?? []).map((d) => (
                      <MenuItem key={d.id} value={d.id}>
                        {d.code}
                      </MenuItem>
                    ))}
                  </TextField>
                )}
              />
              <TextField label="Degree" placeholder="e.g. BS Computer Science" {...register('degree', required('Degree is required.'))} {...text('degree')} />
              <TextField
                label="GPA"
                inputMode="decimal"
                {...register('gpa', {
                  validate: (v) => {
                    const t = v.trim();
                    if (!t) return 'GPA is required.';
                    return (/^\d+(\.\d+)?$/.test(t) && Number(t) <= 4) ||
                      'GPA must be a number between 0.0 and 4.0.';
                  },
                })}
                {...text('gpa')}
                helperText={errors.gpa?.message ?? 'On a 4.0 scale'}
              />
              <TextField
                label="Graduation date"
                type="date"
                InputLabelProps={{ shrink: true }}
                {...register('graduationDate', { required: 'Graduation date is required.' })}
                {...text('graduationDate')}
              />
              <TextField
                label="Weekly hours"
                inputMode="numeric"
                {...register('weeklyHours', {
                  validate: (v) => {
                    const t = v.trim();
                    if (!t) return 'Weekly hours are required.';
                    return (/^\d+$/.test(t) && Number(t) >= 1 && Number(t) <= 40) ||
                      'Enter a whole number of hours between 1 and 40.';
                  },
                })}
                {...text('weeklyHours')}
              />
            </Box>
            <TextField
              label="Resume URL"
              placeholder="https://…"
              {...register('resumeUrl', {
                validate: (v) => {
                  const t = v.trim();
                  if (!t) return 'Resume URL is required.';
                  return URL_RE.test(t) || 'Enter a full URL starting with http:// or https://.';
                },
              })}
              {...text('resumeUrl')}
            />
            <TextField
              label="Qualifications"
              multiline
              minRows={4}
              {...register('qualifications', required('Please describe your qualifications.'))}
              {...text('qualifications')}
            />
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button onClick={onClose} disabled={apply.isPending}>
            Cancel
          </Button>
          {/* Disabled while sending so a double-click can't submit twice. */}
          <Button type="submit" variant="contained" disabled={apply.isPending}>
            {apply.isPending ? 'Submitting…' : 'Submit application'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
