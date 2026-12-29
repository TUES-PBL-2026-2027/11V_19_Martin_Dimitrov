import { createApp } from './app.js'

const { NOTIFLOW_API_KEY = '', NOTIFLOW_URL = 'http://localhost:8080', PORT = '8081' } = process.env
const { NOTIFLOW_PUBLIC_URL = NOTIFLOW_URL } = process.env

const app = createApp({
  apiKey: NOTIFLOW_API_KEY.trim(),
  notiflowUrl: NOTIFLOW_URL,
  notiflowPublicUrl: NOTIFLOW_PUBLIC_URL,
})

app.listen(Number(PORT), () => console.log(`Pine & Co. is open on port ${PORT}`))

// Node ignores this signal when it is the first process of a container.
process.on('SIGTERM', () => process.exit())
