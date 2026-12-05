/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

export const env = {
	apiBaseUrl: (import.meta.env.VITE_API_BASE_URL as string | undefined) ?? '/api',
	apiTimeoutMs: 15000,
} as const;
