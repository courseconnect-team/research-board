'use client';

import { Box, CircularProgress, Container, Typography } from '@mui/material';
import { useAuth } from '@/auth/AuthContext';

// Placeholder until the board UI is ported from CourseConnect (phase 3).
export default function HomePage() {
  const { user, loading } = useAuth();

  return (
    <Container maxWidth="md">
      <Box sx={{ py: 8 }}>
        <Typography variant="h3" component="h1" gutterBottom>
          Research Board
        </Typography>
        {loading ? (
          <CircularProgress />
        ) : (
          <Typography color="text.secondary">
            {user ? `Signed in as ${user.email}` : 'Not signed in'}
          </Typography>
        )}
      </Box>
    </Container>
  );
}
