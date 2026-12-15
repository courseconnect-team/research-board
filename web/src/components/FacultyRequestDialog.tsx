'use client';

import { useState } from 'react';
import { Controller, useForm } from 'react-hook-form';
import {
  Alert,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
} from '@mui/material';
import toast from 'react-hot-toast';
import { useDepartments, useSubmitFacultyRequest } from '@/api/hooks';
import type { FacultyRequestInput } from '@/api/types';
import { applyServerErrors } from '@/lib/formErrors';

/** For signed-in students asking for faculty access (also after a denial). */
export default function FacultyRequestDialog({
  open,
  onClose,
}: {
  open: boolean;
  onClose: () => void;
}) {
  const departments = useDepartments();
  const submit = useSubmitFacultyRequest();
  const [error, setError] = useState('');
  const form = useForm<FacultyRequestInput>({
    defaultValues: { departmentId: '', title: '', note: '' },
  });

  const onSubmit = form.handleSubmit(async (values) => {
    setError('');
    try {
      await submit.mutateAsync(values);
      toast.success('Request sent. An admin will review it.');
      form.reset();
      onClose();
    } catch (err) {
      setError(applyServerErrors(err, form.setError, ['departmentId', 'title', 'note']));
    }
  });

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <form onSubmit={onSubmit} noValidate>
        <DialogTitle>Request faculty access</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            <Alert severity="info">
              An admin reviews each request. Once approved, you can post research
              positions and review applicants.
            </Alert>
            {error && <Alert severity="error">{error}</Alert>}
            <Controller
              name="departmentId"
              control={form.control}
              rules={{ required: 'Select a department.' }}
              render={({ field, fieldState }) => (
                <TextField
                  {...field}
                  select
                  label="Department"
                  error={!!fieldState.error}
                  helperText={fieldState.error?.message}
                >
                  {(departments.data ?? []).map((d) => (
                    <MenuItem key={d.id} value={d.id}>
                      {d.code} · {d.fullName}
                    </MenuItem>
                  ))}
                </TextField>
              )}
            />
            <TextField
              label="Title"
              placeholder="e.g. Associate Professor"
              {...form.register('title', {
                validate: (v) => v.trim() !== '' || 'Title is required.',
              })}
              error={!!form.formState.errors.title}
              helperText={form.formState.errors.title?.message}
            />
            <TextField
              label="Note for the admin (optional)"
              multiline
              minRows={2}
              {...form.register('note')}
            />
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={onClose}>Cancel</Button>
          <Button type="submit" variant="contained" disabled={submit.isPending}>
            {submit.isPending ? 'Sending…' : 'Send request'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
