import React from 'react';
import { Box, Typography } from '@mui/material';
import ScienceOutlinedIcon from '@mui/icons-material/ScienceOutlined';
import { brand } from '@/theme/theme';

export default function EmptyState({
  title,
  message,
  action,
  icon = <ScienceOutlinedIcon sx={{ color: brand.accent, fontSize: 32 }} />,
}: {
  title: string;
  message: string;
  action?: React.ReactNode;
  icon?: React.ReactNode;
}) {
  return (
    <Box
      sx={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        textAlign: 'center',
        py: 8,
        px: 3,
        border: `1px dashed ${brand.borderStrong}`,
        borderRadius: '16px',
        backgroundColor: brand.surface,
      }}
    >
      <Box
        sx={{
          width: 64,
          height: 64,
          borderRadius: '50%',
          backgroundColor: brand.tint,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          mb: 2,
        }}
      >
        {icon}
      </Box>
      <Typography variant="h6" sx={{ fontWeight: 700, color: brand.ink, mb: 0.5 }}>
        {title}
      </Typography>
      <Typography variant="body2" sx={{ color: brand.muted, maxWidth: 420, mb: action ? 2 : 0 }}>
        {message}
      </Typography>
      {action}
    </Box>
  );
}
