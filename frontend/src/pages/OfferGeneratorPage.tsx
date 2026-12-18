import React, { useEffect, useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import {
  FileText,
  Plus,
  Trash2,
  Eye,
  Send,
  Save,
  ZoomIn,
  ZoomOut,
  Printer,
  Calculator,
  ChevronRight,
  ChevronLeft,
  Search,
  X,
  UserPlus,
} from 'lucide-react';
import {
  candidateApi,
  compensationApi,
  departmentApi,
  offerApi,
  templateApi,
} from '@/api/hrApi';
import { getErrorMessage } from '@/api/client';
import { formatCurrency, getDepartmentTheme } from '@/lib/utils';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input, Label, Select, Textarea } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import type {
  CompensationSlab,
  CompensationSnapshot,
  OfferSection,
  ResponsibilityItem,
} from '@/types';

const STEPS = [
  '1. Department & Role',
  '2. Candidate & Terms',
  '3. Compensation',
  '4. Responsibilities',
  '5. Sections & Clauses',
  '6. Live Preview & Submit',
];

export function OfferGeneratorPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const qc = useQueryClient();
  const editOfferId = searchParams.get('offerId') ? Number(searchParams.get('offerId')) : null;
  const initDeptId = searchParams.get('departmentId') ? Number(searchParams.get('departmentId')) : 0;
  const initCandidateId = searchParams.get('candidateId') ? Number(searchParams.get('candidateId')) : 0;

  const [step, setStep] = useState(0);
  const [departmentId, setDepartmentId] = useState<number>(initDeptId);
  const [designationId, setDesignationId] = useState<string>('');
  const [customDesignation, setCustomDesignation] = useState('');
  const [candidateId, setCandidateId] = useState<number>(initCandidateId);
  const [candidateSearch, setCandidateSearch] = useState('');
  const [candidateDropdownOpen, setCandidateDropdownOpen] = useState(false);
  const [quickAddOpen, setQuickAddOpen] = useState(false);
  const [quickEmail, setQuickEmail] = useState('');
  const [quickPhone, setQuickPhone] = useState('');
  const [templateId, setTemplateId] = useState<number | undefined>();

  // Employment details
  const [employmentType, setEmploymentType] = useState('Full-Time');
  const [workMode, setWorkMode] = useState('Hybrid');
  const [joiningDate, setJoiningDate] = useState('');
  const [workLocation, setWorkLocation] = useState('Chennimalai / Erode / Remote');
  const [workingDays, setWorkingDays] = useState('5 Days (Monday - Friday)');
  const [workingHours, setWorkingHours] = useState('9:30 AM - 6:30 PM IST');
  const [reportingManager, setReportingManager] = useState('');
  const [reportingAuthority, setReportingAuthority] = useState('');
  const [probationPeriod, setProbationPeriod] = useState('3 Months');
  const [contractDuration, setContractDuration] = useState('');
  const [noticePeriod, setNoticePeriod] = useState('30 Calendar Days');
  const [subjectLine, setSubjectLine] = useState('');
  const [introText, setIntroText] = useState('');
  const [expiryDate, setExpiryDate] = useState('');

  // Compensation snapshot
  const [compensation, setCompensation] = useState<CompensationSnapshot>({
    structureName: 'Standard Package',
    compensationType: 'ANNUAL_CTC',
    currency: 'INR',
    monthlySalary: 15000,
    annualCtc: 240000,
    monthlyStipend: null,
    hourlyRate: null,
    salaryRange: '',
    commissionPercentage: null,
    conversionCalculationMethod: 'FINAL_SLAB_RATE_ALL',
    paymentFrequency: 'MONTHLY',
    slabs: [],
  });

  // Responsibilities & Sections
  const [responsibilities, setResponsibilities] = useState<ResponsibilityItem[]>([]);
  const [sections, setSections] = useState<OfferSection[]>([]);
  const [styling, setStyling] = useState({
    headerTitle: '',
    footerText: '',
    fontSize: '13px',
    paragraphSpacing: '12px',
    showLogo: true,
    showSignature: true,
    showSeal: true,
    hrContactsText:
      "SRIDHAR - Founder's Office Associated\nJEEVANPRASATH M - Assistant HR Manager\nCONTACT NUMBER: 7871797667\nCONTACT NUMBER: 7339346465",
  });

  // Preview state
  const [previewHtml, setPreviewHtml] = useState('');
  const [zoom, setZoom] = useState(100);
  const [step1ValidationShown, setStep1ValidationShown] = useState(false);
  const [sampleConversions, setSampleConversions] = useState(15);
  const [sampleTeamSales, setSampleTeamSales] = useState(100000);
  const [calcPreview, setCalcPreview] = useState<any>(null);

  const { data: departments = [] } = useQuery({
    queryKey: ['departments'],
    queryFn: async () => (await departmentApi.list()).data.data,
  });

  useEffect(() => {
    if (!departmentId && departments.length > 0) {
      setDepartmentId(departments[0].id);
    }
  }, [departments, departmentId]);

  const activeDept = useMemo(
    () => departments.find((d) => d.id === departmentId),
    [departments, departmentId]
  );

  const { data: designations = [] } = useQuery({
    queryKey: ['designations', departmentId],
    enabled: !!departmentId,
    queryFn: async () => (await departmentApi.listDesignations(departmentId)).data.data,
  });

  const { data: candidatesPage } = useQuery({
    queryKey: ['candidates-for-offer', departmentId],
    enabled: !!departmentId,
    queryFn: async () => (await candidateApi.list({ departmentId, archived: false, size: 100 })).data.data,
  });

  const { data: templates = [] } = useQuery({
    queryKey: ['templates', departmentId],
    enabled: !!departmentId,
    queryFn: async () => (await templateApi.list(departmentId)).data.data,
  });

  const { data: compStructures = [] } = useQuery({
    queryKey: ['compensation', departmentId],
    enabled: !!departmentId,
    queryFn: async () => (await compensationApi.list(departmentId)).data.data,
  });

  const { data: termsClauses = [] } = useQuery({
    queryKey: ['terms', departmentId],
    enabled: !!departmentId,
    queryFn: async () => (await templateApi.listTerms(departmentId)).data.data,
  });

  // Load existing offer if editing
  const { data: existingOfferDetail } = useQuery({
    queryKey: ['offer-edit', editOfferId],
    enabled: !!editOfferId,
    queryFn: async () => (await offerApi.get(editOfferId!)).data.data,
  });

  useEffect(() => {
    if (existingOfferDetail?.offer) {
      const o = existingOfferDetail.offer;
      setDepartmentId(o.departmentId);
      setDesignationId(o.designationId ? String(o.designationId) : '');
      setCandidateId(o.candidateId);
      setTemplateId(o.templateId);
      setEmploymentType(o.employmentType || 'Full-Time');
      setWorkMode(o.workMode || '');
      setJoiningDate(o.joiningDate || '');
      setWorkLocation(o.workLocation || '');
      setWorkingDays(o.workingDays || '');
      setWorkingHours(o.workingHours || '');
      setReportingManager(o.reportingManager || '');
      setReportingAuthority(o.reportingAuthority || '');
      setProbationPeriod(o.probationPeriod || '');
      setContractDuration(o.contractDuration || '');
      setNoticePeriod(o.noticePeriod || '');
      setSubjectLine(o.subjectLine || '');
      setIntroText(o.introText || '');
      setExpiryDate(o.expiryDate || '');
      if (o.compensation) setCompensation(o.compensation);
      if (o.responsibilities) setResponsibilities(o.responsibilities);
      if (o.sections) setSections(o.sections);
      if (o.styling) setStyling((prev) => ({ ...prev, ...o.styling }));
      if (o.renderedHtml) setPreviewHtml(o.renderedHtml);
    }
  }, [existingOfferDetail]);

  // Auto-apply department defaults & template when creating new
  useEffect(() => {
    if (editOfferId || !activeDept) return;
    setWorkMode(activeDept.defaultWorkMode || 'Hybrid');
    setWorkingDays(activeDept.defaultWorkingDays || '5 Days');
    setWorkingHours(activeDept.defaultWorkingHours || '9:30 AM - 6:30 PM');
    setNoticePeriod((activeDept.defaultNoticePeriodDays || 15) + ' Calendar Days');
    if (activeDept.code === 'FREELANCE_HR') {
      setEmploymentType('Freelance');
      setWorkLocation('Remote / Work From Home');
    } else if (activeDept.code === 'TELECALLER') {
      setEmploymentType('Performance-Based');
      setWorkLocation('Work From Home');
    } else {
      setEmploymentType('Full-Time');
      setWorkLocation('Bengaluru / Hybrid');
    }
  }, [activeDept, editOfferId]);

  useEffect(() => {
    if (editOfferId || templates.length === 0) return;
    const tpl = templates[0];
    setTemplateId(tpl.id);
    setSubjectLine(tpl.subjectTemplate);
    setIntroText(tpl.introText || '');
    setStyling((prev) => ({
      ...prev,
      headerTitle: tpl.headerTitle,
      footerText: tpl.footerText || '',
    }));
    setSections(tpl.sections.map((s) => ({ ...s })));
    if (tpl.defaultCompensation) {
      const c = tpl.defaultCompensation;
      setCompensation({
        structureId: c.id,
        structureName: c.name,
        compensationType: c.compensationType,
        currency: c.currency || 'INR',
        monthlySalary: c.monthlySalary ?? null,
        annualCtc: c.annualCtc ?? null,
        monthlyStipend: c.monthlyStipend ?? null,
        hourlyRate: c.hourlyRate ?? null,
        commissionPercentage: c.commissionPercentage ?? null,
        incentiveDetails: c.incentiveDetails,
        conversionCalculationMethod: c.conversionCalculationMethod || 'FINAL_SLAB_RATE_ALL',
        paymentFrequency: c.paymentFrequency || 'MONTHLY',
        eligibilityRules: c.eligibilityRules,
        verificationCriteria: c.verificationCriteria,
        exclusions: c.exclusions,
        paymentConditions: c.paymentConditions,
        slabs: c.slabs ? [...c.slabs] : [],
      });
    }
  }, [templates, editOfferId]);

  // Load default responsibilities when department/designation changes
  useEffect(() => {
    if (editOfferId || !departmentId) return;
    const desId = designationId ? Number(designationId) : undefined;
    templateApi.listResponsibilities(departmentId, desId).then((res) => {
      const items = (res.data.data || []).map((r: any) => ({
        title: r.title,
        description: r.description,
      }));
      setResponsibilities(items);
    });
  }, [departmentId, designationId, editOfferId]);

  const buildOfferPayload = () => ({
    candidateId,
    departmentId,
    designationId: designationId ? Number(designationId) : null,
    customDesignation: customDesignation || null,
    templateId: templateId || null,
    employmentType,
    workMode,
    joiningDate: joiningDate || null,
    workLocation,
    workingDays,
    workingHours,
    reportingManager,
    reportingAuthority,
    probationPeriod,
    contractDuration,
    noticePeriod,
    subjectLine,
    introText,
    expiryDate: expiryDate || null,
    compensation,
    responsibilities,
    sections,
    styling,
  });

  const getMissingCandidateEmploymentFields = () => {
    const missing: { key: string; label: string }[] = [];
    if (!candidateId) missing.push({ key: 'candidateId', label: 'Candidate' });
    if (!employmentType.trim()) missing.push({ key: 'employmentType', label: 'Employment Type' });
    if (!workMode.trim()) missing.push({ key: 'workMode', label: 'Work Mode' });
    if (!workLocation.trim()) missing.push({ key: 'workLocation', label: 'Work Location' });
    if (!joiningDate.trim()) missing.push({ key: 'joiningDate', label: 'Joining / Effective Date' });
    if (!workingDays.trim()) missing.push({ key: 'workingDays', label: 'Working Days' });
    if (!workingHours.trim()) missing.push({ key: 'workingHours', label: 'Working Hours / Shift' });
    if (!reportingManager.trim()) missing.push({ key: 'reportingManager', label: 'Reporting Manager' });
    if (!reportingAuthority.trim()) missing.push({ key: 'reportingAuthority', label: 'Reporting Authority' });
    if (!probationPeriod.trim()) missing.push({ key: 'probationPeriod', label: 'Probation Period' });
    if (!noticePeriod.trim()) missing.push({ key: 'noticePeriod', label: 'Notice Period' });
    if (!subjectLine.trim()) missing.push({ key: 'subjectLine', label: 'Offer Subject Line' });
    if (!introText.trim()) missing.push({ key: 'introText', label: 'Opening Paragraph / Introduction' });
    return missing;
  };

  const ensureCandidateEmploymentValid = () => {
    const missing = getMissingCandidateEmploymentFields();
    if (missing.length > 0) {
      setStep1ValidationShown(true);
      setStep(1);
      toast.error(
        `Please fill all required Candidate & Employment fields: ${missing.map((m) => m.label).join(', ')}`
      );
      return false;
    }
    return true;
  };

  const refreshPreview = async () => {
    if (!ensureCandidateEmploymentValid()) {
      return;
    }
    try {
      const res = await offerApi.preview(buildOfferPayload());
      setPreviewHtml(res.data.data.html);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const runCalcPreview = async () => {
    try {
      const res = await compensationApi.calculate({
        compensationType: compensation.compensationType,
        monthlySalary: compensation.monthlySalary,
        annualCtc: compensation.annualCtc,
        monthlyStipend: compensation.monthlyStipend,
        hourlyRate: compensation.hourlyRate,
        commissionPercentage: compensation.commissionPercentage,
        eligibleTeamSales: sampleTeamSales,
        verifiedConversions: sampleConversions,
        conversionCalculationMethod: compensation.conversionCalculationMethod,
        customSlabs: compensation.slabs || [],
      });
      setCalcPreview(res.data.data);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const saveDraftMut = useMutation({
    mutationFn: async (submitAfter: boolean) => {
      if (!ensureCandidateEmploymentValid()) {
        throw new Error('VALIDATION_BLOCKED');
      }
      const payload = buildOfferPayload();
      const saved = editOfferId
        ? (await offerApi.update(editOfferId, payload)).data.data
        : (await offerApi.create(payload)).data.data;
      if (submitAfter) {
        await offerApi.submit(saved.id, 'Submitted from Offer Letter Generator');
      }
      return { saved, submitAfter };
    },
    onSuccess: ({ saved, submitAfter }) => {
      toast.success(submitAfter ? `Offer ${saved.offerNumber} submitted for approval!` : `Draft ${saved.offerNumber} saved`);
      navigate(`/offers/${saved.id}`);
    },
    onError: (err) => {
      if (err instanceof Error && err.message === 'VALIDATION_BLOCKED') return;
      toast.error(getErrorMessage(err));
    },
  });

  const theme = getDepartmentTheme(activeDept?.code);
  const candidates = candidatesPage?.content || [];
  const selectedCandidate = candidates.find((c) => c.id === candidateId) || null;
  const filteredCandidates = candidates.filter((c) => {
    const q = candidateSearch.trim().toLowerCase();
    if (!q) return true;
    return (
      c.fullName.toLowerCase().includes(q) ||
      c.candidateCode.toLowerCase().includes(q) ||
      c.email.toLowerCase().includes(q) ||
      c.phone.toLowerCase().includes(q)
    );
  });

  useEffect(() => {
    if (selectedCandidate && !candidateDropdownOpen) {
      setCandidateSearch(`${selectedCandidate.fullName} (${selectedCandidate.candidateCode})`);
    }
  }, [selectedCandidate, candidateDropdownOpen]);

  const quickRegisterMut = useMutation({
    mutationFn: () =>
      candidateApi.create({
        fullName: candidateSearch.trim(),
        email: quickEmail.trim(),
        phone: quickPhone.trim(),
        departmentId,
        designationId: designationId ? Number(designationId) : null,
        customDesignation: customDesignation || null,
        employmentPreference: employmentType,
        workMode,
        status: 'SELECTED',
      }),
    onSuccess: (res) => {
      const created = res.data.data;
      toast.success(`Registered & selected ${created.fullName} (${created.candidateCode})`);
      setCandidateId(created.id);
      setCandidateSearch(`${created.fullName} (${created.candidateCode})`);
      setQuickAddOpen(false);
      setQuickEmail('');
      setQuickPhone('');
      setCandidateDropdownOpen(false);
      qc.invalidateQueries({ queryKey: ['candidates-for-offer', departmentId] });
      qc.invalidateQueries({ queryKey: ['candidates'] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  return (
    <div className="space-y-5">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 no-print">
        <div>
          <h2 className="text-xl font-bold text-slate-900">
            {editOfferId ? 'Revise Offer Letter' : 'Offer Letter Generator'}
          </h2>
          <p className="text-xs text-slate-500">
            Configure department-specific offer terms, compensation slabs/commissions, responsibilities, and live preview
          </p>
        </div>
        <div className="flex gap-2">
          <Button variant="outline" onClick={refreshPreview} disabled={!candidateId}>
            <Eye className="h-4 w-4" /> Refresh Preview
          </Button>
          <Button variant="outline" onClick={() => saveDraftMut.mutate(false)} disabled={saveDraftMut.isPending || !candidateId}>
            <Save className="h-4 w-4" /> Save Draft
          </Button>
          <Button onClick={() => saveDraftMut.mutate(true)} disabled={saveDraftMut.isPending || !candidateId}>
            <Send className="h-4 w-4" /> Save &amp; Submit for Approval
          </Button>
        </div>
      </div>

      {/* Stepper */}
      <div className="flex overflow-x-auto gap-2 pb-1 no-print">
        {STEPS.map((label, idx) => (
          <button
            key={label}
            type="button"
            onClick={() => {
              if (idx > 1 && !ensureCandidateEmploymentValid()) return;
              setStep(idx);
              if (idx === 5 && candidateId) refreshPreview();
            }}
            className={`shrink-0 rounded-lg px-3.5 py-2 text-xs font-semibold border transition-colors ${
              step === idx
                ? 'bg-blue-900 text-white border-blue-900'
                : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {/* Step 0: Department & Designation */}
      {step === 0 && (
        <Card>
          <CardHeader><CardTitle>Step 1 &amp; 2: Select Department, Designation &amp; Template</CardTitle></CardHeader>
          <CardContent className="space-y-4">
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {departments.map((d) => {
                const t = getDepartmentTheme(d.code);
                const selected = d.id === departmentId;
                return (
                  <button
                    key={d.id}
                    type="button"
                    onClick={() => {
                      setDepartmentId(d.id);
                      setDesignationId('');
                      setCandidateId(0);
                      setCandidateSearch('');
                    }}
                    className={`text-left rounded-xl border border-l-4 p-4 ${t.border} ${
                      selected ? 'ring-2 ring-blue-900 bg-slate-50' : 'bg-white'
                    }`}
                  >
                    <Badge className={t.badge}>{t.label}</Badge>
                    <div className="font-bold text-slate-900 mt-2">{d.name}</div>
                    <div className="text-xs text-slate-500 mt-1">{d.defaultWorkMode}</div>
                  </button>
                );
              })}
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4 pt-2">
              <div>
                <Label>Designation</Label>
                <Select
                  value={designationId}
                  onChange={(e) => {
                    const id = e.target.value;
                    setDesignationId(id);
                    const found = designations.find((x) => String(x.id) === id);
                    if (found?.defaultEmploymentType) setEmploymentType(found.defaultEmploymentType);
                  }}
                >
                  <option value="">Select Designation</option>
                  {designations.map((des) => (
                    <option key={des.id} value={des.id}>{des.name}</option>
                  ))}
                </Select>
              </div>
              <div>
                <Label>Custom Designation Override</Label>
                <Input value={customDesignation} onChange={(e) => setCustomDesignation(e.target.value)} placeholder="Optional custom title" />
              </div>
              <div>
                <Label>Base Offer Template</Label>
                <Select
                  value={templateId || ''}
                  onChange={(e) => {
                    const tid = Number(e.target.value);
                    setTemplateId(tid);
                    const tpl = templates.find((t) => t.id === tid);
                    if (tpl) {
                      setSubjectLine(tpl.subjectTemplate);
                      setIntroText(tpl.introText || '');
                      setSections(tpl.sections.map((s) => ({ ...s })));
                      setStyling((p) => ({ ...p, headerTitle: tpl.headerTitle, footerText: tpl.footerText || '' }));
                    }
                  }}
                >
                  {templates.map((t) => (
                    <option key={t.id} value={t.id}>{t.name} (v{t.currentVersion})</option>
                  ))}
                </Select>
              </div>
            </div>
          </CardContent>
        </Card>
      )}

      {/* Step 1: Candidate & Employment Details */}
      {step === 1 && (
        <Card>
          <CardHeader>
            <CardTitle>Step 3 &amp; 4: Candidate &amp; Employment Configuration</CardTitle>
            <p className="text-xs text-slate-500 mt-1">
              All fields marked with <span className="text-red-500 font-semibold">*</span> are mandatory. Only Offer Expiry Date is optional.
            </p>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="relative">
                <Label>Select or Enter Candidate Name <span className="text-red-500">*</span></Label>
                <div className="relative mt-1">
                  <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400 pointer-events-none" />
                  <Input
                    required
                    value={candidateSearch}
                    onFocus={() => {
                      setCandidateDropdownOpen(true);
                      if (selectedCandidate && candidateSearch.includes(selectedCandidate.candidateCode)) {
                        setCandidateSearch(selectedCandidate.fullName);
                      }
                    }}
                    onChange={(e) => {
                      setCandidateSearch(e.target.value);
                      setCandidateDropdownOpen(true);
                      if (candidateId) setCandidateId(0);
                    }}
                    placeholder="Type candidate name, email, or NEX ID..."
                    className={`pl-9 pr-9 ${step1ValidationShown && !candidateId ? 'border-red-500 focus-visible:ring-red-500' : ''}`}
                  />
                  {(candidateSearch || candidateId > 0) && (
                    <button
                      type="button"
                      onClick={() => {
                        setCandidateId(0);
                        setCandidateSearch('');
                        setQuickAddOpen(false);
                        setCandidateDropdownOpen(true);
                      }}
                      className="absolute right-2.5 top-2 text-slate-400 hover:text-slate-600"
                      title="Clear candidate"
                    >
                      <X className="h-4 w-4" />
                    </button>
                  )}
                </div>

                {selectedCandidate && !candidateDropdownOpen && (
                  <div className="mt-1.5 text-[11px] text-emerald-700 font-medium">
                    Selected: {selectedCandidate.candidateCode} — {selectedCandidate.fullName} ({selectedCandidate.email})
                  </div>
                )}

                {candidateDropdownOpen && (
                  <div className="absolute z-30 mt-1 w-full rounded-lg border border-slate-200 bg-white shadow-lg max-h-64 overflow-y-auto">
                    {filteredCandidates.map((c) => (
                      <button
                        key={c.id}
                        type="button"
                        onClick={() => {
                          setCandidateId(c.id);
                          setCandidateSearch(`${c.fullName} (${c.candidateCode})`);
                          if (!designationId && c.designationId) {
                            setDesignationId(String(c.designationId));
                          } else if (!designationId && !customDesignation && c.customDesignation) {
                            setCustomDesignation(c.customDesignation);
                          }
                          if (c.employmentPreference) {
                            setEmploymentType(c.employmentPreference);
                          }
                          setCandidateDropdownOpen(false);
                          setQuickAddOpen(false);
                        }}
                        className="w-full text-left px-3 py-2 text-xs hover:bg-blue-50 border-b border-slate-100 last:border-b-0 flex items-center justify-between"
                      >
                        <div>
                          <div className="font-semibold text-slate-900">{c.fullName}</div>
                          <div className="text-slate-500">{c.candidateCode} • {c.email} • {c.phone}</div>
                        </div>
                        <Badge className="bg-slate-100 text-slate-700">{c.status}</Badge>
                      </button>
                    ))}
                    {filteredCandidates.length === 0 && (
                      <div className="px-3 py-2 text-xs text-slate-500">
                        No matching candidate in {activeDept?.name || 'this department'}.
                      </div>
                    )}
                    {candidateSearch.trim().length > 0 && (
                      <button
                        type="button"
                        onClick={() => {
                          setQuickAddOpen(true);
                          setCandidateDropdownOpen(false);
                        }}
                        className="w-full text-left px-3 py-2.5 text-xs font-semibold text-blue-800 bg-blue-50 hover:bg-blue-100 flex items-center gap-2 border-t border-blue-200"
                      >
                        <UserPlus className="h-3.5 w-3.5" />
                        Register &amp; Select &ldquo;{candidateSearch.trim()}&rdquo;
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => setCandidateDropdownOpen(false)}
                      className="w-full text-center py-1.5 text-[11px] text-slate-400 hover:bg-slate-50 border-t border-slate-100"
                    >
                      Close list
                    </button>
                  </div>
                )}

                {quickAddOpen && !candidateId && (
                  <div className="mt-2 rounded-lg border border-blue-200 bg-blue-50/60 p-3 space-y-2">
                    <div className="text-xs font-bold text-blue-900">
                      Quick Register Candidate: {candidateSearch.trim()}
                    </div>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                      <Input
                        type="email"
                        placeholder="Candidate Email *"
                        value={quickEmail}
                        onChange={(e) => setQuickEmail(e.target.value)}
                        className="h-8 text-xs bg-white"
                      />
                      <Input
                        placeholder="Candidate Phone *"
                        value={quickPhone}
                        onChange={(e) => setQuickPhone(e.target.value)}
                        className="h-8 text-xs bg-white"
                      />
                    </div>
                    <div className="flex gap-2 justify-end">
                      <Button type="button" size="sm" variant="outline" onClick={() => setQuickAddOpen(false)}>
                        Cancel
                      </Button>
                      <Button
                        type="button"
                        size="sm"
                        disabled={!candidateSearch.trim() || !quickEmail.trim() || !quickPhone.trim() || quickRegisterMut.isPending}
                        onClick={() => quickRegisterMut.mutate()}
                      >
                        {quickRegisterMut.isPending ? 'Saving...' : 'Save & Select'}
                      </Button>
                    </div>
                  </div>
                )}
              </div>
              <div>
                <Label>Employment Type <span className="text-red-500">*</span></Label>
                <Select
                  required
                  value={employmentType}
                  onChange={(e) => setEmploymentType(e.target.value)}
                  className={step1ValidationShown && !employmentType.trim() ? 'border-red-500' : ''}
                >
                  <option value="Full-Time">Full-Time</option>
                  <option value="Full-Time and Trainee">Full-Time and Trainee</option>
                  <option value="Trainee">Trainee</option>
                  <option value="Internship">Internship</option>
                  <option value="Part-Time">Part-Time</option>
                  <option value="Freelance">Freelance</option>
                  <option value="Performance-Based">Performance-Based</option>
                  <option value="Commission-Based">Commission-Based</option>
                  <option value="Contract">Contract</option>
                </Select>
              </div>
              <div>
                <Label>Work Mode <span className="text-red-500">*</span></Label>
                <Input required value={workMode} onChange={(e) => setWorkMode(e.target.value)} className={step1ValidationShown && !workMode.trim() ? 'border-red-500' : ''} />
              </div>
              <div>
                <Label>Work Location <span className="text-red-500">*</span></Label>
                <Input required value={workLocation} onChange={(e) => setWorkLocation(e.target.value)} className={step1ValidationShown && !workLocation.trim() ? 'border-red-500' : ''} />
              </div>
              <div>
                <Label>Joining / Effective Date <span className="text-red-500">*</span></Label>
                <Input required type="date" value={joiningDate} onChange={(e) => setJoiningDate(e.target.value)} className={step1ValidationShown && !joiningDate.trim() ? 'border-red-500' : ''} />
                {step1ValidationShown && !joiningDate.trim() && <p className="text-[11px] text-red-600 mt-1">Joining / Effective Date is required</p>}
              </div>
              <div>
                <Label>Offer Expiry Date <span className="text-xs font-normal text-slate-400">(Optional)</span></Label>
                <Input type="date" value={expiryDate} onChange={(e) => setExpiryDate(e.target.value)} />
              </div>
              <div>
                <Label>Working Days <span className="text-red-500">*</span></Label>
                <Input required value={workingDays} onChange={(e) => setWorkingDays(e.target.value)} className={step1ValidationShown && !workingDays.trim() ? 'border-red-500' : ''} />
              </div>
              <div>
                <Label>Working Hours / Shift <span className="text-red-500">*</span></Label>
                <Input required value={workingHours} onChange={(e) => setWorkingHours(e.target.value)} className={step1ValidationShown && !workingHours.trim() ? 'border-red-500' : ''} />
              </div>
              <div>
                <Label>Reporting Manager <span className="text-red-500">*</span></Label>
                <Input required value={reportingManager} onChange={(e) => setReportingManager(e.target.value)} placeholder="e.g. Engineering Lead / HR Manager" className={step1ValidationShown && !reportingManager.trim() ? 'border-red-500' : ''} />
                {step1ValidationShown && !reportingManager.trim() && <p className="text-[11px] text-red-600 mt-1">Reporting Manager is required</p>}
              </div>
              <div>
                <Label>Reporting Authority <span className="text-red-500">*</span></Label>
                <Input required value={reportingAuthority} onChange={(e) => setReportingAuthority(e.target.value)} placeholder="e.g. Head of Operations / CTO" className={step1ValidationShown && !reportingAuthority.trim() ? 'border-red-500' : ''} />
                {step1ValidationShown && !reportingAuthority.trim() && <p className="text-[11px] text-red-600 mt-1">Reporting Authority is required</p>}
              </div>
              <div>
                <Label>Probation Period <span className="text-red-500">*</span></Label>
                <Input required value={probationPeriod} onChange={(e) => setProbationPeriod(e.target.value)} className={step1ValidationShown && !probationPeriod.trim() ? 'border-red-500' : ''} />
              </div>
              <div>
                <Label>Notice Period <span className="text-red-500">*</span></Label>
                <Input required value={noticePeriod} onChange={(e) => setNoticePeriod(e.target.value)} className={step1ValidationShown && !noticePeriod.trim() ? 'border-red-500' : ''} />
              </div>
            </div>
            <div>
              <Label>Offer Subject Line <span className="text-red-500">*</span></Label>
              <Input required value={subjectLine} onChange={(e) => setSubjectLine(e.target.value)} className={step1ValidationShown && !subjectLine.trim() ? 'border-red-500' : ''} />
            </div>
            <div>
              <Label>Opening Paragraph / Introduction <span className="text-red-500">*</span></Label>
              <Textarea required value={introText} onChange={(e) => setIntroText(e.target.value)} className={step1ValidationShown && !introText.trim() ? 'border-red-500' : ''} />
            </div>
          </CardContent>
        </Card>
      )}

      {/* Step 2: Dynamic Compensation */}
      {step === 2 && (
        <Card>
          <CardHeader><CardTitle>Step 5: Configure Salary, Commission or Conversion Slabs</CardTitle></CardHeader>
          <CardContent className="space-y-4">
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              <div>
                <Label>Load Saved Compensation Structure</Label>
                <Select
                  value={compensation.structureId || ''}
                  onChange={(e) => {
                    const found = compStructures.find((c) => String(c.id) === e.target.value);
                    if (found) {
                      setCompensation({
                        structureId: found.id,
                        structureName: found.name,
                        compensationType: found.compensationType,
                        currency: found.currency || 'INR',
                        monthlySalary: found.monthlySalary ?? null,
                        annualCtc: found.annualCtc ?? null,
                        monthlyStipend: found.monthlyStipend ?? null,
                        hourlyRate: found.hourlyRate ?? null,
                        commissionPercentage: found.commissionPercentage ?? null,
                        incentiveDetails: found.incentiveDetails,
                        conversionCalculationMethod: found.conversionCalculationMethod || 'FINAL_SLAB_RATE_ALL',
                        paymentFrequency: found.paymentFrequency || 'MONTHLY',
                        eligibilityRules: found.eligibilityRules,
                        verificationCriteria: found.verificationCriteria,
                        exclusions: found.exclusions,
                        paymentConditions: found.paymentConditions,
                        slabs: found.slabs ? [...found.slabs] : [],
                      });
                    }
                  }}
                >
                  <option value="">Custom Configuration</option>
                  {compStructures.map((c) => (
                    <option key={c.id} value={c.id}>{c.name}</option>
                  ))}
                </Select>
              </div>
              <div>
                <Label>Compensation Model</Label>
                <Select
                  value={compensation.compensationType}
                  onChange={(e) => setCompensation({ ...compensation, compensationType: e.target.value })}
                >
                  <option value="ANNUAL_CTC">Annual CTC &amp; Monthly Salary</option>
                  <option value="FIXED_MONTHLY">Fixed Monthly Salary</option>
                  <option value="MONTHLY_STIPEND">Monthly Stipend (Intern / Trainee)</option>
                  <option value="HOURLY">Hourly Payment</option>
                  <option value="COMMISSION_BASED">Commission-Based (Freelance HR)</option>
                  <option value="CONVERSION_BASED">Conversion-Based Slabs (Telecaller)</option>
                  <option value="FIXED_PLUS_INCENTIVES">Fixed Salary + Incentives</option>
                  <option value="PERFORMANCE_BASED">Performance-Based Earnings</option>
                  <option value="CUSTOM">Custom Compensation</option>
                </Select>
              </div>
              <div>
                <Label>Payment Frequency</Label>
                <Select
                  value={compensation.paymentFrequency || 'MONTHLY'}
                  onChange={(e) => setCompensation({ ...compensation, paymentFrequency: e.target.value })}
                >
                  <option value="MONTHLY">Monthly</option>
                  <option value="BIWEEKLY">Bi-Weekly</option>
                  <option value="WEEKLY">Weekly</option>
                  <option value="MILESTONE">Milestone / Verification</option>
                </Select>
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              {['ANNUAL_CTC', 'FIXED_MONTHLY', 'FIXED_PLUS_INCENTIVES', 'CUSTOM'].includes(compensation.compensationType) && (
                <>
                  <div>
                    <Label>Monthly Salary (INR)</Label>
                    <Input
                      type="number"
                      value={compensation.monthlySalary ?? ''}
                      onChange={(e) => {
                        const m = e.target.value ? Number(e.target.value) : null;
                        setCompensation({ ...compensation, monthlySalary: m, annualCtc: m ? m * 12 : null });
                      }}
                    />
                  </div>
                  <div>
                    <Label>Annual CTC (INR)</Label>
                    <Input
                      type="number"
                      value={compensation.annualCtc ?? ''}
                      onChange={(e) => setCompensation({ ...compensation, annualCtc: e.target.value ? Number(e.target.value) : null })}
                    />
                  </div>
                  <div>
                    <Label>Salary/Stipend Range (optional, e.g. ₹15,000 TO ₹20,000)</Label>
                    <Input
                      value={compensation.salaryRange || ''}
                      placeholder="₹15,000 TO ₹20,000"
                      onChange={(e) => setCompensation({ ...compensation, salaryRange: e.target.value })}
                    />
                  </div>
                </>
              )}
              {compensation.compensationType === 'MONTHLY_STIPEND' && (
                <div>
                  <Label>Monthly Stipend (INR)</Label>
                  <Input
                    type="number"
                    value={compensation.monthlyStipend ?? ''}
                    onChange={(e) => setCompensation({ ...compensation, monthlyStipend: e.target.value ? Number(e.target.value) : null })}
                  />
                </div>
              )}
              {compensation.compensationType === 'HOURLY' && (
                <div>
                  <Label>Hourly Rate (INR)</Label>
                  <Input
                    type="number"
                    value={compensation.hourlyRate ?? ''}
                    onChange={(e) => setCompensation({ ...compensation, hourlyRate: e.target.value ? Number(e.target.value) : null })}
                  />
                </div>
              )}
              {compensation.compensationType === 'COMMISSION_BASED' && (
                <div>
                  <Label>Commission Percentage (%)</Label>
                  <Input
                    type="number"
                    step="0.5"
                    value={compensation.commissionPercentage ?? 12}
                    onChange={(e) => setCompensation({ ...compensation, commissionPercentage: Number(e.target.value) })}
                  />
                </div>
              )}
              {['CONVERSION_BASED', 'PERFORMANCE_BASED'].includes(compensation.compensationType) && (
                <div>
                  <Label>Slab Calculation Method (Explicit)</Label>
                  <Select
                    value={compensation.conversionCalculationMethod || 'FINAL_SLAB_RATE_ALL'}
                    onChange={(e) => setCompensation({ ...compensation, conversionCalculationMethod: e.target.value })}
                  >
                    <option value="FINAL_SLAB_RATE_ALL">Final Slab Rate Applied to All Eligible Conversions</option>
                    <option value="PROGRESSIVE_SLAB">Progressive Slab-Wise Calculation</option>
                  </Select>
                </div>
              )}
            </div>

            {['CONVERSION_BASED', 'PERFORMANCE_BASED'].includes(compensation.compensationType) && (
              <div className="rounded-lg border border-emerald-200 bg-emerald-50/50 p-4 space-y-3">
                <div className="flex items-center justify-between">
                  <div className="text-xs font-bold text-emerald-900">Conversion Payment Slabs</div>
                  <Button
                    type="button"
                    size="sm"
                    variant="outline"
                    onClick={() =>
                      setCompensation({
                        ...compensation,
                        slabs: [
                          ...(compensation.slabs || []),
                          { slabOrder: (compensation.slabs?.length || 0) + 1, minUnits: 1, maxUnits: 10, ratePerUnit: 300, label: 'New Slab' },
                        ],
                      })
                    }
                  >
                    <Plus className="h-3.5 w-3.5" /> Add Slab
                  </Button>
                </div>
                {(compensation.slabs || []).map((sl: CompensationSlab, i: number) => (
                  <div key={i} className="grid grid-cols-5 gap-2 items-center">
                    <Input
                      type="number"
                      placeholder="Min"
                      value={sl.minUnits}
                      onChange={(e) => {
                        const next = [...(compensation.slabs || [])];
                        next[i] = { ...sl, minUnits: Number(e.target.value) };
                        setCompensation({ ...compensation, slabs: next });
                      }}
                    />
                    <Input
                      type="number"
                      placeholder="Max (blank = +)"
                      value={sl.maxUnits ?? ''}
                      onChange={(e) => {
                        const next = [...(compensation.slabs || [])];
                        next[i] = { ...sl, maxUnits: e.target.value ? Number(e.target.value) : null };
                        setCompensation({ ...compensation, slabs: next });
                      }}
                    />
                    <Input
                      type="number"
                      placeholder="Rate INR"
                      value={sl.ratePerUnit}
                      onChange={(e) => {
                        const next = [...(compensation.slabs || [])];
                        next[i] = { ...sl, ratePerUnit: Number(e.target.value) };
                        setCompensation({ ...compensation, slabs: next });
                      }}
                    />
                    <Input
                      placeholder="Label"
                      value={sl.label || ''}
                      onChange={(e) => {
                        const next = [...(compensation.slabs || [])];
                        next[i] = { ...sl, label: e.target.value };
                        setCompensation({ ...compensation, slabs: next });
                      }}
                    />
                    <Button
                      type="button"
                      size="sm"
                      variant="ghost"
                      onClick={() => {
                        const next = (compensation.slabs || []).filter((_, idx) => idx !== i);
                        setCompensation({ ...compensation, slabs: next });
                      }}
                    >
                      <Trash2 className="h-4 w-4 text-rose-600" />
                    </Button>
                  </div>
                ))}
              </div>
            )}

            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              <div><Label>Verification Criteria</Label><Textarea className="min-h-[60px]" value={compensation.verificationCriteria || ''} onChange={(e) => setCompensation({ ...compensation, verificationCriteria: e.target.value })} /></div>
              <div><Label>Exclusions (Refunds / Cancellations / Fraud)</Label><Textarea className="min-h-[60px]" value={compensation.exclusions || ''} onChange={(e) => setCompensation({ ...compensation, exclusions: e.target.value })} /></div>
              <div className="md:col-span-2"><Label>Payment Conditions</Label><Textarea className="min-h-[60px]" value={compensation.paymentConditions || ''} onChange={(e) => setCompensation({ ...compensation, paymentConditions: e.target.value })} /></div>
            </div>

            {/* Live Compensation Simulator */}
            <div className="rounded-lg border border-blue-200 bg-blue-50/50 p-4 space-y-2">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="text-xs font-bold text-blue-900 flex items-center gap-1.5">
                  <Calculator className="h-4 w-4" /> Payout Calculation Preview
                </div>
                <div className="flex items-center gap-2">
                  {compensation.compensationType === 'COMMISSION_BASED' && (
                    <Input
                      type="number"
                      className="w-36 h-8 text-xs"
                      value={sampleTeamSales}
                      onChange={(e) => setSampleTeamSales(Number(e.target.value))}
                      placeholder="Sample Sales"
                    />
                  )}
                  {['CONVERSION_BASED', 'PERFORMANCE_BASED'].includes(compensation.compensationType) && (
                    <Input
                      type="number"
                      className="w-28 h-8 text-xs"
                      value={sampleConversions}
                      onChange={(e) => setSampleConversions(Number(e.target.value))}
                      placeholder="Conversions"
                    />
                  )}
                  <Button type="button" size="sm" onClick={runCalcPreview}>Preview Calculation</Button>
                </div>
              </div>
              {calcPreview && (
                <div className="text-xs text-slate-800 pt-1">
                  <div className="font-bold text-blue-900">{calcPreview.summaryText}</div>
                  <div className="mt-1 space-y-0.5">
                    {(calcPreview.breakdown || []).map((b: any, idx: number) => (
                      <div key={idx}>• {b.label}: <strong>{formatCurrency(b.amount)}</strong> ({b.note})</div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          </CardContent>
        </Card>
      )}

      {/* Step 3: Responsibilities */}
      {step === 3 && (
        <Card>
          <CardHeader className="flex flex-row items-center justify-between">
            <CardTitle>Step 6: Role Responsibilities (Editable)</CardTitle>
            <Button
              type="button"
              size="sm"
              onClick={() => setResponsibilities([...responsibilities, { title: 'New Responsibility', description: '' }])}
            >
              <Plus className="h-3.5 w-3.5" /> Add Responsibility
            </Button>
          </CardHeader>
          <CardContent className="space-y-3">
            {responsibilities.map((r, i) => (
              <div key={i} className="rounded-lg border border-slate-200 p-3 space-y-2">
                <div className="flex gap-2">
                  <Input
                    value={r.title}
                    onChange={(e) => {
                      const next = [...responsibilities];
                      next[i] = { ...r, title: e.target.value };
                      setResponsibilities(next);
                    }}
                    placeholder="Responsibility heading"
                  />
                  <Button
                    type="button"
                    size="sm"
                    variant="ghost"
                    onClick={() => setResponsibilities(responsibilities.filter((_, idx) => idx !== i))}
                  >
                    <Trash2 className="h-4 w-4 text-rose-600" />
                  </Button>
                </div>
                <Textarea
                  className="min-h-[60px]"
                  value={r.description}
                  onChange={(e) => {
                    const next = [...responsibilities];
                    next[i] = { ...r, description: e.target.value };
                    setResponsibilities(next);
                  }}
                />
              </div>
            ))}
          </CardContent>
        </Card>
      )}

      {/* Step 4: Sections & Reusable Clauses */}
      {step === 4 && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <Card className="lg:col-span-2">
            <CardHeader className="flex flex-row items-center justify-between">
              <CardTitle>Step 7: Document Sections &amp; Terms</CardTitle>
              <Button
                type="button"
                size="sm"
                onClick={() =>
                  setSections([
                    ...sections,
                    {
                      sectionKey: 'CUSTOM_' + (sections.length + 1),
                      sectionTitle: `${sections.length + 1}. Custom Clause`,
                      content: 'Enter clause details...',
                      sortOrder: sections.length + 1,
                      enabled: true,
                      pageBreakBefore: false,
                    },
                  ])
                }
              >
                <Plus className="h-3.5 w-3.5" /> Add Section
              </Button>
            </CardHeader>
            <CardContent className="space-y-3">
              {sections.map((sec, idx) => (
                <div key={idx} className="rounded-lg border border-slate-200 p-3 space-y-2">
                  <div className="flex flex-wrap items-center gap-2 justify-between">
                    <Input
                      className="max-w-md font-semibold"
                      value={sec.sectionTitle}
                      onChange={(e) => {
                        const next = [...sections];
                        next[idx] = { ...sec, sectionTitle: e.target.value };
                        setSections(next);
                      }}
                    />
                    <div className="flex items-center gap-3 text-xs">
                      <label className="flex items-center gap-1 cursor-pointer">
                        <input
                          type="checkbox"
                          checked={sec.enabled}
                          onChange={(e) => {
                            const next = [...sections];
                            next[idx] = { ...sec, enabled: e.target.checked };
                            setSections(next);
                          }}
                        />
                        Enabled
                      </label>
                      <label className="flex items-center gap-1 cursor-pointer">
                        <input
                          type="checkbox"
                          checked={sec.pageBreakBefore}
                          onChange={(e) => {
                            const next = [...sections];
                            next[idx] = { ...sec, pageBreakBefore: e.target.checked };
                            setSections(next);
                          }}
                        />
                        Page Break
                      </label>
                      <Button
                        type="button"
                        size="sm"
                        variant="ghost"
                        onClick={() => setSections(sections.filter((_, i) => i !== idx))}
                      >
                        <Trash2 className="h-4 w-4 text-rose-600" />
                      </Button>
                    </div>
                  </div>
                  <Textarea
                    className="min-h-[70px] text-xs"
                    value={sec.content}
                    onChange={(e) => {
                      const next = [...sections];
                      next[idx] = { ...sec, content: e.target.value };
                      setSections(next);
                    }}
                  />
                </div>
              ))}
            </CardContent>
          </Card>

          <Card>
            <CardHeader><CardTitle>Reusable Terms Library</CardTitle></CardHeader>
            <CardContent className="space-y-2.5">
              {termsClauses.map((tc: any) => (
                <div key={tc.id} className="rounded-lg border border-slate-200 p-2.5 text-xs space-y-1.5">
                  <div className="font-semibold text-slate-800">{tc.sectionTitle}</div>
                  <p className="text-slate-500 line-clamp-2">{tc.content}</p>
                  <Button
                    type="button"
                    size="sm"
                    variant="outline"
                    onClick={() =>
                      setSections([
                        ...sections,
                        {
                          sectionKey: tc.sectionKey,
                          sectionTitle: `${sections.length + 1}. ${tc.sectionTitle}`,
                          content: tc.content,
                          sortOrder: sections.length + 1,
                          enabled: true,
                          pageBreakBefore: false,
                        },
                      ])
                    }
                  >
                    <Plus className="h-3 w-3" /> Insert Clause
                  </Button>
                </div>
              ))}
            </CardContent>
          </Card>
        </div>
      )}

      {/* Step 5: Live Preview & Editor Controls */}
      {step === 5 && (
        <div className="grid grid-cols-1 xl:grid-cols-4 gap-5">
          <Card className="xl:col-span-1 no-print h-fit">
            <CardHeader><CardTitle>Step 8–9: Preview &amp; Layout Controls</CardTitle></CardHeader>
            <CardContent className="space-y-3 text-xs">
              <div><Label>Document Title</Label><Input value={styling.headerTitle} onChange={(e) => setStyling({ ...styling, headerTitle: e.target.value })} /></div>
              <div><Label>Document Footer</Label><Textarea className="min-h-[60px]" value={styling.footerText} onChange={(e) => setStyling({ ...styling, footerText: e.target.value })} /></div>
              <div><Label>HR Query Contacts (End of Offer)</Label><Textarea className="min-h-[75px]" value={styling.hrContactsText} onChange={(e) => setStyling({ ...styling, hrContactsText: e.target.value })} /></div>
              <div className="grid grid-cols-2 gap-2">
                <div>
                  <Label>Font Size</Label>
                  <Select value={styling.fontSize} onChange={(e) => setStyling({ ...styling, fontSize: e.target.value })}>
                    <option value="12px">12px (Compact)</option>
                    <option value="13px">13px (Standard)</option>
                    <option value="14px">14px (Comfortable)</option>
                  </Select>
                </div>
                <div>
                  <Label>Spacing</Label>
                  <Select value={styling.paragraphSpacing} onChange={(e) => setStyling({ ...styling, paragraphSpacing: e.target.value })}>
                    <option value="8px">Tight</option>
                    <option value="12px">Standard</option>
                    <option value="18px">Relaxed</option>
                  </Select>
                </div>
              </div>
              <div className="space-y-1.5 pt-1">
                <label className="flex items-center gap-2 cursor-pointer">
                  <input type="checkbox" checked={styling.showLogo} onChange={(e) => setStyling({ ...styling, showLogo: e.target.checked })} /> Show Company Logo
                </label>
                <label className="flex items-center gap-2 cursor-pointer">
                  <input type="checkbox" checked={styling.showSignature} onChange={(e) => setStyling({ ...styling, showSignature: e.target.checked })} /> Show Authorized Signature
                </label>
                <label className="flex items-center gap-2 cursor-pointer">
                  <input type="checkbox" checked={styling.showSeal} onChange={(e) => setStyling({ ...styling, showSeal: e.target.checked })} /> Show Company Seal
                </label>
              </div>
              <Button type="button" className="w-full" variant="outline" onClick={refreshPreview}>
                <Eye className="h-3.5 w-3.5" /> Apply &amp; Re-render Preview
              </Button>
              <div className="flex items-center justify-between pt-2 border-t border-slate-100">
                <div className="flex gap-1">
                  <Button type="button" size="sm" variant="outline" onClick={() => setZoom((z) => Math.max(70, z - 10))}><ZoomOut className="h-3.5 w-3.5" /></Button>
                  <span className="px-2 py-1 font-semibold">{zoom}%</span>
                  <Button type="button" size="sm" variant="outline" onClick={() => setZoom((z) => Math.min(130, z + 10))}><ZoomIn className="h-3.5 w-3.5" /></Button>
                </div>
                <Button type="button" size="sm" variant="outline" onClick={() => window.print()}><Printer className="h-3.5 w-3.5" /> Print</Button>
              </div>
            </CardContent>
          </Card>

          <div className="xl:col-span-3 flex justify-center bg-slate-200/70 rounded-xl p-6 overflow-auto border border-slate-300">
            <div
              className="bg-white shadow-lg border border-slate-200 w-full max-w-[820px] min-h-[1060px] p-10 print-only-doc origin-top transition-transform"
              style={{ transform: `scale(${zoom / 100})` }}
            >
              {previewHtml ? (
                <div dangerouslySetInnerHTML={{ __html: previewHtml }} />
              ) : (
                <div className="flex flex-col items-center justify-center h-96 text-slate-400 text-sm gap-3">
                  <FileText className="h-10 w-10" />
                  <span>Select a candidate and click "Refresh Preview" to render the live offer letter.</span>
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Step Footer Navigation */}
      <div className="flex justify-between pt-2 no-print">
        <Button variant="outline" disabled={step === 0} onClick={() => setStep((s) => s - 1)}>
          <ChevronLeft className="h-4 w-4" /> Previous
        </Button>
        {step < STEPS.length - 1 && (
          <Button
            onClick={() => {
              if (step === 1 && !ensureCandidateEmploymentValid()) return;
              const next = step + 1;
              setStep(next);
              if (next === 5 && candidateId) refreshPreview();
            }}
          >
            Next <ChevronRight className="h-4 w-4" />
          </Button>
        )}
      </div>
    </div>
  );
}
