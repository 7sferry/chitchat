/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

export function nextPath(search: string): string {
	const next = new URLSearchParams(search).get('next');
	return next && next.startsWith('/') && !next.startsWith('//') ? next : '/';
}
