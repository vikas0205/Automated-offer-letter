import React, { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Search } from 'lucide-react';
import { auditApi } from '@/api/hrApi';
import { formatDate } from '@/lib/utils';
import { Card, CardContent } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';

export function AuditLogsPage() {
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);

  const { data: logsPage, isLoading } = useQuery({
    queryKey: ['audit-logs', { search, page }],
    queryFn: async () => (await auditApi.list({ search: search || undefined, page, size: 30 })).data.data,
  });

  return (
    <div className="space-y-5">
      <div>
        <h2 className="text-xl font-bold text-slate-900">Audit Logs</h2>
        <p className="text-xs text-slate-500">Immutable compliance log of security, candidate, offer approval, and employee events</p>
      </div>

      <Card>
        <CardContent className="p-4">
          <div className="relative max-w-md">
            <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <Input value={search} onChange={(e) => { setSearch(e.target.value); setPage(0); }} placeholder="Search summary or actor email..." className="pl-9" />
          </div>
        </CardContent>
      </Card>

      <Card>
        <div className="overflow-x-auto">
          <table className="w-full text-xs">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50 text-left font-semibold text-slate-600">
                <th className="px-4 py-3">Action</th>
                <th className="px-4 py-3">Entity</th>
                <th className="px-4 py-3">Actor</th>
                <th className="px-4 py-3">Summary</th>
                <th className="px-4 py-3">IP Address</th>
                <th className="px-4 py-3">Timestamp</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {isLoading && <tr><td colSpan={6} className="p-6 text-center text-slate-400">Loading...</td></tr>}
              {(logsPage?.content || []).map((log: any) => (
                <tr key={log.id} className="hover:bg-slate-50">
                  <td className="px-4 py-2.5"><Badge className="bg-slate-100 text-slate-800">{log.action}</Badge></td>
                  <td className="px-4 py-2.5">{log.entityType} #{log.entityId || '—'}</td>
                  <td className="px-4 py-2.5">{log.actorEmail}</td>
                  <td className="px-4 py-2.5 text-slate-800">{log.summary}</td>
                  <td className="px-4 py-2.5 text-slate-500">{log.ipAddress || '—'}</td>
                  <td className="px-4 py-2.5 text-slate-500">{formatDate(log.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
