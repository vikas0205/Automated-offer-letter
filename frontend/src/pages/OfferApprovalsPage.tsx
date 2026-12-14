import React, { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Search, FilePlus2, Eye } from 'lucide-react';
import { departmentApi, offerApi } from '@/api/hrApi';
import { useAuth } from '@/context/AuthContext';
import { formatDate, getDepartmentTheme, getStatusBadgeClass } from '@/lib/utils';
import { Card, CardContent } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input, Select } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';

const OFFER_STATUSES = [
  'DRAFT',
  'PENDING_APPROVAL',
  'APPROVED',
  'REJECTED',
  'ISSUED',
  'SENT',
  'ACCEPTED',
  'DECLINED',
  'EXPIRED',
  'REVOKED',
];

export function OfferApprovalsPage() {
  const { hasPermission } = useAuth();
  const [searchParams] = useSearchParams();
  const [departmentId, setDepartmentId] = useState('');
  const [status, setStatus] = useState(searchParams.get('status') || '');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);

  const { data: departments = [] } = useQuery({
    queryKey: ['departments'],
    queryFn: async () => (await departmentApi.list()).data.data,
  });

  const { data: offersPage, isLoading } = useQuery({
    queryKey: ['offers', { departmentId, status, search, page }],
    queryFn: async () =>
      (
        await offerApi.list({
          departmentId: departmentId || undefined,
          status: status || undefined,
          search: search || undefined,
          page,
          size: 15,
        })
      ).data.data,
  });

  return (
    <div className="space-y-5">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Offer Letters &amp; Approval Workflow</h2>
          <p className="text-xs text-slate-500">
            Review pending offers, approve/reject with audit trail, issue official PDF/DOCX, and track acceptance
          </p>
        </div>
        {hasPermission('OFFER_DRAFT') && (
          <Link to="/offers/new">
            <Button><FilePlus2 className="h-4 w-4" /> Create Offer Letter</Button>
          </Link>
        )}
      </div>

      <Card>
        <CardContent className="p-4 grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div className="relative">
            <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <Input
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
              placeholder="Search offer number or candidate..."
              className="pl-9"
            />
          </div>
          <Select value={departmentId} onChange={(e) => { setDepartmentId(e.target.value); setPage(0); }}>
            <option value="">All Departments</option>
            {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
          </Select>
          <Select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
            <option value="">All Statuses</option>
            {OFFER_STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
          </Select>
        </CardContent>
      </Card>

      <Card>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50 text-left text-xs font-semibold text-slate-600">
                <th className="px-4 py-3">Offer Number</th>
                <th className="px-4 py-3">Candidate</th>
                <th className="px-4 py-3">Department &amp; Role</th>
                <th className="px-4 py-3">Workflow Status</th>
                <th className="px-4 py-3">Acceptance</th>
                <th className="px-4 py-3">Joining Date</th>
                <th className="px-4 py-3 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {isLoading && <tr><td colSpan={7} className="p-8 text-center text-xs text-slate-400">Loading offers...</td></tr>}
              {!isLoading && (offersPage?.content || []).length === 0 && (
                <tr><td colSpan={7} className="p-8 text-center text-xs text-slate-400">No offer letters found.</td></tr>
              )}
              {(offersPage?.content || []).map((o) => {
                const theme = getDepartmentTheme(o.departmentCode);
                return (
                  <tr key={o.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3">
                      <Link to={`/offers/${o.id}`} className="font-bold text-blue-900 hover:underline">
                        {o.offerNumber}
                      </Link>
                      <div className="text-[11px] text-slate-400">Version v{o.currentVersion}</div>
                    </td>
                    <td className="px-4 py-3">
                      <div className="font-medium text-slate-900">{o.candidateName}</div>
                      <div className="text-xs text-slate-500">{o.candidateCode}</div>
                    </td>
                    <td className="px-4 py-3">
                      <Badge className={theme.badge}>{theme.label}</Badge>
                      <div className="text-xs text-slate-600 mt-1">{o.effectiveDesignation}</div>
                    </td>
                    <td className="px-4 py-3"><Badge className={getStatusBadgeClass(o.status)}>{o.status}</Badge></td>
                    <td className="px-4 py-3"><Badge className={getStatusBadgeClass(o.acceptanceStatus)}>{o.acceptanceStatus}</Badge></td>
                    <td className="px-4 py-3 text-xs text-slate-600">{formatDate(o.joiningDate)}</td>
                    <td className="px-4 py-3 text-right">
                      <Link to={`/offers/${o.id}`}>
                        <Button size="sm" variant="outline"><Eye className="h-3.5 w-3.5" /> Inspect &amp; Act</Button>
                      </Link>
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
