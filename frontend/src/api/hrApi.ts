import { apiClient } from './client';
import type {
  ApiResponse,
  AuthUser,
  Candidate,
  CompanySettings,
  CompensationStructure,
  Department,
  Designation,
  Employee,
  OfferLetter,
  OfferLetterTemplate,
  PageResponse,
} from '../types';

export const authApi = {
  login: (email: string, password: string) =>
    apiClient.post<ApiResponse<{ accessToken: string; refreshToken: string; expiresInMs: number; user: AuthUser }>>(
      '/auth/login',
      { email, password }
    ),
  logout: (refreshToken?: string | null) =>
    apiClient.post<ApiResponse<void>>('/auth/logout', { refreshToken }),
  me: () => apiClient.get<ApiResponse<AuthUser>>('/auth/me'),
  forgotPassword: (email: string) =>
    apiClient.post<ApiResponse<void>>('/auth/forgot-password', { email }),
  resetPassword: (token: string, newPassword: string) =>
    apiClient.post<ApiResponse<void>>('/auth/reset-password', { token, newPassword }),
  sessions: () => apiClient.get<ApiResponse<any[]>>('/auth/sessions'),
  revokeSession: (id: number) => apiClient.delete<ApiResponse<void>>(`/auth/sessions/${id}`),
  loginHistory: () => apiClient.get<ApiResponse<any[]>>('/auth/login-history'),
};

export const dashboardApi = {
  summary: (departmentId?: number) =>
    apiClient.get<ApiResponse<any>>('/dashboard/summary', { params: { departmentId } }),
  departmentStats: () =>
    apiClient.get<ApiResponse<any[]>>('/dashboard/department-statistics'),
  recruitmentStats: (departmentId?: number) =>
    apiClient.get<ApiResponse<any>>('/dashboard/recruitment-statistics', { params: { departmentId } }),
};

export const departmentApi = {
  list: () => apiClient.get<ApiResponse<Department[]>>('/departments'),
  update: (id: number, data: any) => apiClient.put<ApiResponse<Department>>(`/departments/${id}`, data),
  listDesignations: (departmentId?: number, includeInactive = false) =>
    apiClient.get<ApiResponse<Designation[]>>('/designations', { params: { departmentId, includeInactive } }),
  createDesignation: (data: any) => apiClient.post<ApiResponse<Designation>>('/designations', data),
  updateDesignation: (id: number, data: any) => apiClient.put<ApiResponse<Designation>>(`/designations/${id}`, data),
  disableDesignation: (id: number) => apiClient.delete<ApiResponse<void>>(`/designations/${id}`),
};

export const candidateApi = {
  list: (params: Record<string, any>) =>
    apiClient.get<ApiResponse<PageResponse<Candidate>>>('/candidates', { params }),
  checkDuplicate: (email?: string, phone?: string, excludeId?: number) =>
    apiClient.get<ApiResponse<{ duplicate: boolean; emailExists: boolean; phoneExists: boolean }>>(
      '/candidates/check-duplicate',
      { params: { email, phone, excludeId } }
    ),
  getProfile: (id: number) => apiClient.get<ApiResponse<any>>(`/candidates/${id}`),
  create: (data: any) => apiClient.post<ApiResponse<Candidate>>('/candidates', data),
  update: (id: number, data: any) => apiClient.put<ApiResponse<Candidate>>(`/candidates/${id}`, data),
  updateStatus: (id: number, status: string, feedback?: string) =>
    apiClient.patch<ApiResponse<Candidate>>(`/candidates/${id}/status`, { status, feedback }),
  archive: (id: number, archived: boolean) =>
    apiClient.patch<ApiResponse<Candidate>>(`/candidates/${id}/archive`, { archived }),
  uploadDocument: (id: number, documentType: string, file: File) => {
    const fd = new FormData();
    fd.append('documentType', documentType);
    fd.append('file', file);
    return apiClient.post<ApiResponse<any>>(`/candidates/${id}/documents`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  downloadDocument: (docId: number) =>
    apiClient.get(`/candidates/documents/${docId}/download`, { responseType: 'blob' }),
  addInterview: (id: number, data: any) =>
    apiClient.post<ApiResponse<any>>(`/candidates/${id}/interviews`, data),
};

export const compensationApi = {
  list: (departmentId?: number) =>
    apiClient.get<ApiResponse<CompensationStructure[]>>('/compensation', { params: { departmentId } }),
  create: (data: any) => apiClient.post<ApiResponse<CompensationStructure>>('/compensation', data),
  update: (id: number, data: any) => apiClient.put<ApiResponse<CompensationStructure>>(`/compensation/${id}`, data),
  updateSlabs: (structureId: number, slabs: any[]) =>
    apiClient.put<ApiResponse<CompensationStructure>>(`/compensation/slabs/${structureId}`, slabs),
  calculate: (data: any) => apiClient.post<ApiResponse<any>>('/compensation/calculate', data),
};

export const templateApi = {
  list: (departmentId?: number, includeArchived = false) =>
    apiClient.get<ApiResponse<OfferLetterTemplate[]>>('/templates', { params: { departmentId, includeArchived } }),
  get: (id: number) => apiClient.get<ApiResponse<OfferLetterTemplate>>(`/templates/${id}`),
  create: (data: any) => apiClient.post<ApiResponse<OfferLetterTemplate>>('/templates', data),
  update: (id: number, data: any) => apiClient.put<ApiResponse<OfferLetterTemplate>>(`/templates/${id}`, data),
  updateSections: (id: number, sections: any[]) =>
    apiClient.put<ApiResponse<OfferLetterTemplate>>(`/templates/${id}/sections`, sections),
  duplicate: (id: number) => apiClient.post<ApiResponse<OfferLetterTemplate>>(`/templates/${id}/duplicate`),
  archive: (id: number, archived: boolean) =>
    apiClient.patch<ApiResponse<OfferLetterTemplate>>(`/templates/${id}/archive`, { archived }),
  versions: (id: number) => apiClient.get<ApiResponse<any[]>>(`/templates/${id}/versions`),
  listResponsibilities: (departmentId?: number, designationId?: number) =>
    apiClient.get<ApiResponse<any[]>>('/responsibilities', { params: { departmentId, designationId } }),
  createResponsibility: (data: any) => apiClient.post<ApiResponse<any>>('/responsibilities', data),
  updateResponsibility: (id: number, data: any) => apiClient.put<ApiResponse<any>>(`/responsibilities/${id}`, data),
  deleteResponsibility: (id: number) => apiClient.delete<ApiResponse<void>>(`/responsibilities/${id}`),
  listTerms: (departmentId?: number) =>
    apiClient.get<ApiResponse<any[]>>('/terms', { params: { departmentId } }),
  createTerm: (data: any) => apiClient.post<ApiResponse<any>>('/terms', data),
  updateTerm: (id: number, data: any) => apiClient.put<ApiResponse<any>>(`/terms/${id}`, data),
  deleteTerm: (id: number) => apiClient.delete<ApiResponse<void>>(`/terms/${id}`),
};

export const offerApi = {
  list: (params: Record<string, any>) =>
    apiClient.get<ApiResponse<PageResponse<OfferLetter>>>('/offers', { params }),
  get: (id: number) => apiClient.get<ApiResponse<any>>(`/offers/${id}`),
  preview: (data: any) => apiClient.post<ApiResponse<{ html: string }>>('/offers/preview', data),
  create: (data: any) => apiClient.post<ApiResponse<OfferLetter>>('/offers', data),
  update: (id: number, data: any) => apiClient.put<ApiResponse<OfferLetter>>(`/offers/${id}`, data),
  submit: (id: number, comments?: string) =>
    apiClient.post<ApiResponse<OfferLetter>>(`/offers/${id}/submit`, { comments }),
  approve: (id: number, comments?: string) =>
    apiClient.post<ApiResponse<OfferLetter>>(`/offers/${id}/approve`, { comments }),
  reject: (id: number, comments: string) =>
    apiClient.post<ApiResponse<OfferLetter>>(`/offers/${id}/reject`, { comments }),
  generate: (id: number) => apiClient.post<ApiResponse<OfferLetter>>(`/offers/${id}/generate`),
  issue: (id: number) => apiClient.post<ApiResponse<OfferLetter>>(`/offers/${id}/issue`),
  accept: (id: number, acceptanceStatus: string, comments?: string, onboardingCompleted = false) =>
    apiClient.post<ApiResponse<OfferLetter>>(`/offers/${id}/accept`, {
      acceptanceStatus,
      comments,
      onboardingCompleted,
    }),
  uploadSignedCopy: (id: number, file: File) => {
    const fd = new FormData();
    fd.append('file', file);
    return apiClient.post<ApiResponse<OfferLetter>>(`/offers/${id}/signed-copy`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  downloadPdf: (id: number) => apiClient.get(`/offers/${id}/download/pdf`, { responseType: 'blob' }),
  downloadDocx: (id: number) => apiClient.get(`/offers/${id}/download/docx`, { responseType: 'blob' }),
  downloadSignedCopy: (id: number) => apiClient.get(`/offers/${id}/signed-copy/download`, { responseType: 'blob' }),
  versions: (id: number) => apiClient.get<ApiResponse<any[]>>(`/offers/${id}/versions`),
};

export const employeeApi = {
  list: (params: Record<string, any>) =>
    apiClient.get<ApiResponse<PageResponse<Employee>>>('/employees', { params }),
  get: (id: number) => apiClient.get<ApiResponse<Employee>>(`/employees/${id}`),
  fromCandidate: (candidateId: number, offerLetterId?: number, joiningDate?: string) =>
    apiClient.post<ApiResponse<Employee>>(`/employees/from-candidate/${candidateId}`, {
      offerLetterId,
      joiningDate,
    }),
  update: (id: number, data: any) => apiClient.put<ApiResponse<Employee>>(`/employees/${id}`, data),
};

export const reportApi = {
  get: (reportType: string, params: Record<string, any>) =>
    apiClient.get<ApiResponse<{ title: string; columns: string[]; rows: string[][] }>>(
      `/reports/${reportType}`,
      { params }
    ),
  exportFile: (reportType: string, format: 'pdf' | 'xlsx' | 'csv', params: Record<string, any>) =>
    apiClient.get(`/reports/${reportType}/export`, {
      params: { ...params, format },
      responseType: 'blob',
    }),
};

export const notificationApi = {
  list: () => apiClient.get<ApiResponse<any[]>>('/notifications'),
  unreadCount: () => apiClient.get<ApiResponse<{ count: number }>>('/notifications/unread-count'),
  markRead: (id: number) => apiClient.patch<ApiResponse<void>>(`/notifications/${id}/read`),
  markAllRead: () => apiClient.post<ApiResponse<void>>('/notifications/read-all'),
};

export const userApi = {
  list: () => apiClient.get<ApiResponse<any[]>>('/users'),
  roles: () => apiClient.get<ApiResponse<any[]>>('/roles'),
  create: (data: any) => apiClient.post<ApiResponse<any>>('/users', data),
  update: (id: number, data: any) => apiClient.put<ApiResponse<any>>(`/users/${id}`, data),
  toggleStatus: (id: number, active: boolean) =>
    apiClient.patch<ApiResponse<any>>(`/users/${id}/status`, { active }),
  resetPassword: (id: number, newPassword: string) =>
    apiClient.post<ApiResponse<void>>(`/users/${id}/reset-password`, { newPassword }),
};

export const companyApi = {
  getSettings: () => apiClient.get<ApiResponse<CompanySettings>>('/company/settings'),
  updateSettings: (data: Partial<CompanySettings>) =>
    apiClient.put<ApiResponse<CompanySettings>>('/company/settings', data),
  uploadBranding: (assetType: 'logo' | 'signature' | 'seal', file: File) => {
    const fd = new FormData();
    fd.append('file', file);
    return apiClient.post<ApiResponse<CompanySettings>>(`/company/branding/${assetType}`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
};

export const auditApi = {
  list: (params: Record<string, any>) =>
    apiClient.get<ApiResponse<PageResponse<any>>>('/audit-logs', { params }),
};

export function triggerBlobDownload(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}
