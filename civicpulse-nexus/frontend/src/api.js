const API_BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'

export async function api(path, options = {}) {
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers: {
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...options.headers,
    },
    body: options.body ? JSON.stringify(options.body) : undefined,
  })
  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Request failed (${response.status})`)
  }
  if (response.status === 204) return null
  return response.json()
}

export const demoGrievance = {
  id: 'GRV-2024-847',
  citizenId: 'CTZ-2024-1247',
  citizenName: 'Ramesh Kumar',
  ward: 12,
  category: 'Water Supply',
  severity: 'High',
  status: 'In Progress',
  assignedDepartment: 'Water Dept',
  slaDeadline: '2026-06-15',
  description: 'No water supply for 3 days',
  location: 'Sector 5',
  escalationLevel: 1,
  resolutionDetails: 'Pipe repair scheduled',
  eta: '6 hours',
  createdAt: '2026-06-13T10:00:00',
  sample: true,
}

export const demoCitizens = [{
  id: 'CTZ-2024-1247',
  fullName: 'Ramesh Kumar',
  dateOfBirth: '1985-04-12',
  gender: 'Male',
  phoneNumber: '+91 98765 43210',
  email: 'ramesh.kumar@example.com',
  address: '24 Sector 5, Civic Nagar',
  wardNumber: 12,
  createdAt: '2024-01-12T10:00:00',
  sample: true,
}]

export const serviceCatalog = [
  { name: 'Birth Certificate', category: 'Certificates', description: 'Apply for a certified copy of a birth record.', turnaround: '5 working days', icon: 'certificate' },
  { name: 'Water Connection', category: 'Utilities', description: 'Request a new municipal water connection.', turnaround: '10 working days', icon: 'water' },
  { name: 'Property Tax Certificate', category: 'Property', description: 'Request a property tax payment certificate.', turnaround: '3 working days', icon: 'property' },
  { name: 'Waste Collection', category: 'Sanitation', description: 'Request or update residential waste collection.', turnaround: '2 working days', icon: 'waste' },
]
