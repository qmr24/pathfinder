import type { Config } from "tailwindcss";

const config: Config = {
  content: [
    "./pages/**/*.{js,ts,jsx,tsx,mdx}",
    "./components/**/*.{js,ts,jsx,tsx,mdx}",
    "./app/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      boxShadow: { card: "0 1px 2px rgb(7 29 71 / 0.05), 0 4px 16px rgb(7 29 71 / 0.06)" },
      fontFamily: {
        sans: ["Inter", "system-ui", "sans-serif"],
        display: ["'DM Serif Display'", "Georgia", "serif"],
      },
      colors: {
        // ELEV8 Circle blue, taken from the official logo (800 is the logo's navy).
        navy: {
          50:  "#f2f5fb",
          100: "#e2eaf8",
          200: "#c4d4f0",
          300: "#94afe0",
          400: "#5b82c4",
          500: "#3561a8",
          600: "#1e4a8f",
          700: "#12397c",
          800: "#0a2a66",
          900: "#071d47",
        },
      },
    },
  },
  plugins: [],
};
export default config;
