import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

const backend = 'http://localhost:8080'

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: { '/api': backend, '/actuator': backend, '/swagger-ui': backend, '/v3': backend },
  },
  test: {
    environment: 'jsdom',
    setupFiles: './src/test/setup.ts',
    // Only a limit for tests that hang. The defaults are too short when the computer is busy.
    testTimeout: 60_000,
    expect: { poll: { timeout: 10_000 } },
  },
})
