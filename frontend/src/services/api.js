import { apiRequest, uploadFile } from './apiClient';

export const filesApi = {
  upload: (file) => uploadFile(file),
};

function qs(params) {
  const sp = new URLSearchParams();
  Object.entries(params || {}).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') {
      sp.set(k, String(v));
    }
  });
  const str = sp.toString();
  return str ? `?${str}` : '';
}

export const authApi = {
  login: (body) => apiRequest('/api/auth/login', { method: 'POST', body, skipAuth: true, suppressAuthRedirect: true }),
  me: (opts = {}) => apiRequest('/api/auth/me', opts),
  updateProfile: (body) => apiRequest('/api/auth/me', { method: 'PUT', body }),
  changePassword: (body) => apiRequest('/api/auth/change-password', { method: 'POST', body }),
};

export const usersApi = {
  create: (body) => apiRequest('/api/users', { method: 'POST', body }),
  list: () => apiRequest('/api/users'),
  get: (id) => apiRequest(`/api/users/${id}`),
  update: (id, body) => apiRequest(`/api/users/${id}`, { method: 'PUT', body }),
  updateStatus: (id, isActive) => apiRequest(`/api/users/${id}/status`, { method: 'PATCH', body: { isActive } }),
  resetPassword: (id, body) => apiRequest(`/api/users/${id}/reset-password`, { method: 'PATCH', body }),
};

export const locationsApi = {
  listRegions: () => apiRequest('/api/locations/regions'),
  createRegion: (body) => apiRequest('/api/locations/regions', { method: 'POST', body }),
  listZones: (regionId) => apiRequest(`/api/locations/zones${qs({ regionId })}`),
  createZone: (body) => apiRequest('/api/locations/zones', { method: 'POST', body }),
  listWoredas: (zoneId) => apiRequest(`/api/locations/woredas${qs({ zoneId })}`),
  createWoreda: (body) => apiRequest('/api/locations/woredas', { method: 'POST', body }),
  listKebeles: (woredaId) => apiRequest(`/api/locations/kebeles${qs({ woredaId })}`),
  createKebele: (body) => apiRequest('/api/locations/kebeles', { method: 'POST', body }),
  assignDa: (body) => apiRequest('/api/locations/da-assignments', { method: 'POST', body }),
  listDaAssignments: (kebeleId) => apiRequest(`/api/locations/kebeles/${kebeleId}/da-assignments`),
};

export const farmersApi = {
  register: (body) => apiRequest('/api/farmers', { method: 'POST', body }),
  list: (kebeleId) => apiRequest(`/api/farmers${qs({ kebeleId })}`),
  listDeleted: () => apiRequest('/api/farmers/trash'),
  get: (id) => apiRequest(`/api/farmers/${id}`),
  lookup: (farmerCode) => apiRequest(`/api/farmers/lookup${qs({ farmerCode })}`),
  readOnlyView: (farmerCode) => apiRequest(`/api/farmer-view/${encodeURIComponent(farmerCode)}`, { skipAuth: true }),
  searchReadOnlyView: (query) => apiRequest(`/api/farmer-view/search${qs({ query })}`, { skipAuth: true }),
  update: (id, body) => apiRequest(`/api/farmers/${id}`, { method: 'PUT', body }),
  softDelete: (id) => apiRequest(`/api/farmers/${id}`, { method: 'DELETE' }),
  restore: (id) => apiRequest(`/api/farmers/${id}/restore`, { method: 'POST' }),
  permanentDelete: (id, confirm = true) => apiRequest(`/api/farmers/${id}/permanent${qs({ confirm })}`, { method: 'DELETE' }),
  listContacts: (id) => apiRequest(`/api/farmers/${id}/contacts`),
  addContact: (id, body) => apiRequest(`/api/farmers/${id}/contacts`, { method: 'POST', body }),
  updateContact: (contactId, body) => apiRequest(`/api/farmers/contacts/${contactId}`, { method: 'PUT', body }),
  removeContact: (contactId, body) => apiRequest(`/api/farmers/contacts/${contactId}/remove`, { method: 'POST', body }),
  listHouses: (id) => apiRequest(`/api/farmers/${id}/houses`),
  addHouse: (id, body) => apiRequest(`/api/farmers/${id}/houses`, { method: 'POST', body }),
  updateHouse: (houseId, body) => apiRequest(`/api/farmers/houses/${houseId}`, { method: 'PUT', body }),
  removeHouse: (houseId, body) => apiRequest(`/api/farmers/houses/${houseId}/remove`, { method: 'POST', body }),
  listHistory: (id) => apiRequest(`/api/farmers/${id}/history`),
};

export const familyApi = {
  listMembers: (farmerId) => apiRequest(`/api/farmers/${farmerId}/family-members`),
  addMember: (farmerId, body) => apiRequest(`/api/farmers/${farmerId}/family-members`, { method: 'POST', body }),
  updateMember: (memberId, body) => apiRequest(`/api/family-members/${memberId}`, { method: 'PUT', body }),
  removeMember: (memberId, body) => apiRequest(`/api/family-members/${memberId}/remove`, { method: 'POST', body }),
  listEvents: (memberId) => apiRequest(`/api/family-members/${memberId}/events`),
  addEvent: (memberId, body) => apiRequest(`/api/family-members/${memberId}/events`, { method: 'POST', body }),
};

export const landApi = {
  listPlots: (farmerId) => apiRequest(`/api/farmers/${farmerId}/land-plots`),
  createPlot: (farmerId, body) => apiRequest(`/api/farmers/${farmerId}/land-plots`, { method: 'POST', body }),
  updatePlot: (plotId, body) => apiRequest(`/api/land-plots/${plotId}`, { method: 'PUT', body }),
  recordEvent: (plotId, body) => apiRequest(`/api/land-plots/${plotId}/events`, { method: 'POST', body }),
  removePlot: (plotId, body) => apiRequest(`/api/land-plots/${plotId}/remove`, { method: 'POST', body }),
  listCrops: (plotId) => apiRequest(`/api/land-plots/${plotId}/crops`),
  addCrop: (plotId, body) => apiRequest(`/api/land-plots/${plotId}/crops`, { method: 'POST', body }),
  listDocuments: (plotId) => apiRequest(`/api/land-plots/${plotId}/documents`),
  addDocument: (plotId, body) => apiRequest(`/api/land-plots/${plotId}/documents`, { method: 'POST', body }),
};

export const productionApi = {
  list: (farmerId) => apiRequest(`/api/farmers/${farmerId}/production-records`),
  record: (farmerId, body) => apiRequest(`/api/farmers/${farmerId}/production-records`, { method: 'POST', body }),
  update: (recordId, body) => apiRequest(`/api/production-records/${recordId}`, { method: 'PUT', body }),
  remove: (recordId, body) => apiRequest(`/api/production-records/${recordId}/remove`, { method: 'POST', body }),
};

export const livestockApi = {
  listTypes: () => apiRequest('/api/livestock-types'),
  createType: (body) => apiRequest('/api/livestock-types', { method: 'POST', body }),
  list: (farmerId) => apiRequest(`/api/farmers/${farmerId}/livestock`),
  add: (farmerId, body) => apiRequest(`/api/farmers/${farmerId}/livestock`, { method: 'POST', body }),
  update: (livestockId, body) => apiRequest(`/api/livestock/${livestockId}`, { method: 'PUT', body }),
  remove: (livestockId, body) => apiRequest(`/api/livestock/${livestockId}/remove`, { method: 'POST', body }),
  listEvents: (livestockId) => apiRequest(`/api/livestock/${livestockId}/events`),
  addEvent: (livestockId, body) => apiRequest(`/api/livestock/${livestockId}/events`, { method: 'POST', body }),
  listProducts: (livestockId) => apiRequest(`/api/livestock/${livestockId}/products`),
  addProduct: (livestockId, body) => apiRequest(`/api/livestock/${livestockId}/products`, { method: 'POST', body }),
};

export const beekeepingApi = {
  list: (farmerId) => apiRequest(`/api/farmers/${farmerId}/beehives`),
  add: (farmerId, body) => apiRequest(`/api/farmers/${farmerId}/beehives`, { method: 'POST', body }),
  update: (beehiveId, body) => apiRequest(`/api/beehives/${beehiveId}`, { method: 'PUT', body }),
  remove: (beehiveId, body) => apiRequest(`/api/beehives/${beehiveId}/remove`, { method: 'POST', body }),
  listEvents: (beehiveId) => apiRequest(`/api/beehives/${beehiveId}/events`),
  addEvent: (beehiveId, body) => apiRequest(`/api/beehives/${beehiveId}/events`, { method: 'POST', body }),
  listHoney: (beehiveId) => apiRequest(`/api/beehives/${beehiveId}/honey-production`),
  addHoney: (beehiveId, body) => apiRequest(`/api/beehives/${beehiveId}/honey-production`, { method: 'POST', body }),
};

export const assetsApi = {
  list: (farmerId) => apiRequest(`/api/farmers/${farmerId}/other-assets`),
  add: (farmerId, body) => apiRequest(`/api/farmers/${farmerId}/other-assets`, { method: 'POST', body }),
  update: (assetId, body) => apiRequest(`/api/other-assets/${assetId}`, { method: 'PUT', body }),
  remove: (assetId, body) => apiRequest(`/api/other-assets/${assetId}/remove`, { method: 'POST', body }),
  listPhotos: (assetId) => apiRequest(`/api/other-assets/${assetId}/photos`),
  addPhoto: (assetId, body) => apiRequest(`/api/other-assets/${assetId}/photos`, { method: 'POST', body }),
};

export const collateralApi = {
  listByFarmer: (farmerId, status) => apiRequest(`/api/farmers/${farmerId}/collaterals${qs({ status })}`),
  listAllProperties: (farmerId) => apiRequest(`/api/farmers/${farmerId}/collaterals/all-properties`),
  register: (farmerId, body) => apiRequest(`/api/farmers/${farmerId}/collaterals`, { method: 'POST', body }),
  updateValue: (collateralId, body) => apiRequest(`/api/collaterals/${collateralId}/value`, { method: 'PATCH', body }),
  remove: (collateralId, body) => apiRequest(`/api/collaterals/${collateralId}/remove`, { method: 'POST', body }),
  listHistory: (collateralId) => apiRequest(`/api/collaterals/${collateralId}/history`),
};

export const marketApi = {
  listPrices: (regionId, woredaId) => apiRequest(`/api/market-prices${qs({ regionId, woredaId })}`),
  createPrice: (body) => apiRequest('/api/market-prices', { method: 'POST', body }),
  updatePrice: (id, body) => apiRequest(`/api/market-prices/${id}`, { method: 'PUT', body }),
  analyzePrice: (body) => apiRequest('/api/market-prices/analyze', { method: 'POST', body }),
  listHistory: (id) => apiRequest(`/api/market-prices/${id}/history`),
  deleteHistory: (historyId) => apiRequest(`/api/market-prices/history/${historyId}`, { method: 'DELETE' }),
  listSuggestions: (status) => apiRequest(`/api/price-suggestions${qs({ status })}`),
  submitSuggestion: (body) => apiRequest('/api/price-suggestions', { method: 'POST', body }),
  reviewSuggestion: (id, body) => apiRequest(`/api/price-suggestions/${id}/review`, { method: 'PATCH', body }),
};

export const transfersApi = {
  request: (body) => apiRequest('/api/transfers', { method: 'POST', body }),
  approve: (transferId) => apiRequest(`/api/transfers/${transferId}/approve`, { method: 'POST' }),
  reject: (transferId) => apiRequest(`/api/transfers/${transferId}/reject`, { method: 'POST' }),
  listByScope: () => apiRequest('/api/transfers/kebele'),
  listByFarmer: (farmerId) => apiRequest(`/api/transfers/farmer/${farmerId}`),
};

export const syncApi = {
  queue: (body, opts = {}) => apiRequest('/api/sync', { method: 'POST', body, ...opts }),
  updateStatus: (syncId, body, opts = {}) => apiRequest(`/api/sync/${syncId}`, { method: 'PATCH', body, ...opts }),
  listMyPending: (opts = {}) => apiRequest('/api/sync/pending', opts),
  listAll: (status) => apiRequest(`/api/sync${qs({ status })}`),
};

export const notificationsApi = {
  listNotifications: (unreadOnly = false) => apiRequest(`/api/notifications${qs({ unreadOnly })}`),
  listTrashedNotifications: () => apiRequest('/api/notifications/trash'),
  markNotificationRead: (id) => apiRequest(`/api/notifications/${id}/read`, { method: 'PATCH' }),
  trashNotification: (id) => apiRequest(`/api/notifications/${id}/trash`, { method: 'POST' }),
  restoreNotification: (id) => apiRequest(`/api/notifications/${id}/restore`, { method: 'POST' }),
  permanentDeleteNotification: (id) => apiRequest(`/api/notifications/${id}/permanent`, { method: 'DELETE' }),
  listAnnouncements: () => apiRequest('/api/announcements'),
  listTrashedAnnouncements: () => apiRequest('/api/announcements/trash'),
  createAnnouncement: (body) => apiRequest('/api/announcements', { method: 'POST', body }),
  markAnnouncementRead: (id) => apiRequest(`/api/announcements/${id}/read`, { method: 'POST' }),
  trashAnnouncement: (id) => apiRequest(`/api/announcements/${id}/trash`, { method: 'POST' }),
  restoreAnnouncement: (id) => apiRequest(`/api/announcements/${id}/restore`, { method: 'POST' }),
  permanentDeleteAnnouncement: (id) => apiRequest(`/api/announcements/${id}/permanent`, { method: 'DELETE' }),
};

export const auditApi = {
  dashboardSummary: () => apiRequest('/api/dashboard/summary'),
  listAuditLogs: () => apiRequest('/api/audit-logs'),
  listTrashedAuditLogs: () => apiRequest('/api/audit-logs/trash'),
  trashAuditLog: (id) => apiRequest(`/api/audit-logs/${id}/trash`, { method: 'POST' }),
  restoreAuditLog: (id) => apiRequest(`/api/audit-logs/${id}/restore`, { method: 'POST' }),
  permanentDeleteAuditLog: (id) => apiRequest(`/api/audit-logs/${id}/permanent`, { method: 'DELETE' }),
  listBackups: () => apiRequest('/api/backups'),
  listTrashedBackups: () => apiRequest('/api/backups/trash'),
  createBackup: (body) => apiRequest('/api/backups', { method: 'POST', body }),
  trashBackup: (id) => apiRequest(`/api/backups/${id}/trash`, { method: 'POST' }),
  restoreBackup: (id) => apiRequest(`/api/backups/${id}/restore`, { method: 'POST' }),
  permanentDeleteBackup: (id) => apiRequest(`/api/backups/${id}/permanent`, { method: 'DELETE' }),
};

export const bankApi = {
  listBanks: () => apiRequest('/api/banks'),
  getBank: (bankId) => apiRequest(`/api/banks/${bankId}`),
  createBank: (body) => apiRequest('/api/banks', { method: 'POST', body }),
  updateBank: (bankId, body) => apiRequest(`/api/banks/${bankId}`, { method: 'PUT', body }),
  updateBankStatus: (bankId, isActive) => apiRequest(`/api/banks/${bankId}/status`, { method: 'PATCH', body: { isActive } }),
  listBranches: (bankId) => apiRequest(`/api/banks/${bankId}/branches`),
  createBranch: (bankId, body) => apiRequest(`/api/banks/${bankId}/branches`, { method: 'POST', body }),
  updateBranch: (branchId, body) => apiRequest(`/api/banks/branches/${branchId}`, { method: 'PUT', body }),
  updateBranchStatus: (branchId, isActive) => apiRequest(`/api/banks/branches/${branchId}/status`, { method: 'PATCH', body: { isActive } }),
  listOfficers: (bankId) => apiRequest(`/api/banks/${bankId}/officers`),
  listAvailableCandidates: () => apiRequest('/api/bank-officers/available'),
  myOfficerProfile: () => apiRequest('/api/bank-officers/me'),
  assignOfficer: (body) => apiRequest('/api/bank-officers', { method: 'POST', body }),
  updateOfficerStatus: (profileId, isActive) => apiRequest(`/api/bank-officers/${profileId}/status`, { method: 'PATCH', body: { isActive } }),
  portfolioSummary: (bankId) => apiRequest(`/api/bank-reports/summary${qs({ bankId })}`),
  branchesReport: (bankId) => apiRequest(`/api/bank-reports/branches${qs({ bankId })}`),
  allBanksOverview: () => apiRequest('/api/bank-reports/overview'),
};

export const loanApi = {
  searchFarmer: (farmerCode) => apiRequest(`/api/loan-applications/farmer-search${qs({ farmerCode })}`),
  listApplications: (params) => apiRequest(`/api/loan-applications${qs(params)}`),
  getApplication: (applicationId) => apiRequest(`/api/loan-applications/${applicationId}`),
  submitApplication: (body) => apiRequest('/api/loan-applications', { method: 'POST', body }),
  approveApplication: (applicationId) => apiRequest(`/api/loan-applications/${applicationId}/approve`, { method: 'POST' }),
  rejectApplication: (applicationId, rejectionReason) =>
    apiRequest(`/api/loan-applications/${applicationId}/reject`, { method: 'POST', body: { rejectionReason } }),
  listLoans: (params) => apiRequest(`/api/loans${qs(params)}`),
  getLoan: (loanId) => apiRequest(`/api/loans/${loanId}`),
  createLoan: (body) => apiRequest('/api/loans', { method: 'POST', body }),
  getSchedule: (loanId) => apiRequest(`/api/loans/${loanId}/schedule`),
  getCollaterals: (loanId) => apiRequest(`/api/loans/${loanId}/collaterals`),
};

export const repaymentApi = {
  record: (body) => apiRequest('/api/repayments', { method: 'POST', body }),
  listByLoan: (loanId) => apiRequest(`/api/loans/${loanId}/repayments`),
  get: (repaymentId) => apiRequest(`/api/repayments/${repaymentId}`),
};
