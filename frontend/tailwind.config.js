/**
 * Orgwise theme: Palette A (green ABC270, yellow FEC868, orange FDA769, brown 473C33).
 * The default gray, indigo, blue, green, amber and red scales are remapped to warm
 * equivalents so existing utility classes follow the palette.
 */
const brown = {
  50: '#FBF8EC',
  100: '#F3EEDC',
  200: '#E4DCC6',
  300: '#D6CCB4',
  400: '#ADA192',
  500: '#776B60',
  600: '#6B5F54',
  700: '#5A4E44',
  800: '#4F443A',
  900: '#473C33',
  950: '#2B241F',
};

const leaf = {
  50: '#F4F7EA',
  100: '#E6EDD2',
  200: '#D3E0B0',
  300: '#BFD190',
  400: '#ABC270',
  500: '#93AA58',
  600: '#7A9044',
  700: '#5F7233',
  800: '#4B5A28',
  900: '#3A4520',
  950: '#473C33',
};

const sun = {
  50: '#FFF8E6',
  100: '#FFEFC7',
  200: '#FEE3A6',
  300: '#FEDC94',
  400: '#FEC868',
  500: '#F2B143',
  600: '#D6962A',
  700: '#B07A12',
  800: '#7A5410',
  900: '#5E400B',
  950: '#473C33',
};

const clay = {
  50: '#FFF1E8',
  100: '#FFE2CF',
  200: '#FECDAD',
  300: '#FDB98A',
  400: '#FDA769',
  500: '#F08A45',
  600: '#D06A25',
  700: '#A84B12',
  800: '#8A3D0E',
  900: '#6B2F0B',
  950: '#4A2008',
};

/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        gray: brown,
        indigo: leaf,
        blue: leaf,
        green: leaf,
        amber: sun,
        red: clay,
        brand: {
          green: '#ABC270',
          yellow: '#FEC868',
          'yellow-hover': '#F7B94A',
          orange: '#FDA769',
          brown: '#473C33',
          cream: '#FBF8EC',
        },
      },
      fontFamily: {
        sans: ['"DM Sans"', 'system-ui', 'sans-serif'],
      },
      borderRadius: {
        DEFAULT: '0.75rem',
        sm: '0.5rem',
        md: '0.75rem',
        lg: '1rem',
        xl: '1.5rem',
      },
    },
  },
  plugins: [],
};
