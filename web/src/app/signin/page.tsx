'use client';

import { Suspense, useEffect, useState } from 'react';
import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { useForm } from 'react-hook-form';
import { Alert, Box, Button, Link as MuiLink, Stack, TextField, Typography } from '@mui/material';
import { useAuth } from '@/auth/AuthContext';
import { authErrorMessage, signIn } from '@/auth/actions';
import AuthCard from '@/components/AuthCard';
import ForgotPasswordForm from '@/components/ForgotPasswordForm';

type Values = { email: string; password: string };

/** Only same-site paths, so ?next= can't send people to another site. */
function safeNext(next: string | null) {
  return next && next.startsWith('/') && !next.startsWith('//') ? next : '/';
}

function SignInForm() {
  const { user, loading } = useAuth();
  const router = useRouter();
  const next = safeNext(useSearchParams().get('next'));
  const [error, setError] = useState('');
  const [forgot, setForgot] = useState(false);
  const form = useForm<Values>({ defaultValues: { email: '', password: '' } });
  const { errors, isSubmitting } = form.formState;

  useEffect(() => {
    if (!loading && user) router.replace(next);
  }, [loading, user, router, next]);

  const onSubmit = form.handleSubmit(async ({ email, password }) => {
    setError('');
    try {
      await signIn(email, password);
    } catch (err) {
      setError(authErrorMessage(err));
    }
  });

  if (forgot) {
    return (
      <ForgotPasswordForm
        initialEmail={form.getValues('email')}
        onBack={(email) => {
          form.setValue('email', email);
          setForgot(false);
        }}
      />
    );
  }

  return (
    <AuthCard title="Sign in" subtitle="Find and apply to research positions.">
      <form onSubmit={onSubmit} noValidate>
        <Stack spacing={2}>
          {error && <Alert severity="error">{error}</Alert>}
          <TextField
            label="Email"
            type="email"
            autoComplete="email"
            {...form.register('email', { required: 'Email is required.' })}
            error={!!errors.email}
            helperText={errors.email?.message}
          />
          <TextField
            label="Password"
            type="password"
            autoComplete="current-password"
            {...form.register('password', { required: 'Password is required.' })}
            error={!!errors.password}
            helperText={errors.password?.message}
          />
          <Box sx={{ textAlign: 'right' }}>
            <MuiLink
              component="button"
              type="button"
              variant="body2"
              onClick={() => {
                setError('');
                setForgot(true);
              }}
            >
              Forgot password?
            </MuiLink>
          </Box>
          <Button type="submit" variant="contained" size="large" disabled={isSubmitting}>
            {isSubmitting ? 'Signing in…' : 'Sign in'}
          </Button>
          <Typography variant="body2" sx={{ textAlign: 'center' }}>
            New here?{' '}
            <MuiLink component={Link} href="/signup">
              Create an account
            </MuiLink>
          </Typography>
        </Stack>
      </form>
    </AuthCard>
  );
}

export default function SignInPage() {
  return (
    <Suspense>
      <SignInForm />
    </Suspense>
  );
}
