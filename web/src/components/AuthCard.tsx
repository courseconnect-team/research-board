import React from 'react';
import { Box, Card, Typography } from '@mui/material';
import ScienceOutlinedIcon from '@mui/icons-material/ScienceOutlined';
import { brand } from '@/theme/theme';

/** Centered card for the sign-in and sign-up pages. */
export default function AuthCard({
  title,
  subtitle,
  children,
}: {
  title: string;
  subtitle?: string;
  children: React.ReactNode;
}) {
  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'grid',
        placeItems: 'center',
        p: 2,
        background: `linear-gradient(160deg, ${brand.tint} 0%, #fff 60%)`,
      }}
    >
      <Card sx={{ width: '100%', maxWidth: 460, p: { xs: 3, sm: 4 }, borderRadius: '20px', border: `1px solid ${brand.border}`, boxShadow: '0 12px 40px rgba(90, 65, 216, 0.10)' }}>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 3 }}>
          <ScienceOutlinedIcon sx={{ color: brand.accent }} />
          <Typography sx={{ fontWeight: 700 }}>Research Board</Typography>
        </Box>
        <Typography variant="h5" component="h1" sx={{ fontWeight: 700, mb: 0.5 }}>
          {title}
        </Typography>
        {subtitle && (
          <Typography variant="body2" sx={{ color: brand.muted, mb: 3 }}>
            {subtitle}
          </Typography>
        )}
        {children}
      </Card>
    </Box>
  );
}
