import {StrictMode} from 'react';
import {createRoot} from 'react-dom/client';
import posthog from 'posthog-js';
import {PostHogErrorBoundary} from '@posthog/react';
import {App} from './App.tsx';
import {createQueryClient, loadSession} from '@/shared/api';
import {createAppRouter} from './router';
import './styles/index.css';

const posthogToken = import.meta.env.VITE_PUBLIC_POSTHOG_PROJECT_TOKEN;
const posthogHost = import.meta.env.VITE_PUBLIC_POSTHOG_HOST;

if (posthogToken && posthogHost) {
    posthog.init(posthogToken, {
        api_host: posthogHost,
        defaults: '2025-11-30',
        capture_exceptions: {
            capture_unhandled_errors: true,
            capture_unhandled_rejections: true,
            capture_console_errors: false,
        },
        logs: {
            serviceName: 'software-archive-frontend',
            environment: import.meta.env.MODE,
        },
    });
    posthog.logger.info('application initialized', {
        event: 'application_initialized',
    });
} else if (import.meta.env.DEV) {
    const missingVariable = posthogToken ? 'VITE_PUBLIC_POSTHOG_HOST' : 'VITE_PUBLIC_POSTHOG_PROJECT_TOKEN';
    throw new Error(`${missingVariable} variable required by PostHog is missing or un-configured, this causes events to be silently missed. This error stops appearing once ${missingVariable} is configured`);
}

const root = document.getElementById('root');
if (root === null) {
    throw new Error('Root element #root is missing in index.html');
}

// Who is signed in is asked before the first route preloads: what it reads waits for the answer (CurrentUserProvider
// reports a failure).
loadSession().catch(() => {
    posthog.logger.warn('session bootstrap failed', {
        event: 'session_bootstrap_failed',
    });
});
const queryClient = createQueryClient();
const router = createAppRouter(queryClient);

createRoot(root).render(
    <StrictMode>
        <PostHogErrorBoundary>
            <App router={router} queryClient={queryClient}/>
        </PostHogErrorBoundary>
    </StrictMode>,
);
