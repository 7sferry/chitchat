/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

import {defineConfig} from 'vite';
import react from '@vitejs/plugin-react';
import {fileURLToPath, URL} from 'node:url';

const apiTarget = process.env.VITE_PROXY_TARGET ?? 'http://localhost:8280';

export default defineConfig({
	plugins: [react()],
	server: {
		port: 8273,
		strictPort: true,
		proxy: {
			'/api': {
				target: apiTarget,
				ws: true,
			},
		},
	},
	resolve: {
		alias: {
			'@': fileURLToPath(new URL('./src', import.meta.url)),
		},
	},
});
