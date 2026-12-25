import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import App from './App.jsx';
import { AuthProvider } from './auth/AuthContext.jsx';
import { GlassProvider } from './glass/GlassContext.jsx';
import './styles/index.css';

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      <GlassProvider>
        <AuthProvider>
          <App />
        </AuthProvider>
      </GlassProvider>
    </BrowserRouter>
  </StrictMode>
);
