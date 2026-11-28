import { notFound } from 'next/navigation';
import AppShell from '../../../components/app-shell';
import { MARKETING_MODULES } from '../../../lib/navigation';
import { CampaignsWorkspace, MarketingAnalyticsWorkspace } from '../../../components/marketing/campaigns-analytics-hub';
import { EmailMarketingWorkspace, SmsWorkspace, AdsWorkspace } from '../../../components/marketing/channels-hub';
import { AeoWorkspace, SeoWorkspace, EventsWorkspace, CtasWorkspace } from '../../../components/marketing/growth-intelligence-hub';
import { BuyerIntentWorkspace, LeadScoringWorkspace, BrandManagementWorkspace } from '../../../components/marketing/intent-scoring-brand-hub';

export async function generateMetadata({ params }) {
  const { module } = await params;
  const info = MARKETING_MODULES[module];
  return { title: info ? `${info.title} | FORZA-CRM` : 'Marketing | FORZA-CRM' };
}

function renderWorkspace(module) {
  switch (module) {
    case 'aeo': return <AeoWorkspace />;
    case 'seo': return <SeoWorkspace />;
    case 'campaigns': return <CampaignsWorkspace />;
    case 'email-marketing': return <EmailMarketingWorkspace />;
    case 'ads': return <AdsWorkspace />;
    case 'sms': return <SmsWorkspace />;
    case 'events': return <EventsWorkspace />;
    case 'ctas': return <CtasWorkspace />;
    case 'buyer-intent': return <BuyerIntentWorkspace />;
    case 'lead-scoring': return <LeadScoringWorkspace />;
    case 'marketing-analytics': return <MarketingAnalyticsWorkspace />;
    case 'brand-management': return <BrandManagementWorkspace />;
    default: return null;
  }
}

export default async function MarketingModulePage({ params }) {
  const { module } = await params;
  const info = MARKETING_MODULES[module];
  if (!info) notFound();

  return (
    <AppShell>
      <main className="content-wrap">
        {renderWorkspace(module)}
      </main>
    </AppShell>
  );
}
