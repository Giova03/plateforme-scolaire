/** Tailwind 3.4 — design system « Indigo nuit » de Scolaria. */
const colors = {
  nuit: {
    50: '#F6F7FB',
    100: '#E9ECF5',
    200: '#C7CFE4',
    300: '#94A3B8',
    400: '#64748B',
    500: '#475569',
    600: '#334155',
    700: '#1E293B',
    800: '#1A2440',
    900: '#111A2E',
    950: '#0B1120',
  },
  primaire: {
    DEFAULT: '#4F46E5',
    hover: '#4338CA',
    doux: '#EEF2FF',
    accent: '#818CF8',
    sombre: '#6366F1',
  },
};

module.exports = {
  darkMode: 'class',
  content: ['./src/**/*.{html,ts}'],
  theme: {
    extend: {
      colors,
      fontFamily: {
        sans: ['Inter', 'ui-sans-serif', 'system-ui', 'sans-serif'],
      },
      borderRadius: {
        carte: '10px',
        champ: '8px',
      },
      boxShadow: {
        carte: '0 1px 2px rgba(15, 23, 42, 0.06), 0 1px 3px rgba(15, 23, 42, 0.08)',
        surélévation: '0 8px 24px rgba(15, 23, 42, 0.14)',
      },
      transitionDuration: {
        rapide: '150ms',
      },
    },
  },
  plugins: [],
};
