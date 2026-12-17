'use client';

import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Alert, Button, Link as MuiLink, Stack, TextField, Typography } from '@mui/material';
import { authErrorMessage, resetPassword } from '@/auth/actions';
import AuthCard from '@/components/AuthCard';

/**
 * Takes the place of the sign-in form: asks only for an email and sends a
 * Firebase password-reset link. `onBack` returns to sign-in with the email
 * the person typed here.
 */
export default function ForgotPasswordForm({
  initialEmail,
  onBack,
}: {
  initialEmail: string;
  onBack: (email: string) => void;
}) {
  const [error, setError] = useState('');
  const [sentTo, setSentTo] = useState('');
  const form = useForm<{ email: string }>({ defaultValues: { email: initialEmail } });
  const { errors, isSubmitting } = form.formState;

  const onSubmit = form.handleSubmit(async ({ email }) => {
    setError('');
    try {
      await resetPassword(email);
      setSentTo(email.trim());
    } catch (err) {
      setError(authErrorMessage(err));
    }
  });

  const back = (
    <Typography variant="body2" sx={{ textAlign: 'center' }}>
      <MuiLink component="button" type="button" onClick={() => onBack(form.getValues('email'))}>
        Back to sign in
      </MuiLink>
    </Typography>
  );

  if (sentTo) {
    return (
      <AuthCard title="Check your email" subtitle="Follow the link in the email to choose a new password.">
        <Stack spacing={2}>
          <Alert severity="success">
            If an account exists for <strong>{sentTo}</strong>, a reset link is on its way. It can take a minute,
            and it may land in spam.
          </Alert>
          <Button variant="outlined" size="large" onClick={() => setSentTo('')}>
            Use a different email
          </Button>
          {back}
        </Stack>
      </AuthCard>
    );
  }

  return (
    <AuthCard title="Reset your password" subtitle="Enter your account's email and we'll send you a reset link.">
      <form onSubmit={onSubmit} noValidate>
        <Stack spacing={2}>
          {error && <Alert severity="error">{error}</Alert>}
          <TextField
            label="Email"
            type="email"
            autoComplete="email"
            autoFocus
            {...form.register('email', {
              required: 'Email is required.',
              validate: (v) => v.trim() !== '' || 'Email is required.',
            })}
            error={!!errors.email}
            helperText={errors.email?.message}
          />
          <Button type="submit" variant="contained" size="large" disabled={isSubmitting}>
            {isSubmitting ? 'Sending…' : 'Send reset link'}
          </Button>
          {back}
        </Stack>
      </form>
    </AuthCard>
  );
}
