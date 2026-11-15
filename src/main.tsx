import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'

// Load storage polyfill only when needed to reduce the initial boot cost.
void import('./lib/storagePolyfill')

const rootElement = document.getElementById('root');
if (rootElement) {
  createRoot(rootElement).render(
    <StrictMode>
      <App />
    </StrictMode>,
  )
} else {
  console.error("Root element not found");
  const fallbackRoot = document.createElement('div');
  fallbackRoot.id = 'root';
  document.body.appendChild(fallbackRoot);
  createRoot(fallbackRoot).render(
    <StrictMode>
      <App />
    </StrictMode>,
  )
}
