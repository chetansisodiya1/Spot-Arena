export type HubTab = 'Friends' | 'Activity' | 'Alerts' | 'Copy' | 'Badges';

/** The social page (behind the social feature flag). */
export const SOCIAL_TABS: HubTab[] = ['Friends', 'Activity', 'Copy'];

/** Personal tools that stay available without social features. */
export const ALERT_TABS: HubTab[] = ['Alerts', 'Badges'];
