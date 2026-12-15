'use client';

import { Box, Button, Chip, FormControl, InputBase, InputLabel, MenuItem, Select, Stack, Typography } from '@mui/material';
import SearchIcon from '@mui/icons-material/Search';
import CloseIcon from '@mui/icons-material/Close';
import { useDepartments, useOptions } from '@/api/hooks';
import type { ListingFilters as Filters } from '@/api/types';
import { brand } from '@/theme/theme';

const pillSelectSx = { minWidth: 160, '& .MuiOutlinedInput-root': { borderRadius: '999px' } };
const chipSx = { backgroundColor: brand.tint, color: brand.accentDark };

/** Search + department/level/term filters; all filtering happens on the server. */
export default function ListingFilters({
  value,
  search,
  onSearchChange,
  onChange,
  summary,
}: {
  value: Filters;
  /** Raw search text (the caller debounces it into value.q). */
  search: string;
  onSearchChange: (q: string) => void;
  onChange: (next: Filters) => void;
  summary: string;
}) {
  const departments = useDepartments();
  const options = useOptions();
  const set = (patch: Partial<Filters>) => onChange({ ...value, ...patch });
  const deptCode = departments.data?.find((d) => d.id === value.department)?.code;
  const active = Boolean(search || value.department || value.level || value.term);

  return (
    <Box
      sx={{
        backgroundColor: '#fff',
        border: `1px solid ${brand.border}`,
        borderRadius: '16px',
        p: 2,
        mb: 2.5,
        boxShadow: '0 1px 3px rgba(16, 24, 40, 0.04)',
      }}
    >
      <Box display="flex" alignItems="center" gap={1.5} flexWrap="wrap">
        <Box
          sx={{
            display: 'flex',
            alignItems: 'center',
            backgroundColor: brand.tintStrong,
            borderRadius: '999px',
            px: 2,
            height: 44,
            flex: '1 1 260px',
            minWidth: 220,
            '&:focus-within': { boxShadow: '0 0 0 3px rgba(90, 65, 216, 0.18)', backgroundColor: '#fff' },
          }}
        >
          <SearchIcon sx={{ color: brand.accent, mr: 1, fontSize: 20 }} />
          <InputBase
            placeholder="Search titles and descriptions…"
            value={search}
            onChange={(e) => onSearchChange(e.target.value)}
            sx={{ flex: 1, fontSize: '0.9rem' }}
            inputProps={{ 'aria-label': 'Search positions' }}
          />
          {search && (
            <CloseIcon
              sx={{ color: '#888', cursor: 'pointer', fontSize: 18 }}
              onClick={() => onSearchChange('')}
            />
          )}
        </Box>

        <FormControl size="small" sx={pillSelectSx}>
          <InputLabel id="filter-department-label">Department</InputLabel>
          <Select labelId="filter-department-label" value={value.department ?? ''} label="Department" onChange={(e) => set({ department: e.target.value || undefined })}>
            <MenuItem value="">All</MenuItem>
            {(departments.data ?? []).map((d) => (
              <MenuItem key={d.id} value={d.id}>
                {d.code}
              </MenuItem>
            ))}
          </Select>
        </FormControl>

        <FormControl size="small" sx={pillSelectSx}>
          <InputLabel id="filter-level-label">Student level</InputLabel>
          <Select labelId="filter-level-label" value={value.level ?? ''} label="Student level" onChange={(e) => set({ level: e.target.value || undefined })}>
            <MenuItem value="">All</MenuItem>
            {(options.data?.studentLevels ?? []).map((l) => (
              <MenuItem key={l} value={l}>
                {l}
              </MenuItem>
            ))}
          </Select>
        </FormControl>

        <FormControl size="small" sx={pillSelectSx}>
          <InputLabel id="filter-term-label">Term</InputLabel>
          <Select labelId="filter-term-label" value={value.term ?? ''} label="Term" onChange={(e) => set({ term: e.target.value || undefined })}>
            <MenuItem value="">All</MenuItem>
            {(options.data?.terms ?? []).map((t) => (
              <MenuItem key={t} value={t}>
                {t}
              </MenuItem>
            ))}
          </Select>
        </FormControl>
      </Box>

      <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 1.5, mt: 1.75 }}>
        <Stack direction="row" spacing={1} sx={{ flexWrap: 'wrap', rowGap: 1 }}>
          {deptCode && <Chip size="small" label={deptCode} onDelete={() => set({ department: undefined })} sx={chipSx} />}
          {value.level && <Chip size="small" label={value.level} onDelete={() => set({ level: undefined })} sx={chipSx} />}
          {value.term && <Chip size="small" label={value.term} onDelete={() => set({ term: undefined })} sx={chipSx} />}
          {search && <Chip size="small" label={`"${search}"`} onDelete={() => onSearchChange('')} sx={chipSx} />}
          {active && (
            <Button
              size="small"
              onClick={() => {
                onSearchChange('');
                onChange({ mine: value.mine });
              }}
              sx={{ color: '#8D88A1', fontSize: '0.78rem', fontWeight: 500 }}
            >
              Clear all
            </Button>
          )}
        </Stack>
        <Typography variant="body2" sx={{ color: brand.accentText, fontWeight: 500, fontSize: '0.82rem' }}>
          {summary}
        </Typography>
      </Box>
    </Box>
  );
}
