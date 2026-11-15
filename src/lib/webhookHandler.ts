// Webhook handler utility for trial leads
// This utility helps handle incoming webhook data from external systems

export interface WebhookLead {
  fullName: string;
  age: string;
  gender: string;
  bodyWeight: string;
  mobile: string;
  experienceLevel: string;
  preferredTiming: string;
  healthConsiderations: string;
  hasYogaMat: string;
  trialDate: string;
}

/**
 * Validate and process incoming webhook lead data
 */
export const processWebhookLead = (data: unknown): WebhookLead | null => {
  if (!data || typeof data !== 'object') return null;

  const lead = data as Partial<WebhookLead>;

  // Validate required fields
  if (!lead.fullName || !lead.mobile) return null;

  // Sanitize and return
  return {
    fullName: String(lead.fullName).trim(),
    age: String(lead.age || ''),
    gender: String(lead.gender || ''),
    bodyWeight: String(lead.bodyWeight || ''),
    mobile: String(lead.mobile || '').trim(),
    experienceLevel: String(lead.experienceLevel || 'Not specified'),
    preferredTiming: String(lead.preferredTiming || ''),
    healthConsiderations: String(lead.healthConsiderations || ''),
    hasYogaMat: String(lead.hasYogaMat || ''),
    trialDate: String(lead.trialDate || '')
  };
};

/**
 * Send trial lead to configured webhook endpoint
 */
export const sendLeadToWebhook = async (webhookUrl: string, lead: WebhookLead): Promise<boolean> => {
  try {
    const response = await fetch(webhookUrl, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Webhook-Source': 'samyuktha-yoga-app'
      },
      body: JSON.stringify(lead)
    });
    return response.ok;
  } catch (error) {
    console.error('Webhook send failed:', error);
    return false;
  }
};

/**
 * Format webhook data for display
 */
export const formatWebhookData = (lead: WebhookLead): string => {
  return JSON.stringify(lead, null, 2);
};
