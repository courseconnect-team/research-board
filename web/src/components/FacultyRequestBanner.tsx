'use client';

import { useState } from 'react';
import { Alert, Button } from '@mui/material';
import { useMe, useMyFacultyRequest } from '@/api/hooks';
import FacultyRequestDialog from './FacultyRequestDialog';

/** Tells a student where their faculty request stands. */
export default function FacultyRequestBanner() {
  const me = useMe();
  const isStudent = me.data?.role === 'STUDENT';
  const request = useMyFacultyRequest(isStudent);
  const [open, setOpen] = useState(false);

  if (!isStudent || !request.data) return null;
  const r = request.data;

  if (r.status === 'PENDING') {
    return (
      <Alert severity="info" sx={{ mb: 3 }}>
        Your faculty account is awaiting approval. You can browse positions now, and
        you&apos;ll be able to post once an admin approves your request.
      </Alert>
    );
  }

  if (r.status === 'DENIED') {
    return (
      <>
        <Alert
          severity="warning"
          sx={{ mb: 3 }}
          action={
            <Button color="inherit" size="small" onClick={() => setOpen(true)}>
              Request again
            </Button>
          }
        >
          Your faculty account request was not approved.
          {r.denialReason ? ` Reason: ${r.denialReason}` : ''}
        </Alert>
        <FacultyRequestDialog open={open} onClose={() => setOpen(false)} />
      </>
    );
  }

  return null;
}
