import React, { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { FileDown } from 'lucide-react';
import { departmentApi, reportApi, triggerBlobDownload } from '@/api/hrApi';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input, Select } from '@/components/ui/input';

const REPORT_TYPES = [
  { value: 'RECRUITMENT', label: 'Department & Candidate Recruitment Report' },
  { value: 'OFFERS', label: 'Offer Generation Report' },
  { value: 'OFFER_ACCEPTANCE', label: 'Offer Acceptance Report' },
  { value: 'PENDING_APPROVAL', label: 'Pending Approval Report' },
  { value: 'EMPLOYEES', label: 'Employee & Freelancer Report' },
  { value: 'CANDIDATE_REGISTRATION', label: 'Candidate Registration Report' },
  { value: 'INTERVIEW_STATUS', label: 'Interview Status Report' },
  { value: 'SELECTION_REJECTION', label: 'Selection & Rejection Report' },
  { value: 'MONTHLY_RECRUITMENT', label: 'Monthly Recruitment Report' },
];

export function ReportsPage() {
  const [reportType, setReportType] = useState('RECRUITMENT');
  const [departmentId, setDepartmentId] = useState('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');

  const { data: departments = [] } = useQuery({
    queryKey: ['departments'],
    queryFn: async () => (await departmentApi.list()).data.data,
  });

  const params = {
    departmentId: departmentId || undefined,
    fromDate: fromDate || undefined,
    toDate: toDate || undefined,
  };

  const { data: report, isLoading } = useQuery({
    queryKey: ['report', reportType, params],
    queryFn: async () => (await reportApi.get(reportType, params)).data.data,
  });

  const exportAs = async (fmt: 'pdf' | 'xlsx' | 'csv') => {
    const res = await reportApi.exportFile(reportType, fmt, params);
    triggerBlobDownload(res.data, `nexacraft-${reportType.toLowerCase()}-report.${fmt}`);
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Reports &amp; Analytics</h2>
          <p className="text-xs text-slate-500">Real-time database reporting with PDF, Excel (.xlsx), and CSV exports</p>
        </div>
        <div className="flex gap-2">
          <Button size="sm" variant="outline" onClick={() => exportAs('pdf')}><FileDown className="h-3.5 w-3.5" /> PDF</Button>
          <Button size="sm" variant="outline" onClick={() => exportAs('xlsx')}><FileDown className="h-3.5 w-3.5" /> Excel</Button>
          <Button size="sm" variant="outline" onClick={() => exportAs('csv')}><FileDown className="h-3.5 w-3.5" /> CSV</Button>
        </div>
      </div>

      <Card>
        <CardContent className="p-4 grid grid-cols-1 sm:grid-cols-4 gap-3">
          <Select value={reportType} onChange={(e) => setReportType(e.target.value)}>
            {REPORT_TYPES.map((r) => <option key={r.value} value={r.value}>{r.label}</option>)}
          </Select>
          <Select value={departmentId} onChange={(e) => setDepartmentId(e.target.value)}>
            <option value="">All Departments</option>
            {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
          </Select>
          <Input type="date" value={fromDate} onChange={(e) => setFromDate(e.target.value)} />
          <Input type="date" value={toDate} onChange={(e) => setToDate(e.target.value)} />
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>{report?.title || 'Report Preview'} ({report?.rows?.length ?? 0} rows)</CardTitle>
        </CardHeader>
        <div className="overflow-x-auto">
          <table className="w-full text-xs">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50 text-left font-semibold text-slate-600">
                {(report?.columns || []).map((col) => (
                  <th key={col} className="px-4 py-2.5">{col}</th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {isLoading && <tr><td colSpan={8} className="p-6 text-center text-slate-400">Loading report...</td></tr>}
              {!isLoading && (report?.rows || []).length === 0 && (
                <tr><td colSpan={9} className="p-6 text-center text-slate-400">No records match the selected filters.</td></tr>
              )}
              {(report?.rows || []).map((row, idx) => (
                <tr key={idx} className="hover:bg-slate-50">
                  {row.map((cell, ci) => (
                    <td key={ci} className="px-4 py-2.5 text-slate-700">{cell || '—'}</td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
