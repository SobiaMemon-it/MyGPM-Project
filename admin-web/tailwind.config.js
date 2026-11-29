/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: {
          50: '#f0f4ff',
          100: '#dbe4fe',
          200: '#bfd0fe',
          300: '#93b1fd',
          400: '#6088fa',
          500: '#3b65f5',
          600: '#2747e9',
          700: '#1e34cb',
          800: '#1d2ca3',
          900: '#1c2880',
          950: '#11174c',
        }
      }
    },
  },
  plugins: [],
}
