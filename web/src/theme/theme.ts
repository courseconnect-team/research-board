import { createTheme } from '@mui/material/styles';

// Same palette as CourseConnect (https://brandcenter.ufl.edu/colors/).
const theme = createTheme({
  palette: {
    mode: 'light',
    primary: { main: '#0021a5' },
    secondary: { main: '#FA4616' },
  },
});

export default theme;
