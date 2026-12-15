export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface AuthUser {
  id: number;
  fullName: string;
  email: string;
  phone?: string;
  active: boolean;
  departmentId?: number;
  departmentCode?: string;
  departmentName?: string;
  scopedDepartmentCode?: string;
  roles: string[];
  permissions: string[];
  lastLoginAt?: string;
}

export interface Department {
  id: number;
  code: string;
  name: string;
  description?: string;
  themeColor: string;
  defaultWorkMode?: string;
  defaultWorkingDays?: string;
  defaultWorkingHours?: string;
  defaultNoticePeriodDays?: number;
  active: boolean;
}

export interface Designation {
  id: number;
  department: Department;
  code: string;
  name: string;
  description?: string;
  defaultEmploymentType?: string;
  custom: boolean;
  active: boolean;
}

export interface Candidate {
  id: number;
  candidateCode: string;
  fullName: string;
  email: string;
  phone: string;
  address?: string;
  dateOfBirth?: string;
  departmentId: number;
  departmentCode: string;
  departmentName: string;
  departmentThemeColor: string;
  designationId?: number;
  designationName?: string;
  customDesignation?: string;
  effectiveDesignation: string;
  qualification?: string;
  collegeUniversity?: string;
  graduationYear?: number;
  experienceYears?: number;
  employmentPreference?: string;
  workMode?: string;
  availability?: string;
  availableJoiningDate?: string;
  registrationDate: string;
  candidateSource?: string;
  status: string;
  selectionStatus?: string;
  interviewFeedback?: string;
  additionalNotes?: string;
  departmentProfile: Record<string, any>;
  archived: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CandidateDocument {
  id: number;
  candidateId: number;
  documentType: string;
  fileName: string;
  contentType?: string;
  fileSize: number;
  createdAt: string;
}

export interface InterviewRecord {
  id: number;
  candidateId: number;
  roundName: string;
  interviewerName?: string;
  scheduledAt?: string;
  conductedAt?: string;
  mode?: string;
  rating?: number;
  feedback?: string;
  outcome: string;
  createdAt: string;
}

export interface CompensationSlab {
  id?: number;
  slabOrder: number;
  minUnits: number;
  maxUnits?: number | null;
  ratePerUnit: number;
  fixedBonus?: number;
  label?: string;
}

export interface CompensationStructure {
  id: number;
  code: string;
  name: string;
  department: Department;
  designation?: Designation | null;
  compensationType: string;
  currency: string;
  monthlySalary?: number | null;
  annualCtc?: number | null;
  monthlyStipend?: number | null;
  hourlyRate?: number | null;
  salaryRange?: string;
  commissionPercentage?: number | null;
  incentiveDetails?: string;
  conversionCalculationMethod?: string;
  paymentFrequency?: string;
  eligibilityRules?: string;
  verificationCriteria?: string;
  exclusions?: string;
  paymentConditions?: string;
  active: boolean;
  slabs: CompensationSlab[];
}

export interface OfferSection {
  sectionKey: string;
  sectionTitle: string;
  content: string;
  sortOrder: number;
  enabled: boolean;
  pageBreakBefore: boolean;
}

export interface OfferLetterTemplate {
  id: number;
  code: string;
  name: string;
  department: Department;
  designation?: Designation | null;
  employmentType?: string;
  headerTitle: string;
  subjectTemplate: string;
  introText?: string;
  footerText?: string;
  defaultCompensation?: CompensationStructure | null;
  currentVersion: number;
  active: boolean;
  archived: boolean;
  sections: OfferSection[];
}

export interface ResponsibilityItem {
  id?: number;
  title: string;
  description: string;
  sortOrder?: number;
}

export interface CompensationSnapshot {
  structureId?: number;
  structureName: string;
  compensationType: string;
  currency: string;
  monthlySalary?: number | null;
  annualCtc?: number | null;
  monthlyStipend?: number | null;
  hourlyRate?: number | null;
  salaryRange?: string;
  commissionPercentage?: number | null;
  incentiveDetails?: string;
  conversionCalculationMethod?: string;
  paymentFrequency?: string;
  eligibilityRules?: string;
  verificationCriteria?: string;
  exclusions?: string;
  paymentConditions?: string;
  slabs?: CompensationSlab[];
}

export interface OfferLetter {
  id: number;
  offerNumber: string;
  employeeCode?: string | null;
  candidateId: number;
  candidateCode: string;
  candidateName: string;
  candidateEmail: string;
  departmentId: number;
  departmentCode: string;
  departmentName: string;
  departmentThemeColor: string;
  designationId?: number;
  effectiveDesignation: string;
  templateId?: number;
  templateVersionUsed?: number;
  status: string;
  acceptanceStatus: string;
  currentVersion: number;
  employmentType: string;
  workMode?: string;
  joiningDate?: string;
  workLocation?: string;
  workingDays?: string;
  workingHours?: string;
  reportingManager?: string;
  reportingAuthority?: string;
  probationPeriod?: string;
  contractDuration?: string;
  noticePeriod?: string;
  subjectLine?: string;
  introText?: string;
  compensation: CompensationSnapshot;
  responsibilities: ResponsibilityItem[];
  sections: OfferSection[];
  styling?: {
    headerTitle?: string;
    footerText?: string;
    fontSize?: string;
    paragraphSpacing?: string;
    showLogo?: boolean;
    showSignature?: boolean;
    showSeal?: boolean;
    hrContactsText?: string;
  };
  renderedHtml?: string;
  offerIssueDate?: string;
  expiryDate?: string;
  acceptedAt?: string;
  declinedAt?: string;
  candidateComments?: string;
  signedOfferPath?: string;
  onboardingCompleted: boolean;
  onboardingCompletedAt?: string;
  hasPdf: boolean;
  hasDocx: boolean;
  approvedAt?: string;
  issuedAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface Employee {
  id: number;
  employeeCode: string;
  candidateId: number;
  candidateCode: string;
  offerLetterId: number;
  offerNumber: string;
  fullName: string;
  email: string;
  phone: string;
  address?: string;
  departmentId: number;
  departmentCode: string;
  departmentName: string;
  effectiveDesignation: string;
  employmentType: string;
  joiningDate?: string;
  workMode?: string;
  workLocation?: string;
  reportingManager?: string;
  compensationSnapshotJson: string;
  employmentStatus: string;
  offerLetterPath?: string;
  notes?: string;
  createdAt: string;
}

export interface CompanySettings {
  id: number;
  companyName: string;
  logoPath?: string;
  address?: string;
  officialEmail: string;
  contactNumber?: string;
  website?: string;
  letterheadTitle?: string;
  letterheadSubtitle?: string;
  authorizedSignatoryName?: string;
  authorizedSignatoryDesignation?: string;
  signatureImagePath?: string;
  companySealPath?: string;
  documentFooter?: string;
  techOfferPrefix: string;
  hrOfferPrefix: string;
  telecallerOfferPrefix: string;
  candidatePrefix: string;
  employeePrefix: string;
  smtpEnabled: boolean;
  smtpHost?: string;
  smtpPort?: number;
  smtpUsername?: string;
  smtpSenderName?: string;
  smtpSenderAddress?: string;
  updatedAt?: string;
}
