import React, { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import {
  Search,
  UserPlus,
  Eye,
  Archive,
  RotateCcw,
  FilePlus2,
  AlertTriangle,
} from 'lucide-react';
import { candidateApi, departmentApi } from '@/api/hrApi';
import { getErrorMessage } from '@/api/client';
import { useAuth } from '@/context/AuthContext';
import { formatDate, getDepartmentTheme, getStatusBadgeClass } from '@/lib/utils';
import { Card, CardContent } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input, Label, Select, Textarea } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Modal } from '@/components/ui/modal';
import type { Candidate } from '@/types';

const CANDIDATE_STATUSES = [
  'REGISTERED',
  'SCREENING',
  'INTERVIEW_SCHEDULED',
  'INTERVIEWED',
  'SELECTED',
  'REJECTED',
  'OFFER_DRAFTED',
  'PENDING_APPROVAL',
  'OFFER_ISSUED',
  'OFFER_ACCEPTED',
  'OFFER_DECLINED',
  'ONBOARDED',
];

const EMPTY_FORM = {
  fullName: '',
  email: '',
  phone: '',
  address: '',
  dateOfBirth: '',
  departmentId: 0,
  designationId: '',
  customDesignation: '',
  qualification: '',
  collegeUniversity: '',
  graduationYear: '',
  experienceYears: '0',
  employmentPreference: 'Full-Time',
  workMode: 'Hybrid',
  availability: '',
  availableJoiningDate: '',
  candidateSource: '',
  status: 'REGISTERED',
  interviewFeedback: '',
  additionalNotes: '',
  departmentProfile: {} as Record<string, string>,
};

export function CandidatesPage() {
  const { hasPermission } = useAuth();
  const [searchParams] = useSearchParams();
  const qc = useQueryClient();

  const [search, setSearch] = useState('');
  const [departmentId, setDepartmentId] = useState(searchParams.get('departmentId') || '');
  const [statusFilter, setStatusFilter] = useState('');
  const [archived, setArchived] = useState(false);
  const [page, setPage] = useState(0);

  const [modalOpen, setModalOpen] = useState(searchParams.get('action') === 'new');
  const [editingId, setEditingId] = useState<number | null>(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [dupWarning, setDupWarning] = useState<{ duplicate: boolean; emailExists: boolean; phoneExists: boolean } | null>(null);

  const { data: departments = [] } = useQuery({
    queryKey: ['departments'],
    queryFn: async () => (await departmentApi.list()).data.data,
  });

  const activeDeptId = form.departmentId || departments[0]?.id || 0;
  const activeDept = departments.find((d) => d.id === activeDeptId);

  const { data: designations = [] } = useQuery({
    queryKey: ['designations', activeDeptId],
    enabled: !!activeDeptId,
    queryFn: async () => (await departmentApi.listDesignations(activeDeptId)).data.data,
  });

  const { data: candidatesPage, isLoading, isError, error } = useQuery({
    queryKey: ['candidates', { archived, departmentId, statusFilter, search, page }],
    queryFn: async () =>
      (
        await candidateApi.list({
          archived,
          departmentId: departmentId || undefined,
          status: statusFilter || undefined,
          search: search || undefined,
          page,
          size: 15,
        })
      ).data.data,
  });

  const checkDup = async (email: string, phone: string) => {
    if (!email && !phone) return;
    try {
      const res = await candidateApi.checkDuplicate(email, phone, editingId || undefined);
      setDupWarning(res.data.data);
    } catch {
      // ignore
    }
  };

  const saveMut = useMutation({
    mutationFn: async () => {
      const payload = {
        ...form,
        departmentId: activeDeptId,
        designationId: form.designationId ? Number(form.designationId) : null,
        graduationYear: form.graduationYear ? Number(form.graduationYear) : null,
        experienceYears: form.experienceYears ? Number(form.experienceYears) : 0,
        dateOfBirth: form.dateOfBirth || null,
        availableJoiningDate: form.availableJoiningDate || null,
      };
      return editingId ? candidateApi.update(editingId, payload) : candidateApi.create(payload);
    },
    onSuccess: () => {
      toast.success(editingId ? 'Candidate updated' : 'Candidate registered');
      setModalOpen(false);
      setEditingId(null);
      setForm(EMPTY_FORM);
      setDupWarning(null);
      qc.invalidateQueries({ queryKey: ['candidates'] });
      qc.invalidateQueries({ queryKey: ['dashboard-summary'] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const archiveMut = useMutation({
    mutationFn: ({ id, arch }: { id: number; arch: boolean }) => candidateApi.archive(id, arch),
    onSuccess: () => {
      toast.success('Candidate archive status updated');
      qc.invalidateQueries({ queryKey: ['candidates'] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const openNew = () => {
    setEditingId(null);
    setForm({ ...EMPTY_FORM, departmentId: departments[0]?.id || 1 });
    setDupWarning(null);
    setModalOpen(true);
  };

  const openEdit = (c: Candidate) => {
    setEditingId(c.id);
    setForm({
      fullName: c.fullName,
      email: c.email,
      phone: c.phone,
      address: c.address || '',
      dateOfBirth: c.dateOfBirth || '',
      departmentId: c.departmentId,
      designationId: c.designationId ? String(c.designationId) : '',
      customDesignation: c.customDesignation || '',
      qualification: c.qualification || '',
      collegeUniversity: c.collegeUniversity || '',
      graduationYear: c.graduationYear ? String(c.graduationYear) : '',
      experienceYears: c.experienceYears != null ? String(c.experienceYears) : '0',
      employmentPreference: c.employmentPreference || 'Full-Time',
      workMode: c.workMode || 'Hybrid',
      availability: c.availability || '',
      availableJoiningDate: c.availableJoiningDate || '',
      candidateSource: c.candidateSource || '',
      status: c.status,
      interviewFeedback: c.interviewFeedback || '',
      additionalNotes: c.additionalNotes || '',
      departmentProfile: (c.departmentProfile as Record<string, string>) || {},
    });
    setDupWarning(null);
    setModalOpen(true);
  };

  const setProfileField = (k: string, v: string) => {
    setForm((prev) => ({ ...prev, departmentProfile: { ...prev.departmentProfile, [k]: v } }));
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Candidate Management</h2>
          <p className="text-xs text-slate-500">
            Register candidates, track interviews, upload documents, and prevent duplicate records
          </p>
        </div>
        {hasPermission('CANDIDATE_MANAGE') && (
          <Button onClick={openNew}>
            <UserPlus className="h-4 w-4" /> Register Candidate
          </Button>
        )}
      </div>

      {/* Filters */}
      <Card>
        <CardContent className="p-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
            <div className="relative lg:col-span-2">
              <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
              <Input
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(0);
                }}
                placeholder="Search by name, email, phone, or NEX ID..."
                className="pl-9"
              />
            </div>
            <Select
              value={departmentId}
              onChange={(e) => {
                setDepartmentId(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All Departments</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>{d.name}</option>
              ))}
            </Select>
            <Select
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All Statuses</option>
              {CANDIDATE_STATUSES.map((st) => (
                <option key={st} value={st}>{st}</option>
              ))}
            </Select>
            <Button
              variant={archived ? 'default' : 'outline'}
              onClick={() => {
                setArchived((a) => !a);
                setPage(0);
              }}
            >
              {archived ? 'Viewing Archived' : 'Show Archived'}
            </Button>
          </div>
        </CardContent>
      </Card>

      {/* Table */}
      <Card>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50 text-left text-xs font-semibold text-slate-600">
                <th className="px-4 py-3">Candidate</th>
                <th className="px-4 py-3">Department</th>
                <th className="px-4 py-3">Designation</th>
                <th className="px-4 py-3">Contact</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Registered</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {isLoading && (
                <tr><td colSpan={7} className="p-8 text-center text-xs text-slate-400">Loading candidates...</td></tr>
              )}
              {!isLoading && isError && (
                <tr><td colSpan={7} className="p-8 text-center text-xs text-red-600">{getErrorMessage(error)}</td></tr>
              )}
              {!isLoading && !isError && (candidatesPage?.content || []).length === 0 && (
                <tr><td colSpan={7} className="p-8 text-center text-xs text-slate-400">No candidates found matching filters.</td></tr>
              )}
              {(candidatesPage?.content || []).map((c) => {
                const theme = getDepartmentTheme(c.departmentCode);
                return (
                  <tr key={c.id} className="hover:bg-slate-50/80">
                    <td className="px-4 py-3">
                      <Link to={`/candidates/${c.id}`} className="font-semibold text-slate-900 hover:text-blue-700">
                        {c.fullName}
                      </Link>
                      <div className="text-xs text-slate-500">{c.candidateCode}</div>
                    </td>
                    <td className="px-4 py-3">
                      <Badge className={theme.badge}>{theme.label}</Badge>
                    </td>
                    <td className="px-4 py-3 text-xs text-slate-700">
                      <div className="font-medium">{c.effectiveDesignation || '—'}</div>
                      <div className="text-slate-400">{c.employmentPreference || ''}</div>
                    </td>
                    <td className="px-4 py-3 text-xs text-slate-600">
                      <div>{c.email}</div>
                      <div>{c.phone}</div>
                    </td>
                    <td className="px-4 py-3">
                      <Badge className={getStatusBadgeClass(c.status)}>{c.status}</Badge>
                    </td>
                    <td className="px-4 py-3 text-xs text-slate-500">{formatDate(c.registrationDate)}</td>
                    <td className="px-4 py-3 text-right">
                      <div className="flex justify-end gap-1.5">
                        <Link to={`/candidates/${c.id}`}>
                          <Button size="sm" variant="outline" title="View Profile"><Eye className="h-3.5 w-3.5" /></Button>
                        </Link>
                        {hasPermission('OFFER_DRAFT') && !c.archived && (
                          <Link to={`/offers/new?candidateId=${c.id}&departmentId=${c.departmentId}`}>
                            <Button size="sm" variant="outline" title="Generate Offer"><FilePlus2 className="h-3.5 w-3.5 text-blue-700" /></Button>
                          </Link>
                        )}
                        {hasPermission('CANDIDATE_MANAGE') && (
                          <>
                            <Button size="sm" variant="outline" onClick={() => openEdit(c)}>Edit</Button>
                            <Button
                              size="sm"
                              variant="ghost"
                              onClick={() => archiveMut.mutate({ id: c.id, arch: !c.archived })}
                              title={c.archived ? 'Restore' : 'Archive'}
                            >
                              {c.archived ? <RotateCcw className="h-3.5 w-3.5" /> : <Archive className="h-3.5 w-3.5 text-slate-500" />}
                            </Button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
        {candidatesPage && candidatesPage.totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-slate-100 px-4 py-3 text-xs text-slate-600">
            <span>Page {candidatesPage.page + 1} of {candidatesPage.totalPages} ({candidatesPage.totalElements} total)</span>
            <div className="flex gap-2">
              <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>Prev</Button>
              <Button size="sm" variant="outline" disabled={candidatesPage.last} onClick={() => setPage((p) => p + 1)}>Next</Button>
            </div>
          </div>
        )}
      </Card>

      {/* Register / Edit Modal */}
      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editingId ? 'Edit Candidate' : 'Register New Candidate'}
        description="Department-specific fields adapt automatically based on selected department"
        maxWidthClass="max-w-3xl"
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            saveMut.mutate();
          }}
          className="space-y-4"
        >
          {dupWarning?.duplicate && (
            <div className="flex items-center gap-2 rounded-lg border border-amber-300 bg-amber-50 p-3 text-xs text-amber-900">
              <AlertTriangle className="h-4 w-4 shrink-0 text-amber-600" />
              <span>
                Duplicate warning: {dupWarning.emailExists ? 'Email already registered. ' : ''}
                {dupWarning.phoneExists ? 'Phone number already registered.' : ''}
              </span>
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <Label>Full Name *</Label>
              <Input required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            </div>
            <div>
              <Label>Email *</Label>
              <Input
                type="email"
                required
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
                onBlur={() => checkDup(form.email, form.phone)}
              />
            </div>
            <div>
              <Label>Phone *</Label>
              <Input
                required
                value={form.phone}
                onChange={(e) => setForm({ ...form, phone: e.target.value })}
                onBlur={() => checkDup(form.email, form.phone)}
              />
            </div>
            <div>
              <Label>Department *</Label>
              <Select
                value={activeDeptId}
                onChange={(e) => setForm({ ...form, departmentId: Number(e.target.value), designationId: '' })}
              >
                {departments.map((d) => (
                  <option key={d.id} value={d.id}>{d.name}</option>
                ))}
              </Select>
            </div>
            <div>
              <Label>Designation</Label>
              <Select value={form.designationId} onChange={(e) => setForm({ ...form, designationId: e.target.value })}>
                <option value="">Select Designation</option>
                {designations.map((des) => (
                  <option key={des.id} value={des.id}>{des.name}</option>
                ))}
              </Select>
            </div>
            <div>
              <Label>Custom Designation (if applicable)</Label>
              <Input value={form.customDesignation} onChange={(e) => setForm({ ...form, customDesignation: e.target.value })} />
            </div>
            <div>
              <Label>Employment Preference</Label>
              <Select value={form.employmentPreference} onChange={(e) => setForm({ ...form, employmentPreference: e.target.value })}>
                <option value="Full-Time">Full-Time</option>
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
              <Label>Work Mode</Label>
              <Select value={form.workMode} onChange={(e) => setForm({ ...form, workMode: e.target.value })}>
                <option value="Work From Home">Work From Home</option>
                <option value="Hybrid">Hybrid</option>
                <option value="Work From Office">Work From Office</option>
              </Select>
            </div>
            <div>
              <Label>Qualification</Label>
              <Input value={form.qualification} onChange={(e) => setForm({ ...form, qualification: e.target.value })} />
            </div>
            <div>
              <Label>Experience (Years)</Label>
              <Input type="number" step="0.5" min="0" value={form.experienceYears} onChange={(e) => setForm({ ...form, experienceYears: e.target.value })} />
            </div>
            <div>
              <Label>Status</Label>
              <Select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
                {CANDIDATE_STATUSES.map((st) => (
                  <option key={st} value={st}>{st}</option>
                ))}
              </Select>
            </div>
            <div>
              <Label>Available Joining Date</Label>
              <Input type="date" value={form.availableJoiningDate} onChange={(e) => setForm({ ...form, availableJoiningDate: e.target.value })} />
            </div>
          </div>

          <div>
            <Label>Residential Address</Label>
            <Input value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} />
          </div>

          {/* Department-Specific Fields */}
          {activeDept?.code === 'TECHNICAL' && (
            <div className="rounded-lg border border-blue-200 bg-blue-50/50 p-3 space-y-3">
              <div className="text-xs font-bold text-blue-900">Technical Candidate Details</div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div><Label>College / University</Label><Input value={form.collegeUniversity} onChange={(e) => setForm({ ...form, collegeUniversity: e.target.value })} /></div>
                <div><Label>Graduation Year</Label><Input type="number" value={form.graduationYear} onChange={(e) => setForm({ ...form, graduationYear: e.target.value })} /></div>
                <div><Label>Programming Languages</Label><Input value={form.departmentProfile.programmingLanguages || ''} onChange={(e) => setProfileField('programmingLanguages', e.target.value)} placeholder="Java, Python, TypeScript" /></div>
                <div><Label>Frameworks</Label><Input value={form.departmentProfile.frameworks || ''} onChange={(e) => setProfileField('frameworks', e.target.value)} placeholder="Spring Boot, React, FastAPI" /></div>
                <div><Label>Database Knowledge</Label><Input value={form.departmentProfile.databaseKnowledge || ''} onChange={(e) => setProfileField('databaseKnowledge', e.target.value)} placeholder="PostgreSQL, MongoDB" /></div>
                <div><Label>GitHub / Portfolio URL</Label><Input value={form.departmentProfile.githubUrl || ''} onChange={(e) => setProfileField('githubUrl', e.target.value)} /></div>
              </div>
            </div>
          )}

          {activeDept?.code === 'FREELANCE_HR' && (
            <div className="rounded-lg border border-purple-200 bg-purple-50/50 p-3 space-y-3">
              <div className="text-xs font-bold text-purple-900">Freelance HR Candidate Details</div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div><Label>HR &amp; Recruitment Experience</Label><Input value={form.departmentProfile.recruitmentExperience || ''} onChange={(e) => setProfileField('recruitmentExperience', e.target.value)} /></div>
                <div><Label>Candidate Sourcing Experience</Label><Input value={form.departmentProfile.sourcingExperience || ''} onChange={(e) => setProfileField('sourcingExperience', e.target.value)} /></div>
                <div><Label>Team Management Experience</Label><Input value={form.departmentProfile.teamManagementExperience || ''} onChange={(e) => setProfileField('teamManagementExperience', e.target.value)} /></div>
                <div><Label>Expected Commission / Targets</Label><Input value={form.departmentProfile.expectedCommission || ''} onChange={(e) => setProfileField('expectedCommission', e.target.value)} placeholder="12% / 10 team members" /></div>
              </div>
            </div>
          )}

          {activeDept?.code === 'TELECALLER' && (
            <div className="rounded-lg border border-emerald-200 bg-emerald-50/50 p-3 space-y-3">
              <div className="text-xs font-bold text-emerald-900">Telecaller / Non-Technical Candidate Details</div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div><Label>Languages Known</Label><Input value={form.departmentProfile.languagesKnown || ''} onChange={(e) => setProfileField('languagesKnown', e.target.value)} placeholder="English, Hindi, Kannada" /></div>
                <div><Label>Calling &amp; Sales Experience</Label><Input value={form.departmentProfile.callingExperience || ''} onChange={(e) => setProfileField('callingExperience', e.target.value)} /></div>
                <div><Label>Lead Generation / CRM Experience</Label><Input value={form.departmentProfile.leadGenerationExperience || ''} onChange={(e) => setProfileField('leadGenerationExperience', e.target.value)} /></div>
                <div><Label>Available Working Hours</Label><Input value={form.departmentProfile.availableWorkingHours || ''} onChange={(e) => setProfileField('availableWorkingHours', e.target.value)} placeholder="5:00 PM - 9:00 PM" /></div>
              </div>
            </div>
          )}

          <div>
            <Label>Interview Feedback / Notes</Label>
            <Textarea value={form.interviewFeedback} onChange={(e) => setForm({ ...form, interviewFeedback: e.target.value })} />
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit" disabled={saveMut.isPending}>
              {saveMut.isPending ? 'Saving...' : editingId ? 'Update Candidate' : 'Register Candidate'}
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
