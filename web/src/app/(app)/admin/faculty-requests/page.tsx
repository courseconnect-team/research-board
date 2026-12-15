'use client';

import { useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
} from '@mui/material';
import { DataGrid, GridColDef } from '@mui/x-data-grid';
import toast from 'react-hot-toast';
import { useDecideFacultyRequest, useFacultyRequests } from '@/api/hooks';
import type { FacultyRequest, FacultyRequestStatus } from '@/api/types';
import { formatInstant } from '@/lib/format';

/** The faculty approval queue. Approving makes the account FACULTY. */
export default function FacultyRequestsPage() {
  const [status, setStatus] = useState<FacultyRequestStatus>('PENDING');
  const requests = useFacultyRequests(status);
  const decide = useDecideFacultyRequest();
  const [denying, setDenying] = useState<FacultyRequest | null>(null);
  const [reason, setReason] = useState('');

  const approve = async (r: FacultyRequest) => {
    try {
      await decide.mutateAsync({ id: r.id, approve: true });
      toast.success(`${r.name} is now faculty. They'll get an email.`);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not approve the request.');
    }
  };

  const deny = async () => {
    if (!denying) return;
    const r = denying;
    setDenying(null);
    try {
      await decide.mutateAsync({ id: r.id, approve: false, reason: reason.trim() });
      toast.success(`Denied ${r.name}'s request. They'll get an email.`);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not deny the request.');
    }
  };

  const columns: GridColDef<FacultyRequest>[] = [
    { field: 'name', headerName: 'Name', flex: 1, minWidth: 150 },
    { field: 'email', headerName: 'Email', flex: 1.2, minWidth: 200 },
    { field: 'departmentCode', headerName: 'Department', width: 120 },
    { field: 'title', headerName: 'Title', flex: 1, minWidth: 150 },
    { field: 'note', headerName: 'Note', flex: 1.2, minWidth: 160 },
    {
      field: 'createdAt',
      headerName: 'Requested',
      width: 130,
      valueFormatter: (value: string) => formatInstant(value),
    },
    ...(status === 'PENDING'
      ? [
          {
            field: 'actions',
            headerName: '',
            width: 190,
            sortable: false,
            filterable: false,
            renderCell: ({ row }) => (
              <Box sx={{ display: 'flex', gap: 1, alignItems: 'center', height: '100%' }}>
                <Button size="small" variant="contained" color="success" onClick={() => approve(row)}>
                  Approve
                </Button>
                <Button
                  size="small"
                  variant="outlined"
                  color="error"
                  onClick={() => {
                    setReason('');
                    setDenying(row);
                  }}
                >
                  Deny
                </Button>
              </Box>
            ),
          } satisfies GridColDef<FacultyRequest>,
        ]
      : [
          { field: 'reviewedBy', headerName: 'Reviewed by', flex: 1, minWidth: 140 },
          {
            field: 'reviewedAt',
            headerName: 'Reviewed',
            width: 130,
            valueFormatter: (value: string) => formatInstant(value),
          },
          ...(status === 'DENIED'
            ? [{ field: 'denialReason', headerName: 'Reason', flex: 1.2, minWidth: 160 } as GridColDef<FacultyRequest>]
            : []),
        ]),
  ];

  return (
    <Box>
      <ToggleButtonGroup
        exclusive
        color="primary"
        size="small"
        value={status}
        onChange={(_, v) => v && setStatus(v)}
        sx={{ mb: 2 }}
      >
        <ToggleButton value="PENDING">Pending</ToggleButton>
        <ToggleButton value="APPROVED">Approved</ToggleButton>
        <ToggleButton value="DENIED">Denied</ToggleButton>
      </ToggleButtonGroup>

      {requests.isError && <Alert severity="error" sx={{ mb: 2 }}>Couldn&apos;t load requests.</Alert>}

      <Box sx={{ backgroundColor: '#fff', borderRadius: 2 }}>
        <DataGrid
          autoHeight
          rows={requests.data?.items ?? []}
          columns={columns}
          loading={requests.isLoading}
          disableRowSelectionOnClick
          initialState={{ pagination: { paginationModel: { pageSize: 25 } } }}
          pageSizeOptions={[25, 50, 100]}
          localeText={{
            noRowsLabel: status === 'PENDING' ? 'No requests waiting for review.' : 'Nothing here yet.',
          }}
        />
      </Box>

      <Dialog open={!!denying} onClose={() => setDenying(null)} fullWidth maxWidth="sm">
        <DialogTitle>Deny {denying?.name}&apos;s request?</DialogTitle>
        <DialogContent>
          <DialogContentText sx={{ mb: 2 }}>
            They stay a student and get an email with the reason below. They can request again later.
          </DialogContentText>
          <TextField
            autoFocus
            fullWidth
            multiline
            minRows={2}
            label="Reason (optional)"
            value={reason}
            onChange={(e) => setReason(e.target.value)}
          />
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setDenying(null)}>Cancel</Button>
          <Button color="error" variant="contained" onClick={deny}>
            Deny request
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
