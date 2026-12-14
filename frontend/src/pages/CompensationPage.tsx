import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Calculator, Plus } from 'lucide-react';
import { compensationApi, departmentApi } from '@/api/hrApi';
import { getErrorMessage } from '@/api/client';
import { useAuth } from '@/context/AuthContext';
import { formatCurrency, getDepartmentTheme } from '@/lib/utils';
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Input, Label, Select, Textarea } from '@/components/ui/input';
import { Modal } from '@/components/ui/modal';

export function CompensationPage() {
  const { hasPermission } = useAuth();
  const qc = useQueryClient();
  const [selectedId, setSelectedId] = useState<number | ''>('');
  const [conversions, setConversions] = useState(15);
  const [teamSales, setTeamSales] = useState(100000);
  const [methodOverride, setMethodOverride] = useState('FINAL_SLAB_RATE_ALL');
  const [calcResult, setCalcResult] = useState<any>(null);

  const [createOpen, setCreateOpen] = useState(false);
  const [form, setForm] = useState({
    name: '',
    departmentId: 1,
    compensationType: 'ANNUAL_CTC',
    monthlySalary: '',
    annualCtc: '',
    monthlyStipend: '',
    commissionPercentage: '',
    conversionCalculationMethod: 'FINAL_SLAB_RATE_ALL',
    paymentConditions: '',
  });

  const { data: departments = [] } = useQuery({
    queryKey: ['departments'],
    queryFn: async () => (await departmentApi.list()).data.data,
  });

  const { data: structures = [] } = useQuery({
    queryKey: ['compensation'],
    queryFn: async () => (await compensationApi.list()).data.data,
  });

  const simulate = async () => {
    const chosen = structures.find((s) => s.id === Number(selectedId)) || structures[0];
    if (!chosen) return;
    try {
      const res = await compensationApi.calculate({
        structureId: chosen.id,
        eligibleTeamSales: teamSales,
        verifiedConversions: conversions,
        conversionCalculationMethod: methodOverride,
      });
      setCalcResult(res.data.data);
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  const createMut = useMutation({
    mutationFn: () =>
      compensationApi.create({
        ...form,
        monthlySalary: form.monthlySalary ? Number(form.monthlySalary) : null,
        annualCtc: form.annualCtc ? Number(form.annualCtc) : null,
        monthlyStipend: form.monthlyStipend ? Number(form.monthlyStipend) : null,
        commissionPercentage: form.commissionPercentage ? Number(form.commissionPercentage) : null,
      }),
    onSuccess: () => {
      toast.success('Compensation structure created');
      setCreateOpen(false);
      qc.invalidateQueries({ queryKey: ['compensation'] });
    },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Dynamic Compensation Configuration</h2>
          <p className="text-xs text-slate-500">
            Configure CTC, stipends, Freelance HR commission rates, and Telecaller conversion slabs
          </p>
        </div>
        {hasPermission('COMPENSATION_MANAGE') && (
          <Button onClick={() => setCreateOpen(true)}><Plus className="h-4 w-4" /> New Compensation Model</Button>
        )}
      </div>

      {/* Live Calculator */}
      <Card className="border-blue-200 bg-blue-50/40">
        <CardHeader>
          <CardTitle className="flex items-center gap-2"><Calculator className="h-4 w-4 text-blue-800" /> Compensation Payout Simulator</CardTitle>
          <CardDescription>Verify Freelance HR commission and Telecaller slab calculations before issuing offers</CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 items-end">
            <div>
              <Label>Structure</Label>
              <Select value={selectedId || structures[0]?.id || ''} onChange={(e) => setSelectedId(Number(e.target.value))}>
                {structures.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
              </Select>
            </div>
            <div>
              <Label>Verified Conversions (Telecaller)</Label>
              <Input type="number" value={conversions} onChange={(e) => setConversions(Number(e.target.value))} />
            </div>
            <div>
              <Label>Eligible Team Sales INR (HR)</Label>
              <Input type="number" value={teamSales} onChange={(e) => setTeamSales(Number(e.target.value))} />
            </div>
            <div>
              <Label>Slab Calculation Method</Label>
              <Select value={methodOverride} onChange={(e) => setMethodOverride(e.target.value)}>
                <option value="FINAL_SLAB_RATE_ALL">Final Slab Rate (All Units)</option>
                <option value="PROGRESSIVE_SLAB">Progressive Slab-Wise</option>
              </Select>
            </div>
          </div>
          <Button onClick={simulate}>Calculate Payout</Button>
          {calcResult && (
            <div className="rounded-lg bg-white border border-blue-200 p-4 text-xs space-y-1.5">
              <div className="text-sm font-bold text-blue-900">{calcResult.summaryText}</div>
              {(calcResult.breakdown || []).map((b: any, i: number) => (
                <div key={i}>• {b.label}: <strong>{formatCurrency(b.amount)}</strong> — {b.note}</div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      {/* Structures List */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {structures.map((s) => {
          const theme = getDepartmentTheme(s.department.code);
          return (
            <Card key={s.id} className={`border-l-4 ${theme.border}`}>
              <CardHeader>
                <div className="flex items-center justify-between">
                  <Badge className={theme.badge}>{theme.label}</Badge>
                  <Badge className="bg-slate-100 text-slate-700">{s.compensationType}</Badge>
                </div>
                <CardTitle className="mt-2">{s.name}</CardTitle>
                <CardDescription>Frequency: {s.paymentFrequency}</CardDescription>
              </CardHeader>
              <CardContent className="space-y-2 text-xs">
                {s.monthlySalary != null && <div>Monthly Salary: <strong>{formatCurrency(s.monthlySalary, s.currency)}</strong></div>}
                {s.annualCtc != null && <div>Annual CTC: <strong>{formatCurrency(s.annualCtc, s.currency)}</strong></div>}
                {s.monthlyStipend != null && <div>Monthly Stipend: <strong>{formatCurrency(s.monthlyStipend, s.currency)}</strong></div>}
                {s.commissionPercentage != null && <div>Commission Rate: <strong>{s.commissionPercentage}%</strong> on eligible verified team sales</div>}
                {s.conversionCalculationMethod && <div>Method: <strong>{s.conversionCalculationMethod}</strong></div>}
                {s.slabs && s.slabs.length > 0 && (
                  <div className="pt-2">
                    <div className="font-semibold text-slate-700 mb-1">Configured Slabs:</div>
                    <div className="grid grid-cols-2 gap-1">
                      {s.slabs.map((sl, i) => (
                        <div key={i} className="rounded bg-slate-50 border border-slate-200 px-2 py-1 flex justify-between">
                          <span>{sl.minUnits}–{sl.maxUnits ?? '+'}</span>
                          <strong>{formatCurrency(sl.ratePerUnit, s.currency)}</strong>
                        </div>
                      ))}
                    </div>
                  </div>
                )}
                {s.exclusions && <div className="text-slate-500 pt-1"><strong>Exclusions:</strong> {s.exclusions}</div>}
              </CardContent>
            </Card>
          );
        })}
      </div>

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Create Compensation Structure">
        <form onSubmit={(e) => { e.preventDefault(); createMut.mutate(); }} className="space-y-3">
          <div><Label>Structure Name</Label><Input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <Label>Department</Label>
              <Select value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: Number(e.target.value) })}>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </Select>
            </div>
            <div>
              <Label>Model Type</Label>
              <Select value={form.compensationType} onChange={(e) => setForm({ ...form, compensationType: e.target.value })}>
                <option value="ANNUAL_CTC">ANNUAL_CTC</option>
                <option value="FIXED_MONTHLY">FIXED_MONTHLY</option>
                <option value="MONTHLY_STIPEND">MONTHLY_STIPEND</option>
                <option value="COMMISSION_BASED">COMMISSION_BASED</option>
                <option value="CONVERSION_BASED">CONVERSION_BASED</option>
                <option value="FIXED_PLUS_INCENTIVES">FIXED_PLUS_INCENTIVES</option>
              </Select>
            </div>
            <div><Label>Monthly Salary</Label><Input type="number" value={form.monthlySalary} onChange={(e) => setForm({ ...form, monthlySalary: e.target.value })} /></div>
            <div><Label>Annual CTC</Label><Input type="number" value={form.annualCtc} onChange={(e) => setForm({ ...form, annualCtc: e.target.value })} /></div>
            <div><Label>Monthly Stipend</Label><Input type="number" value={form.monthlyStipend} onChange={(e) => setForm({ ...form, monthlyStipend: e.target.value })} /></div>
            <div><Label>Commission %</Label><Input type="number" step="0.5" value={form.commissionPercentage} onChange={(e) => setForm({ ...form, commissionPercentage: e.target.value })} /></div>
          </div>
          <div><Label>Payment Conditions</Label><Textarea value={form.paymentConditions} onChange={(e) => setForm({ ...form, paymentConditions: e.target.value })} /></div>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setCreateOpen(false)}>Cancel</Button>
            <Button type="submit" disabled={createMut.isPending}>Create Structure</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
