import { defineConfig } from 'vitest/config';

export default defineConfig({
  test: {
    clearMocks: true,
    coverage: {
      provider: 'v8',
    },
    environment: 'node',
    // Prints the name of every test, so the output shows each spec case
    reporters: process.env['GITHUB_ACTIONS']
      ? ['tree', 'github-actions']
      : ['tree'],
    include: [
      'src/**/*.{test,spec}.{js,ts}',
      'src/**/*.spec.verify.ts',
    ],
    exclude: ['**/node_modules/**', '**/dist/**'],
  },
});
