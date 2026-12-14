import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Building2, Plus, Users, FilePlus2, Briefcase, CheckCircle2 } from 'lucide-react';
import { dashboardApi, departmentApi, templateApi, compensationApi } from '@/api/hrApi';
import { getErrorMessage } from '@/api/client';
import { useAuth } from '@/context/AuthContext';
import { getDepartmentTheme } from '@/lib/utils';
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Input, Label, Select } from '@/components/ui/input';
import { Modal } from '@/components/ui/modal';
import type { Department } from '@/types';

export function DepartmentsPage() {
  const { hasPermission } = useAuth();
  const qc = useQueryClient();
  const [selectedDeptCode, setSelectedDeptCode] = useState<string>('TECHNICAL');
  const [desModalOpen, setDesModalOpen] = useState(false);
  const [newDesName, setNewDesName] = useState('');
  const [newDesEmpType, setNewDesEmpType] = useState('Full-Time');

  const { data: departments = [] } = useQuery({
    queryKey: ['departments'],
    queryFn: async () => (await departmentApi.list()).data.data,
  });

  const activeDept: Department | undefined =
    departments.find((d) => d.code === selectedDeptCode) || departments[0];

  const { data: deptStats = [] } = useQuery({
    queryKey: ['dashboard-dept-stats'],
    queryFn: async () => (await dashboardApi.departmentStats()).data.data,
  });

  const { data: designations = [] } = useQuery({
    queryKey: ['designations', activeDept?.id],
    enabled: !!activeDept?.id,
    queryFn: async () => (await departmentApi.listDesignations(activeDept!.id)).data.data,
  });

  const { data: templates = [] } = useQuery({
    queryKey: ['templates', activeDept?.id],
    enabled: !!activeDept?.id,
    queryFn: async () => (await templateApi.list(activeDept!.id)).data.data,
  });

  const { data: compStructures = [] } = useQuery({
    queryKey: ['compensation', activeDept?.id],
    enabled: !!activeDept?.id,
    queryFn: async () => (await compensationApi.list(activeDept!.id)).data.data,
  });

  const createDesMut = useMutation({
    mutationFn: () =>
      departmentApi.createDesignation({
        departmentId: activeDept!.id,
        name: newDesName,
        defaultEmploymentType: newDesEmpType,
        custom: true,
      }),
    onSuccess: () => {
      toast.success('Designation added');
      setNewDesName('');
      setDesModalOpen(false);
      qc.invalidateQueries({ queryKey: ['designations', activeDept?.id] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const theme = getDepartmentTheme(activeDept?.code);
  const stats = deptStats.find((s: any) => s.code === activeDept?.code) || {};

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Department Workspaces</h2>
          <p className="text-xs text-slate-500">
            Dedicated HR workspaces for Technical (Blue), Freelance HR (Purple), and Telecaller / Non-Technical (Green)
          </p>
        </div>
      </div>

      {/* Department Switcher Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {departments.map((d) => {
          const t = getDepartmentTheme(d.code);
          const st = deptStats.find((x: any) => x.code === d.code) || {};
          const selected = activeDept?.id === d.id;
          return (
            <button
              key={d.id}
              type="button"
              onClick={() => setSelectedDeptCode(d.code)}
              className={`text-left rounded-xl border bg-white p-4 transition-all border-l-4 ${t.border} ${
                selected ? 'ring-2 ring-blue-900 shadow-md' : 'border-slate-200 hover:shadow-sm'
              }`}
            >
              <div className="flex items-center justify-between">
                <Badge className={t.badge}>{t.label}</Badge>
                {selected && <CheckCircle2 className="h-4 w-4 text-blue-900" />}
              </div>
              <div className="mt-2 font-bold text-slate-900">{d.name}</div>
              <div className="text-xs text-slate-500 mt-1 line-clamp-2">{d.description}</div>
              <div className="mt-3 flex gap-4 text-xs font-semibold text-slate-700">
                <span>Candidates: {st.candidates ?? 0}</span>
                <span>Offers: {st.offers ?? 0}</span>
                <span>Employees: {st.employees ?? 0}</span>
              </div>
            </button>
          );
        })}
      </div>

      {activeDept && (
        <div className="space-y-6">
          {/* Active Workspace Banner */}
          <div className={`rounded-xl p-6 text-white shadow-sm ${theme.headerBg}`}>
            <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
              <div>
                <div className="flex items-center gap-2">
                  <Building2 className="h-5 w-5" />
                  <h3 className="text-lg font-bold">{activeDept.name} Workspace</h3>
                </div>
                <p className="text-xs text-white/85 mt-1">{activeDept.description}</p>
                <div className="mt-3 flex flex-wrap gap-4 text-xs text-white/90">
                  <span>Work Mode: <strong>{activeDept.defaultWorkMode}</strong></span>
                  <span>Working Days: <strong>{activeDept.defaultWorkingDays}</strong></span>
                  <span>Working Hours: <strong>{activeDept.defaultWorkingHours}</strong></span>
                  <span>Notice Period: <strong>{activeDept.defaultNoticePeriodDays} days</strong></span>
                </div>
              </div>
              <div className="flex flex-wrap gap-2">
                <Link to={`/candidates?departmentId=${activeDept.id}`}>
                  <Button size="sm" variant="outline" className="bg-white text-slate-900 border-0">
                    <Users className="h-3.5 w-3.5" /> Candidates ({stats.candidates ?? 0})
                  </Button>
                </Link>
                <Link to={`/offers/new?departmentId=${activeDept.id}`}>
                  <Button size="sm" variant="outline" className="bg-white text-slate-900 border-0">
                    <FilePlus2 className="h-3.5 w-3.5" /> New {theme.label} Offer
                  </Button>
                </Link>
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            {/* Designations */}
            <Card className="lg:col-span-2">
              <CardHeader className="flex flex-row items-center justify-between">
                <div>
                  <CardTitle className="flex items-center gap-2"><Briefcase className="h-4 w-4" /> Supported Designations</CardTitle>
                  <CardDescription>Configurable roles for {activeDept.name}</CardDescription>
                </div>
                {hasPermission('CANDIDATE_MANAGE') && (
                  <Button size="sm" onClick={() => setDesModalOpen(true)}>
                    <Plus className="h-3.5 w-3.5" /> Add Custom Designation
                  </Button>
                )}
              </CardHeader>
              <CardContent>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                  {designations.map((des) => (
                    <div key={des.id} className="flex items-center justify-between rounded-lg border border-slate-200 px-3 py-2">
                      <div>
                        <div className="text-sm font-medium text-slate-900">{des.name}</div>
                        <div className="text-[11px] text-slate-500">Default: {des.defaultEmploymentType || 'Configurable'}</div>
                      </div>
                      {des.custom && <Badge className="bg-slate-100 text-slate-700">Custom</Badge>}
                    </div>
                  ))}
                </div>
              </CardContent>
            </Card>

            {/* Templates & Compensation */}
            <div className="space-y-6">
              <Card>
                <CardHeader>
                  <CardTitle>Offer Letter Templates</CardTitle>
                </CardHeader>
                <CardContent className="space-y-2.5">
                  {templates.map((t) => (
                    <div key={t.id} className="rounded-lg border border-slate-200 p-3">
                      <div className="flex items-center justify-between">
                        <span className="text-sm font-semibold text-slate-900">{t.name}</span>
                        <Badge className={theme.badge}>v{t.currentVersion}</Badge>
                      </div>
                      <div className="text-xs text-slate-500 mt-1">{t.sections.length} sections • {t.employmentType || 'All Types'}</div>
                    </div>
                  ))}
                  <Link to="/templates" className="block text-xs font-medium text-blue-700 hover:underline pt-1">
                    Manage Templates &amp; Responsibilities →
                  </Link>
                </CardContent>
              </Card>

              <Card>
                <CardHeader>
                  <CardTitle>Compensation Configurations</CardTitle>
                </CardHeader>
                <CardContent className="space-y-2.5">
                  {compStructures.map((c) => (
                    <div key={c.id} className="rounded-lg border border-slate-200 p-3">
                      <div className="text-sm font-semibold text-slate-900">{c.name}</div>
                      <div className="text-xs text-slate-500 mt-0.5">
                        Model: {c.compensationType.replace('_', ' ')}
                        {c.commissionPercentage ? ` • ${c.commissionPercentage}%` : ''}
                        {c.slabs?.length ? ` • ${c.slabs.length} slabs` : ''}
                      </div>
                    </div>
                  ))}
                  <Link to="/compensation" className="block text-xs font-medium text-blue-700 hover:underline pt-1">
                    Configure Compensation &amp; Slabs →
                  </Link>
                </CardContent>
              </Card>
            </div>
          </div>
        </div>
      )}

      <Modal open={desModalOpen} onClose={() => setDesModalOpen(false)} title="Add Custom Designation">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            createDesMut.mutate();
          }}
          className="space-y-4"
        >
          <div className="space-y-1.5">
            <Label>Designation Name</Label>
            <Input required value={newDesName} onChange={(e) => setNewDesName(e.target.value)} placeholder="e.g. Cloud DevOps Engineer" />
          </div>
          <div className="space-y-1.5">
            <Label>Default Employment Type</Label>
            <Select value={newDesEmpType} onChange={(e) => setNewDesEmpType(e.target.value)}>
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
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setDesModalOpen(false)}>Cancel</Button>
            <Button type="submit" disabled={createDesMut.isPending}>Save Designation</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
