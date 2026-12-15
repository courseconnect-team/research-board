import { Chip, ChipProps } from '@mui/material';
import type { ApplicationStatus } from '@/api/types';

const COLORS: Record<ApplicationStatus, ChipProps['color']> = {
  PENDING: 'warning',
  APPROVED: 'success',
  DENIED: 'error',
};

const LABELS: Record<ApplicationStatus, string> = {
  PENDING: 'Pending',
  APPROVED: 'Approved',
  DENIED: 'Denied',
};

export function statusLabel(status: ApplicationStatus) {
  return LABELS[status];
}

export default function StatusChip({
  status,
  prefix,
  size = 'small',
}: {
  status: ApplicationStatus;
  prefix?: string;
  size?: ChipProps['size'];
}) {
  return (
    <Chip
      size={size}
      color={COLORS[status]}
      variant="outlined"
      label={prefix ? `${prefix} · ${LABELS[status]}` : LABELS[status]}
      sx={{ fontWeight: 600 }}
    />
  );
}
