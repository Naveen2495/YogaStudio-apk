const API_BASE = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '');

export const isCloudflareApiConfigured = Boolean(API_BASE);

async function apiFetch(path: string, init?: RequestInit) {
  const response = await fetch(`${API_BASE}${path}`, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...(init?.headers || {}),
    },
  });

  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || `Request failed (${response.status})`);
  }

  return response;
}

export async function getPackages() {
  const response = await apiFetch('/api/packages');
  return response.json();
}

export async function createPackage(payload: Record<string, unknown>) {
  const response = await apiFetch('/api/packages', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
  return response.json();
}

export async function updatePackage(id: number, payload: Record<string, unknown>) {
  const response = await apiFetch(`/api/packages/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
  return response.json();
}

export async function deletePackage(id: number) {
  const response = await apiFetch(`/api/packages/${id}`, {
    method: 'DELETE',
  });
  return response.json();
}

export async function getAttendanceStats() {
  const response = await apiFetch('/api/attendance/stats');
  return response.json();
}

export async function getRecentAttendance() {
  const response = await apiFetch('/api/attendance/recent');
  return response.json();
}


