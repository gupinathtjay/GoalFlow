import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  build: {
    target: 'es2020',
    sourcemap: false,
    rollupOptions: {
      output: {
        manualChunks: {
          react: ['react', 'react-dom', 'react-router-dom'],
          firebase_core: ['firebase/app', 'firebase/auth'],
          firebase_firestore: ['firebase/firestore'],
          icons: ['lucide-react'],
        },
      },
    },
  },
});
