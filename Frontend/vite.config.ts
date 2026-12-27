import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { defineConfig, loadEnv } from 'vite';

const directory = path.dirname(fileURLToPath(import.meta.url));

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, directory, '');
  const proxy = {
    '/backend': {
      target: env.GATEWAY_TARGET || 'http://localhost:8089',
      changeOrigin: true,
      rewrite: (requestPath: string) => requestPath.replace(/^\/backend/, ''),
    },
  };
  return {
    plugins: [
      react(), tailwindcss(),
      {
        name: 'copy-unbundled-src-assets',
        apply: 'build',
        closeBundle() {
          const source = path.resolve(directory, 'src/assets');
          const destination = path.resolve(directory, 'dist/src/assets');
          if (fs.existsSync(source)) fs.cpSync(source, destination, { recursive: true });
        },
      },
    ],
    resolve: { alias: { '@': directory } },
    server: { port: 3000, strictPort: true, host: '0.0.0.0', proxy },
    preview: { port: 3000, strictPort: true, host: '0.0.0.0', proxy },
  };
});
