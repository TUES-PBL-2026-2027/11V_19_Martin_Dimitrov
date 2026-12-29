import { defineConfig } from 'vite'

/** Adds the embeddable script to the build of the dashboard, always under the same name. */
export default defineConfig({
  publicDir: false,
  build: {
    emptyOutDir: false,
    lib: { entry: 'src/widget/widget.ts', formats: ['iife'], name: 'NotiflowWidget', fileName: () => 'widget.js' },
  },
})
