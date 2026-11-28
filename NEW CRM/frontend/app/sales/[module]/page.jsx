import { notFound } from 'next/navigation';
import AppShell from '../../../components/app-shell';
import {
  ActivityFeedView,
  ProspectingAgentView,
  SalesAnalyticsView,
  SalesCalendarView,
  SalesManagedModuleView,
  SalesWorkspaceView,
  TargetAccountsView,
} from '../../../components/crm/sales-pages';

const TITLES = {
  workspace: 'Sales Workspace',
  calendar: 'Calendar',
  'target-accounts': 'Target Accounts',
  'prospecting-agent': 'Prospecting Agent',
  sequences: 'Sequences',
  'activity-feed': 'Activity Feed',
  'coaching-playlists': 'Coaching Playlists',
  analytics: 'Sales Analytics',
};

export async function generateMetadata({ params }) {
  const { module } = await params;
  const label = TITLES[module];
  return { title: label ? `${label} | FORZA-CRM` : 'Sales | FORZA-CRM' };
}

export default async function SalesModulePage({ params }) {
  const { module } = await params;
  if (!TITLES[module]) notFound();

  let content;
  switch (module) {
    case 'workspace':
      content = <SalesWorkspaceView />;
      break;
    case 'calendar':
      content = <SalesCalendarView />;
      break;
    case 'target-accounts':
      content = <TargetAccountsView />;
      break;
    case 'prospecting-agent':
      content = <ProspectingAgentView />;
      break;
    case 'activity-feed':
      content = <ActivityFeedView />;
      break;
    case 'analytics':
      content = <SalesAnalyticsView />;
      break;
    case 'sequences':
      content = (
        <SalesManagedModuleView
          title="Sequences"
          summary="Configure multi-step automated sales follow-up sequences powered by the FORZA-CRM Workflow Engine."
          linkHref="/workflows"
          linkLabel="Open Automation Workflows →"
        />
      );
      break;
    case 'coaching-playlists':
      content = (
        <SalesManagedModuleView
          title="Coaching Playlists"
          summary="Sales enablement playbooks and call coaching workflows connected to Activities and Deals."
          linkHref="/activities"
          linkLabel="Open Sales Activities →"
        />
      );
      break;
    default:
      notFound();
  }

  return <AppShell><main className="content-wrap">{content}</main></AppShell>;
}
