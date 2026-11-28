'use client';

import { useEffect, useState } from 'react';
import { crmRequest } from './crm-client';

export function useCrmSettings() {
  const [settings, setSettings] = useState(null);

  useEffect(() => {
    let active = true;
    crmRequest('settings')
      .then((data) => {
        if (active) setSettings(data);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  return settings;
}

export function getCategoryOptions(settings, category, fallback = []) {
  const list = settings?.optionsByCategory?.[category];
  if (!Array.isArray(list) || list.length === 0) return fallback;
  return list.filter((opt) => opt.active);
}
