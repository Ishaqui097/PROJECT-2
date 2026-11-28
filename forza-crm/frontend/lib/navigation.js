export const NAV_AREAS = [
  {
    id: 'crm',
    label: 'CRM',
    railLabel: 'CRM',
    icon: '◈',
    categories: [
      {
        id: 'crm-core',
        label: 'Core Records',
        items: [
          { label: 'Dashboard', href: '/', icon: '▦', matchExact: true },
          { label: 'Contacts', href: '/contacts', icon: '◉' },
          { label: 'Companies', href: '/companies', icon: '▤' },
          { label: 'Leads', href: '/leads', icon: '◇' },
          { label: 'Deals', href: '/deals', icon: '↗' },
          { label: 'Pipelines', href: '/pipelines', icon: '⫼' },
        ],
      },
    ],
  },
  {
    id: 'sales',
    label: 'Sales',
    railLabel: 'Sales',
    icon: '↗',
    categories: [
      {
        id: 'sales-daily',
        items: [
          { label: 'Sales Workspace', href: '/sales/workspace', icon: '▦' },
          { label: 'Calendar', href: '/sales/calendar', icon: '◫', badge: 'New' },
        ],
      },
      {
        id: 'sales-outreach',
        divider: true,
        items: [
          { label: 'Target Accounts', href: '/sales/target-accounts', icon: '▤' },
          { label: 'Prospecting Agent', href: '/sales/prospecting-agent', icon: '✦' },
          { label: 'Sequences', href: '/sales/sequences', icon: '⚡' },
        ],
      },
      {
        id: 'sales-feed',
        divider: true,
        items: [
          { label: 'Activity Feed', href: '/sales/activity-feed', icon: '◷' },
        ],
      },
      {
        id: 'sales-enablement',
        divider: true,
        items: [
          { label: 'Coaching Playlists', href: '/sales/coaching-playlists', icon: '▷' },
          { label: 'Sales Analytics', href: '/sales/analytics', icon: '◔' },
        ],
      },
    ],
  },
  {
    id: 'marketing',
    label: 'Marketing',
    railLabel: 'Marketing',
    icon: '⟐',
    categories: [
      {
        id: 'mkt-channels',
        label: 'Channels & Content',
        items: [
          { label: 'AEO', href: '/marketing/aeo', icon: '✦', badge: 'Beta' },
          { label: 'SEO', href: '/marketing/seo', icon: '◎' },
          { label: 'Campaigns', href: '/marketing/campaigns', icon: '⚑' },
          { label: 'Email Marketing', href: '/marketing/email-marketing', icon: '✉' },
          { label: 'Ads', href: '/marketing/ads', icon: '◈' },
          { label: 'SMS', href: '/marketing/sms', icon: '✉' },
        ],
      },
      {
        id: 'mkt-conversion',
        divider: true,
        label: 'Conversion & Events',
        items: [
          { label: 'Events', href: '/marketing/events', icon: '◫' },
          { label: 'CTAs', href: '/marketing/ctas', icon: '↗' },
        ],
      },
      {
        id: 'mkt-intelligence',
        divider: true,
        label: 'Intelligence & Brand',
        items: [
          { label: 'Buyer Intent', href: '/marketing/buyer-intent', icon: '◉' },
          { label: 'Lead Scoring', href: '/marketing/lead-scoring', icon: '◇' },
          { label: 'Marketing Analytics', href: '/marketing/marketing-analytics', icon: '◔' },
          { label: 'Brand Management', href: '/marketing/brand-management', icon: '▤' },
        ],
      },
    ],
  },
  {
    id: 'data',
    label: 'Productivity & Data',
    railLabel: 'Data',
    icon: '⌕',
    categories: [
      {
        id: 'data-tools',
        items: [
          { label: 'Global Search', href: '/search', icon: '⌕' },
          { label: 'Activities', href: '/activities', icon: '◷' },
          { label: 'Mail', href: '/mail', icon: '✉' },
          { label: 'CSV Exports', href: '/reports#exports', icon: '⇩' },
        ],
      },
    ],
  },
  {
    id: 'analytics',
    label: 'Analytics',
    railLabel: 'Analytics',
    icon: '◔',
    categories: [
      {
        id: 'analytics-core',
        items: [
          { label: 'Reports', href: '/reports', icon: '◔' },
          { label: 'Sales Analytics', href: '/sales/analytics', icon: '◩' },
          { label: 'Forecasting', href: '/reports#forecasting', icon: '↗' },
        ],
      },
    ],
  },
  {
    id: 'automation',
    label: 'Automation & AI',
    railLabel: 'AI',
    icon: '⚡',
    categories: [
      {
        id: 'auto-core',
        items: [
          { label: 'FORZA AI', action: 'open-ai', icon: '✦' },
          { label: 'Workflows', href: '/workflows', icon: '⚡' },
          { label: 'Prospecting Agent', href: '/sales/prospecting-agent', icon: '◈' },
        ],
      },
    ],
  },
  {
    id: 'admin',
    label: 'Administration',
    railLabel: 'Admin',
    icon: '⚙',
    categories: [
      {
        id: 'admin-core',
        items: [
          { label: 'Settings', href: '/settings', icon: '⚙' },
          { label: 'Customization', href: '/settings#custom-fields', icon: '⊞' },
          { label: 'Audit Logs', href: '/workflows#audit', icon: '≡' },
        ],
      },
    ],
  },
];

export const MARKETING_MODULES = {
  aeo: {
    title: 'AEO (Answer Engine Optimization)',
    badge: 'Beta',
    summary: 'Optimize brand visibility and citations across AI answer engines, connected to your CRM product and company positioning.',
    connections: ['Companies', 'Campaigns', 'FORZA AI'],
  },
  seo: {
    title: 'SEO',
    summary: 'Track search topic clusters, landing page performance, and organic lead attribution.',
    connections: ['Leads', 'Campaigns', 'Reports'],
  },
  campaigns: {
    title: 'Campaigns',
    summary: 'Coordinate multi-channel marketing initiatives and attribute generated leads and pipeline revenue.',
    connections: ['Leads', 'Contacts', 'Deals', 'Reports'],
  },
  'email-marketing': {
    title: 'Email Marketing',
    summary: 'Design, send, and track marketing email sequences for segmented CRM contacts and leads.',
    connections: ['Contacts', 'Leads', 'Workflows'],
  },
  ads: {
    title: 'Ads',
    summary: 'Connect paid acquisition campaigns and sync lead capture directly into FORZA-CRM.',
    connections: ['Leads', 'Campaigns', 'Reports'],
  },
  events: {
    title: 'Events',
    summary: 'Manage webinars, conferences, and attendee sync into CRM Contacts and Activities.',
    connections: ['Contacts', 'Activities', 'Campaigns'],
  },
  ctas: {
    title: 'CTAs',
    summary: 'Create trackable calls-to-action that route conversions into Leads and Workflows.',
    connections: ['Leads', 'Workflows'],
  },
  sms: {
    title: 'SMS',
    summary: 'Send permission-based SMS updates and reminders linked to Contact and Lead timelines.',
    connections: ['Contacts', 'Leads', 'Activities'],
  },
  'buyer-intent': {
    title: 'Buyer Intent',
    summary: 'Surface high-intent accounts and trigger automated sales follow-ups.',
    connections: ['Companies', 'Leads', 'Workflows', 'FORZA AI'],
  },
  'lead-scoring': {
    title: 'Lead Scoring',
    summary: 'Rule-based and AI-assisted lead scoring connected directly to the live Leads module (0–100 scoring is active in Leads).',
    connections: ['Leads', 'Workflows', 'FORZA AI'],
    liveHref: '/leads',
    liveLabel: 'Open Live Leads & Scores →',
  },
  'marketing-analytics': {
    title: 'Marketing Analytics',
    summary: 'Measure multi-touch attribution, campaign ROI, and funnel conversion into Deals.',
    connections: ['Leads', 'Deals', 'Reports'],
  },
  'brand-management': {
    title: 'Brand Management',
    summary: 'Centralize brand voice, templates, and visual guidelines for Email, SMS, and FORZA AI.',
    connections: ['Email Marketing', 'FORZA AI', 'Settings'],
  },
};
