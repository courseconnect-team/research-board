import { createTheme } from '@mui/material/styles';

/** The research board's palette, carried over from CourseConnect's Research page. */
export const brand = {
  accent: '#5A41D8',
  accentDark: '#4A35B8',
  accentText: '#6B5AA8',
  tint: '#F4F1FC',
  tintStrong: '#F6F3FC',
  border: '#EEE9F7',
  borderStrong: '#D7CCF4',
  surface: '#FBFAFE',
  ink: '#1F1B2E',
  muted: '#6B6B78',
} as const;

const theme = createTheme({
  palette: {
    mode: 'light',
    primary: { main: brand.accent, dark: brand.accentDark },
    secondary: { main: '#FA4616' }, // UF orange
    background: { default: '#FAF9FD' },
  },
  shape: { borderRadius: 12 },
  typography: {
    button: { textTransform: 'none', fontWeight: 600 },
  },
  components: {
    MuiButton: {
      defaultProps: { disableElevation: true },
      styleOverrides: { root: { borderRadius: 999 } },
    },
    MuiDialog: {
      styleOverrides: { paper: { borderRadius: 16 } },
    },
  },
});

export default theme;
