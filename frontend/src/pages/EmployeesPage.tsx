import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Search, UserCheck } from 'lucide-react';
import { departmentApi, employeeApi } from '@/api/hrApi';
import { getErrorMessage } from '@/api/client';
import { useAuth } from '@/context/AuthContext';
import { formatDate, getDepartmentTheme, getStatusBadgeClass } from '@/lib/utils';
import { Card, CardContent } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input, Select } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';

const EMPLOYEE_STATUSES = [
  'ACTIVE',
  'INACTIVE',
  'ON_NOTICE',
  'RESIGNED',
  'TERMINATED',
  'CONTRACT_COMPLETED',
];

export function EmployeesPage() {
  const { hasPermission } = useAuth();
  const qc = useQueryClient();
  const [departmentId, setDepartmentId] = useState('');
  const [status, setStatus] = useState('');
  const [search, setSearch] = useState('');

  const { data: departments = [] } = useQuery({
    queryKey: ['departments'],
    queryFn: async () => (await departmentApi.list()).data.data,
  });

  const { data: employeesPage, isLoading } = useQuery({
    queryKey: ['employees', { departmentId, status, search }],
    queryFn: async () =>
      (
        await employeeApi.list({
          departmentId: departmentId || undefined,
          status: status || undefined,
          search: search || undefined,
          size: 50,
        })
      ).data.data,
  });

  const updateStatusMut = useMutation({
    mutationFn: ({ id, employmentStatus }: { id: number; employmentStatus: string }) =>
      employeeApi.update(id, { employmentStatus }),
    onSuccess: () => {
      toast.success('Employee status updated');
      qc.invalidateQueries({ queryKey: ['employees'] });
      qc.invalidateQueries({ queryKey: ['dashboard-summary'] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  return (
    <div className="space-y-5">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Employee &amp; Freelancer Directory</h2>
          <p className="text-xs text-slate-500">
            Workforce records converted from accepted NexaCraft offer letters
          </p>
        </div>
        <Link to="/offers?status=ACCEPTED">
          <Button variant="outline"><UserCheck className="h-4 w-4" /> Convert Accepted Offers</Button>
        </Link>
      </div>

      <Card>
        <CardContent className="p-4 grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div className="relative">
            <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <Input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search NC-OFF-2026-XXXX ID, name or email..." className="pl-9" />
          </div>
          <Select value={departmentId} onChange={(e) => setDepartmentId(e.target.value)}>
            <option value="">All Departments</option>
            {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
          </Select>
          <Select value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">All Employment Statuses</option>
            {EMPLOYEE_STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
          </Select>
        </CardContent>
      </Card>

      <Card>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50 text-left text-xs font-semibold text-slate-600">
                <th className="px-4 py-3">Employee ID</th>
                <th className="px-4 py-3">Name &amp; Contact</th>
                <th className="px-4 py-3">Department &amp; Role</th>
                <th className="px-4 py-3">Offer Ref</th>
                <th className="px-4 py-3">Joining Date</th>
                <th className="px-4 py-3">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {isLoading && <tr><td colSpan={6} className="p-8 text-center text-xs text-slate-400">Loading employees...</td></tr>}
              {!isLoading && (employeesPage?.content || []).length === 0 && (
                <tr><td colSpan={6} className="p-8 text-center text-xs text-slate-400">No employees converted yet. Accept an offer letter to convert.</td></tr>
              )}
              {(employeesPage?.content || []).map((e) => {
                const theme = getDepartmentTheme(e.departmentCode);
                return (
                  <tr key={e.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-bold text-blue-900 whitespace-nowrap">{e.employeeCode}</td>
                    <td className="px-4 py-3">
                      <div className="font-semibold text-slate-900">{e.fullName}</div>
                      <div className="text-xs text-slate-500">{e.email} • {e.phone}</div>
                    </td>
                    <td className="px-4 py-3">
                      <Badge className={theme.badge}>{theme.label}</Badge>
                      <div className="text-xs text-slate-700 mt-1">{e.effectiveDesignation} ({e.employmentType})</div>
                    </td>
                    <td className="px-4 py-3 text-xs">
                      <Link to={`/offers/${e.offerLetterId}`} className="text-blue-700 font-medium hover:underline">
                        {e.offerNumber}
                      </Link>
                    </td>
                    <td className="px-4 py-3 text-xs text-slate-600">{formatDate(e.joiningDate)}</td>
                    <td className="px-4 py-3">
                      {hasPermission('EMPLOYEE_MANAGE') ? (
                        <Select
                          className="h-8 text-xs w-44"
                          value={e.employmentStatus}
                          onChange={(ev) => updateStatusMut.mutate({ id: e.id, employmentStatus: ev.target.value })}
                        >
                          {EMPLOYEE_STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
                        </Select>
                      ) : (
                        <Badge className={getStatusBadgeClass(e.employmentStatus)}>{e.employmentStatus}</Badge>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
