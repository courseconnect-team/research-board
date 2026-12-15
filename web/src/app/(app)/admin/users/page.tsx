'use client';

import { useState } from 'react';
import {
  Alert,
  Box,
  FormControl,
  InputLabel,
  MenuItem,
  Select,
  TextField,
} from '@mui/material';
import { DataGrid, GridColDef } from '@mui/x-data-grid';
import toast from 'react-hot-toast';
import { useChangeRole, useMe, useUsers } from '@/api/hooks';
import type { Me, Role } from '@/api/types';
import { formatInstant, titleCase } from '@/lib/format';
import { useDebounce } from '@/lib/useDebounce';

const ROLES: Role[] = ['STUDENT', 'FACULTY', 'ADMIN'];

export default function UsersPage() {
  const me = useMe();
  const [search, setSearch] = useState('');
  const [role, setRole] = useState<Role | ''>('');
  const q = useDebounce(search.trim(), 300);
  const users = useUsers(q, role);
  const changeRole = useChangeRole();

  const onRoleChange = async (user: Me, next: Role) => {
    try {
      await changeRole.mutateAsync({ id: user.id, role: next });
      toast.success(`${user.email} is now ${titleCase(next).toLowerCase()}.`);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not change the role.');
    }
  };

  const columns: GridColDef<Me>[] = [
    {
      field: 'name',
      headerName: 'Name',
      flex: 1,
      minWidth: 160,
      valueGetter: (_value, row) => [row.firstName, row.lastName].filter(Boolean).join(' '),
    },
    { field: 'email', headerName: 'Email', flex: 1.4, minWidth: 220 },
    { field: 'departmentId', headerName: 'Department', width: 120, valueFormatter: (v: string | null) => v?.toUpperCase() ?? '' },
    {
      field: 'createdAt',
      headerName: 'Joined',
      width: 130,
      valueFormatter: (v: string) => formatInstant(v),
    },
    {
      field: 'role',
      headerName: 'Role',
      width: 170,
      renderCell: ({ row }) => (
        <Select
          size="small"
          value={row.role}
          // Admins can't change their own role (the API refuses too).
          disabled={row.id === me.data?.id || changeRole.isPending}
          onChange={(e) => onRoleChange(row, e.target.value as Role)}
          sx={{ width: '100%' }}
        >
          {ROLES.map((r) => (
            <MenuItem key={r} value={r}>
              {titleCase(r)}
            </MenuItem>
          ))}
        </Select>
      ),
    },
  ];

  return (
    <Box>
      <Box sx={{ display: 'flex', gap: 2, mb: 2, flexWrap: 'wrap' }}>
        <TextField
          size="small"
          label="Search name or email"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          sx={{ flex: '1 1 280px' }}
        />
        <FormControl size="small" sx={{ minWidth: 160 }}>
          <InputLabel id="role-filter-label">Role</InputLabel>
          <Select labelId="role-filter-label" value={role} label="Role" onChange={(e) => setRole(e.target.value as Role | '')}>
            <MenuItem value="">All</MenuItem>
            {ROLES.map((r) => (
              <MenuItem key={r} value={r}>
                {titleCase(r)}
              </MenuItem>
            ))}
          </Select>
        </FormControl>
      </Box>

      {users.isError && <Alert severity="error" sx={{ mb: 2 }}>Couldn&apos;t load users.</Alert>}
      {(users.data?.totalElements ?? 0) > (users.data?.items.length ?? 0) && (
        <Alert severity="info" sx={{ mb: 2 }}>
          Showing the first {users.data?.items.length} of {users.data?.totalElements} users. Search to narrow it down.
        </Alert>
      )}

      <Box sx={{ backgroundColor: '#fff', borderRadius: 2 }}>
        <DataGrid
          autoHeight
          rows={users.data?.items ?? []}
          columns={columns}
          loading={users.isLoading}
          disableRowSelectionOnClick
          initialState={{ pagination: { paginationModel: { pageSize: 25 } } }}
          pageSizeOptions={[25, 50, 100]}
        />
      </Box>
    </Box>
  );
}
