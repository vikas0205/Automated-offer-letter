import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { UserPlus, KeyRound } from 'lucide-react';
import { authApi, departmentApi, userApi } from '@/api/hrApi';
import { getErrorMessage } from '@/api/client';
import { formatDate } from '@/lib/utils';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Input, Label, Select } from '@/components/ui/input';
import { Modal } from '@/components/ui/modal';

export function UsersPage() {
  const qc = useQueryClient();
  const [modalOpen, setModalOpen] = useState(false);
  const [resetUserId, setResetUserId] = useState<number | null>(null);
  const [resetPwd, setResetPwd] = useState('');
  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    phone: '',
    departmentId: '',
    roleCode: 'HR_ADMIN',
  });

  const { data: users = [] } = useQuery({
    queryKey: ['users'],
    queryFn: async () => (await userApi.list()).data.data,
  });

  const { data: roles = [] } = useQuery({
    queryKey: ['roles'],
    queryFn: async () => (await userApi.roles()).data.data,
  });

  const { data: departments = [] } = useQuery({
    queryKey: ['departments'],
    queryFn: async () => (await departmentApi.list()).data.data,
  });

  const { data: loginHistory = [] } = useQuery({
    queryKey: ['login-history'],
    queryFn: async () => (await authApi.loginHistory()).data.data,
  });

  const createMut = useMutation({
    mutationFn: () =>
      userApi.create({
        fullName: form.fullName,
        email: form.email,
        password: form.password,
        phone: form.phone,
        departmentId: form.departmentId ? Number(form.departmentId) : null,
        roleCodes: [form.roleCode],
      }),
    onSuccess: () => {
      toast.success('User created');
      setModalOpen(false);
      setForm({ fullName: '', email: '', password: '', phone: '', departmentId: '', roleCode: 'HR_ADMIN' });
      qc.invalidateQueries({ queryKey: ['users'] });
    },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const toggleMut = useMutation({
    mutationFn: ({ id, active }: { id: number; active: boolean }) => userApi.toggleStatus(id, active),
    onSuccess: () => {
      toast.success('User status updated');
      qc.invalidateQueries({ queryKey: ['users'] });
    },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const resetPwdMut = useMutation({
    mutationFn: () => userApi.resetPassword(resetUserId!, resetPwd),
    onSuccess: () => {
      toast.success('Password reset successfully');
      setResetUserId(null);
      setResetPwd('');
    },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-xl font-bold text-slate-900">User Management &amp; RBAC</h2>
          <p className="text-xs text-slate-500">Manage HR accounts, department assignments, roles, and login security</p>
        </div>
        <Button onClick={() => setModalOpen(true)}><UserPlus className="h-4 w-4" /> Create User</Button>
      </div>

      <Card>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50 text-left text-xs font-semibold text-slate-600">
                <th className="px-4 py-3">User</th>
                <th className="px-4 py-3">Roles</th>
                <th className="px-4 py-3">Department</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Last Login</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {users.map((u: any) => (
                <tr key={u.id}>
                  <td className="px-4 py-3">
                    <div className="font-semibold text-slate-900">{u.fullName}</div>
                    <div className="text-xs text-slate-500">{u.email}</div>
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex flex-wrap gap-1">
                      {(u.roleCodes || []).map((r: string) => (
                        <Badge key={r} className="bg-blue-50 text-blue-800 border-blue-200">{r}</Badge>
                      ))}
                    </div>
                  </td>
                  <td className="px-4 py-3 text-xs text-slate-600">{u.departmentName || 'All / Global'}</td>
                  <td className="px-4 py-3">
                    <Badge className={u.active ? 'bg-emerald-100 text-emerald-800' : 'bg-rose-100 text-rose-800'}>
                      {u.active ? 'ACTIVE' : 'INACTIVE'}
                    </Badge>
                  </td>
                  <td className="px-4 py-3 text-xs text-slate-500">{formatDate(u.lastLoginAt)}</td>
                  <td className="px-4 py-3 text-right space-x-2">
                    <Button size="sm" variant="outline" onClick={() => setResetUserId(u.id)}>
                      <KeyRound className="h-3.5 w-3.5" /> Reset Password
                    </Button>
                    <Button size="sm" variant="outline" onClick={() => toggleMut.mutate({ id: u.id, active: !u.active })}>
                      {u.active ? 'Deactivate' : 'Activate'}
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>

      <Card>
        <CardHeader><CardTitle>Recent Login History</CardTitle></CardHeader>
        <CardContent className="space-y-2 text-xs">
          {loginHistory.slice(0, 12).map((lh: any) => (
            <div key={lh.id} className="flex items-center justify-between border-b border-slate-100 pb-1.5">
              <div>
                <span className="font-semibold">{lh.emailAttempted}</span> • IP: {lh.ipAddress || '—'}
                {lh.failureReason && <span className="text-rose-600"> ({lh.failureReason})</span>}
              </div>
              <Badge className={lh.success ? 'bg-emerald-100 text-emerald-800' : 'bg-rose-100 text-rose-800'}>
                {lh.success ? 'SUCCESS' : 'FAILED'}
              </Badge>
            </div>
          ))}
        </CardContent>
      </Card>

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title="Create HR Suite User">
        <form onSubmit={(e) => { e.preventDefault(); createMut.mutate(); }} className="space-y-3">
          <div><Label>Full Name</Label><Input required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></div>
          <div><Label>Official Email</Label><Input type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
          <div><Label>Initial Password (min 8 chars)</Label><Input type="password" minLength={8} required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /></div>
          <div>
            <Label>Role</Label>
            <Select value={form.roleCode} onChange={(e) => setForm({ ...form, roleCode: e.target.value })}>
              {roles.map((r: any) => <option key={r.id} value={r.code}>{r.name} ({r.code})</option>)}
            </Select>
          </div>
          <div>
            <Label>Assigned Department (optional / for Dept HR)</Label>
            <Select value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: e.target.value })}>
              <option value="">Global / Unscoped</option>
              {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
            </Select>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit" disabled={createMut.isPending}>Create User</Button>
          </div>
        </form>
      </Modal>

      <Modal open={resetUserId !== null} onClose={() => setResetUserId(null)} title="Admin Password Reset">
        <form onSubmit={(e) => { e.preventDefault(); resetPwdMut.mutate(); }} className="space-y-3">
          <div><Label>New Password (min 8 chars)</Label><Input type="password" minLength={8} required value={resetPwd} onChange={(e) => setResetPwd(e.target.value)} /></div>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setResetUserId(null)}>Cancel</Button>
            <Button type="submit">Reset Password</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
