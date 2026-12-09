import type {ReactNode} from 'react';
import {useQuery} from '@tanstack/react-query';
import type {components} from '@/shared/api';
import {platformHardwareQuery} from '../api/software-queries';
import {PlatformHardwareContext} from './platform-hardware-context';

export interface PlatformHardwareProviderProps {
    readonly platform: components['schemas']['Platform'];
    readonly children: ReactNode;
}

/** Loads the hardware of a platform for the blocks inside; takes over the call its route preloaded. */
export function PlatformHardwareProvider({platform, children}: PlatformHardwareProviderProps) {
    const query = useQuery(platformHardwareQuery(platform));
    return <PlatformHardwareContext value={query}>{children}</PlatformHardwareContext>;
}
