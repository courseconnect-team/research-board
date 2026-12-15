'use client';

import { Box, Typography } from '@mui/material';
import ListingBrowser from '@/components/listings/ListingBrowser';
import { brand } from '@/theme/theme';

export default function BoardPage() {
  return (
    <Box>
      <Typography variant="h4" component="h1" sx={{ fontWeight: 700, color: brand.ink, mb: 0.5 }}>
        Research positions
      </Typography>
      <Typography sx={{ color: brand.muted, mb: 3 }}>
        Find a lab, project or mentor and apply in a few minutes.
      </Typography>
      <ListingBrowser />
    </Box>
  );
}
