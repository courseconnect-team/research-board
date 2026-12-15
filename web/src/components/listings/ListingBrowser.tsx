'use client';

import React, { useMemo, useState } from 'react';
import { Alert, Box, Button } from '@mui/material';
import { useListings, useMe } from '@/api/hooks';
import type { Listing, ListingFilters as Filters } from '@/api/types';
import { useDebounce } from '@/lib/useDebounce';
import EmptyState from '../EmptyState';
import ApplyDialog from './ApplyDialog';
import ListingCard, { cardGridSx, ListingCardSkeleton } from './ListingCard';
import ListingDetailsDialog from './ListingDetailsDialog';
import ListingFilters from './ListingFilters';

/**
 * Filterable grid of listings with details and apply dialogs. The board
 * shows everything; the Manage page passes `mine` plus per-card actions.
 */
export default function ListingBrowser({
  mine = false,
  cardActions,
  emptyAction,
}: {
  mine?: boolean;
  cardActions?: (listing: Listing) => React.ReactNode;
  emptyAction?: React.ReactNode;
}) {
  const me = useMe();
  const isStudent = me.data?.role === 'STUDENT';
  const [filters, setFilters] = useState<Filters>({ mine });
  const [search, setSearch] = useState('');
  const q = useDebounce(search.trim(), 400);
  const query = useListings({ ...filters, q: q || undefined });

  const [detailsId, setDetailsId] = useState<string | null>(null);
  const [applyId, setApplyId] = useState<string | null>(null);

  const listings = useMemo(() => query.data?.pages.flatMap((p) => p.items) ?? [], [query.data]);
  const total = query.data?.pages[0]?.totalElements ?? 0;
  // Look listings up by id so dialogs show fresh data (e.g. "Applied") after refetches.
  const byId = (id: string | null) => listings.find((l) => l.id === id) ?? null;
  const active = Boolean(q || filters.department || filters.level || filters.term);

  const summary = query.isLoading
    ? 'Loading positions…'
    : `${total} ${total === 1 ? 'position' : 'positions'}${active ? ' found' : ''}`;

  return (
    <Box>
      <ListingFilters
        value={filters}
        search={search}
        onSearchChange={setSearch}
        onChange={setFilters}
        summary={summary}
      />

      {query.isError && (
        <Alert severity="error" sx={{ mb: 2 }} action={<Button onClick={() => query.refetch()}>Retry</Button>}>
          Couldn&apos;t load positions.
        </Alert>
      )}

      {query.isLoading ? (
        <Box sx={cardGridSx} aria-busy="true">
          {Array.from({ length: 6 }).map((_, i) => (
            <ListingCardSkeleton key={i} />
          ))}
        </Box>
      ) : listings.length === 0 && !query.isError ? (
        <EmptyState
          title={active ? 'No matching positions' : mine ? 'No positions yet' : 'No positions posted'}
          message={
            active
              ? 'Try adjusting or clearing your filters to see more results.'
              : mine
              ? 'Positions you post, or are added to as co-faculty, show up here.'
              : "There aren't any research positions posted right now. Check back soon."
          }
          action={!active ? emptyAction : undefined}
        />
      ) : (
        <>
          <Box sx={{ ...cardGridSx, opacity: query.isPlaceholderData ? 0.6 : 1 }}>
            {listings.map((l) => (
              <ListingCard
                key={l.id}
                listing={l}
                isStudent={isStudent}
                onOpen={() => setDetailsId(l.id)}
                onApply={() => setApplyId(l.id)}
                actions={cardActions?.(l)}
              />
            ))}
          </Box>
          {query.hasNextPage && (
            <Box sx={{ display: 'flex', justifyContent: 'center', mt: 4 }}>
              <Button variant="outlined" onClick={() => query.fetchNextPage()} disabled={query.isFetchingNextPage}>
                {query.isFetchingNextPage ? 'Loading…' : 'Load more'}
              </Button>
            </Box>
          )}
        </>
      )}

      <ListingDetailsDialog
        listing={byId(detailsId)}
        isStudent={isStudent}
        onClose={() => setDetailsId(null)}
        onApply={() => {
          setApplyId(detailsId);
          setDetailsId(null);
        }}
      />
      <ApplyDialog listing={byId(applyId)} onClose={() => setApplyId(null)} />
    </Box>
  );
}
