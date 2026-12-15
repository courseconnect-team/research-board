'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { Controller, useForm } from 'react-hook-form';
import {
  Alert,
  Box,
  Button,
  Link as MuiLink,
  MenuItem,
  Stack,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
} from '@mui/material';
import { useQueryClient } from '@tanstack/react-query';
import { useAuth } from '@/auth/AuthContext';
import { authErrorMessage, signUp } from '@/auth/actions';
import { useDepartments } from '@/api/hooks';
import AuthCard from '@/components/AuthCard';

type Values = {
  accountType: 'student' | 'faculty';
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  departmentId: string;
  title: string;
  note: string;
};

const required = (message: string) => ({ validate: (v: string) => v.trim() !== '' || message });

export default function SignUpPage() {
  const { user, loading } = useAuth();
  const router = useRouter();
  const queryClient = useQueryClient();
  const departments = useDepartments();
  const [error, setError] = useState('');
  // Signing up signs the user in before the profile and faculty request are
  // saved; don't redirect away mid-way.
  const inProgress = useRef(false);
  const form = useForm<Values>({
    defaultValues: {
      accountType: 'student',
      firstName: '',
      lastName: '',
      email: '',
      password: '',
      departmentId: '',
      title: '',
      note: '',
    },
  });
  const { register, control, watch, formState: { errors, isSubmitting } } = form;
  const isFaculty = watch('accountType') === 'faculty';

  useEffect(() => {
    if (!loading && user && !inProgress.current) router.replace('/');
  }, [loading, user, router]);

  const onSubmit = form.handleSubmit(async (v) => {
    setError('');
    inProgress.current = true;
    try {
      await signUp({
        firstName: v.firstName,
        lastName: v.lastName,
        email: v.email,
        password: v.password,
        facultyRequest: isFaculty
          ? { departmentId: v.departmentId, title: v.title.trim(), note: v.note.trim() }
          : undefined,
      });
      await queryClient.invalidateQueries();
      router.replace('/');
    } catch (err) {
      inProgress.current = false;
      setError(authErrorMessage(err));
    }
  });

  return (
    <AuthCard title="Create your account" subtitle="Students can apply right away. Faculty accounts are approved by an admin.">
      <form onSubmit={onSubmit} noValidate>
        <Stack spacing={2}>
          {error && <Alert severity="error">{error}</Alert>}
          <Controller
            name="accountType"
            control={control}
            render={({ field }) => (
              <ToggleButtonGroup
                exclusive
                fullWidth
                color="primary"
                value={field.value}
                onChange={(_, value) => value && field.onChange(value)}
              >
                <ToggleButton value="student">I&apos;m a student</ToggleButton>
                <ToggleButton value="faculty">I&apos;m faculty</ToggleButton>
              </ToggleButtonGroup>
            )}
          />
          <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: '1fr 1fr' }}>
            <TextField
              label="First name"
              autoComplete="given-name"
              {...register('firstName', required('First name is required.'))}
              error={!!errors.firstName}
              helperText={errors.firstName?.message}
            />
            <TextField
              label="Last name"
              autoComplete="family-name"
              {...register('lastName', required('Last name is required.'))}
              error={!!errors.lastName}
              helperText={errors.lastName?.message}
            />
          </Box>
          <TextField
            label="Email"
            type="email"
            autoComplete="email"
            {...register('email', required('Email is required.'))}
            error={!!errors.email}
            helperText={errors.email?.message}
          />
          <TextField
            label="Password"
            type="password"
            autoComplete="new-password"
            {...register('password', { minLength: { value: 6, message: 'Password must be at least 6 characters.' } })}
            error={!!errors.password}
            helperText={errors.password?.message ?? 'At least 6 characters'}
          />

          {isFaculty && (
            <>
              <Alert severity="info">
                You&apos;ll be able to browse right away. Posting positions unlocks once an admin
                approves your faculty account. We&apos;ll email you.
              </Alert>
              <Controller
                name="departmentId"
                control={control}
                rules={{ validate: (v) => !isFaculty || v !== '' || 'Select a department.' }}
                render={({ field }) => (
                  <TextField
                    select
                    label="Department"
                    {...field}
                    error={!!errors.departmentId}
                    helperText={errors.departmentId?.message}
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
                {...register('title', { validate: (v) => !isFaculty || v.trim() !== '' || 'Title is required.' })}
                error={!!errors.title}
                helperText={errors.title?.message}
              />
              <TextField label="Note for the admin (optional)" multiline minRows={2} {...register('note')} />
            </>
          )}

          <Button type="submit" variant="contained" size="large" disabled={isSubmitting}>
            {isSubmitting ? 'Creating account…' : isFaculty ? 'Create account and request access' : 'Create account'}
          </Button>
          <Typography variant="body2" sx={{ textAlign: 'center' }}>
            Already have an account?{' '}
            <MuiLink component={Link} href="/signin">
              Sign in
            </MuiLink>
          </Typography>
        </Stack>
      </form>
    </AuthCard>
  );
}
