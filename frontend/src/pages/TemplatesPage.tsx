import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Copy, Archive, Plus, FileText, Trash2 } from 'lucide-react';
import { departmentApi, templateApi } from '@/api/hrApi';
import { getErrorMessage } from '@/api/client';
import { useAuth } from '@/context/AuthContext';
import { getDepartmentTheme } from '@/lib/utils';
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Input, Label, Select, Textarea } from '@/components/ui/input';
import { Modal } from '@/components/ui/modal';
import type { OfferLetterTemplate } from '@/types';

export function TemplatesPage() {
  const { hasPermission } = useAuth();
  const qc = useQueryClient();
  const [tab, setTab] = useState<'templates' | 'responsibilities' | 'terms'>('templates');
  const [deptFilter, setDeptFilter] = useState<string>('');
  const [editingTpl, setEditingTpl] = useState<OfferLetterTemplate | null>(null);
  const [newRespOpen, setNewRespOpen] = useState(false);
  const [respForm, setRespForm] = useState({ departmentId: 1, title: '', description: '' });
  const [newTermOpen, setNewTermOpen] = useState(false);
  const [termForm, setTermForm] = useState({ departmentId: 1, sectionKey: 'CUSTOM_CLAUSE', sectionTitle: '', content: '' });

  const { data: departments = [] } = useQuery({
    queryKey: ['departments'],
    queryFn: async () => (await departmentApi.list()).data.data,
  });

  const { data: templates = [] } = useQuery({
    queryKey: ['templates', deptFilter],
    queryFn: async () => (await templateApi.list(deptFilter ? Number(deptFilter) : undefined)).data.data,
  });

  const { data: responsibilities = [] } = useQuery({
    queryKey: ['responsibilities', deptFilter],
    queryFn: async () => (await templateApi.listResponsibilities(deptFilter ? Number(deptFilter) : undefined)).data.data,
  });

  const { data: terms = [] } = useQuery({
    queryKey: ['terms', deptFilter],
    queryFn: async () => (await templateApi.listTerms(deptFilter ? Number(deptFilter) : undefined)).data.data,
  });

  const dupMut = useMutation({
    mutationFn: (id: number) => templateApi.duplicate(id),
    onSuccess: () => { toast.success('Template duplicated'); qc.invalidateQueries({ queryKey: ['templates'] }); },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const archMut = useMutation({
    mutationFn: (id: number) => templateApi.archive(id, true),
    onSuccess: () => { toast.success('Template archived'); qc.invalidateQueries({ queryKey: ['templates'] }); },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const updateTplMut = useMutation({
    mutationFn: () =>
      templateApi.update(editingTpl!.id, {
        name: editingTpl!.name,
        departmentId: editingTpl!.department.id,
        employmentType: editingTpl!.employmentType,
        headerTitle: editingTpl!.headerTitle,
        subjectTemplate: editingTpl!.subjectTemplate,
        introText: editingTpl!.introText,
        footerText: editingTpl!.footerText,
        sections: editingTpl!.sections,
        changeSummary: 'Updated via Template Management UI',
      }),
    onSuccess: () => {
      toast.success('Template updated (existing issued documents remain unchanged)');
      setEditingTpl(null);
      qc.invalidateQueries({ queryKey: ['templates'] });
    },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const createRespMut = useMutation({
    mutationFn: () => templateApi.createResponsibility({ ...respForm, sortOrder: 1, isDefault: true, active: true }),
    onSuccess: () => {
      toast.success('Responsibility added');
      setNewRespOpen(false);
      setRespForm({ departmentId: 1, title: '', description: '' });
      qc.invalidateQueries({ queryKey: ['responsibilities'] });
    },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const createTermMut = useMutation({
    mutationFn: () => templateApi.createTerm({ ...termForm, sortOrder: 10, enabled: true }),
    onSuccess: () => {
      toast.success('Terms clause added');
      setNewTermOpen(false);
      setTermForm({ departmentId: 1, sectionKey: 'CUSTOM_CLAUSE', sectionTitle: '', content: '' });
      qc.invalidateQueries({ queryKey: ['terms'] });
    },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  return (
    <div className="space-y-5">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Document Templates, Responsibilities &amp; Terms</h2>
          <p className="text-xs text-slate-500">
            Manage department templates and reusable clauses. Updating a template never modifies already issued offers.
          </p>
        </div>
        <Select className="w-56" value={deptFilter} onChange={(e) => setDeptFilter(e.target.value)}>
          <option value="">All Departments</option>
          {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
        </Select>
      </div>

      <div className="flex gap-2 border-b border-slate-200 pb-2">
        {[
          { k: 'templates', label: 'Offer Letter Templates' },
          { k: 'responsibilities', label: 'Job Responsibilities' },
          { k: 'terms', label: 'Terms & Conditions Clauses' },
        ].map((t) => (
          <Button
            key={t.k}
            size="sm"
            variant={tab === t.k ? 'default' : 'outline'}
            onClick={() => setTab(t.k as any)}
          >
            {t.label}
          </Button>
        ))}
      </div>

      {tab === 'templates' && (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {templates.map((t) => {
            const theme = getDepartmentTheme(t.department.code);
            return (
              <Card key={t.id} className={`border-l-4 ${theme.border}`}>
                <CardHeader>
                  <div className="flex items-center justify-between">
                    <Badge className={theme.badge}>{theme.label}</Badge>
                    <Badge className="bg-slate-100 text-slate-700">v{t.currentVersion}</Badge>
                  </div>
                  <CardTitle className="mt-2">{t.name}</CardTitle>
                  <CardDescription>{t.headerTitle} • {t.sections.length} sections</CardDescription>
                </CardHeader>
                <CardContent className="space-y-3 text-xs">
                  <div className="text-slate-600 line-clamp-2">{t.introText}</div>
                  {hasPermission('TEMPLATE_MANAGE') && (
                    <div className="flex flex-wrap gap-2 pt-2">
                      <Button size="sm" variant="outline" onClick={() => setEditingTpl(JSON.parse(JSON.stringify(t)))}>
                        <FileText className="h-3.5 w-3.5" /> Edit
                      </Button>
                      <Button size="sm" variant="outline" onClick={() => dupMut.mutate(t.id)}>
                        <Copy className="h-3.5 w-3.5" /> Duplicate
                      </Button>
                      <Button size="sm" variant="ghost" onClick={() => archMut.mutate(t.id)}>
                        <Archive className="h-3.5 w-3.5 text-slate-500" />
                      </Button>
                    </div>
                  )}
                </CardContent>
              </Card>
            );
          })}
        </div>
      )}

      {tab === 'responsibilities' && (
        <Card>
          <CardHeader className="flex flex-row items-center justify-between">
            <CardTitle>Department &amp; Role Responsibilities</CardTitle>
            {hasPermission('TEMPLATE_MANAGE') && (
              <Button size="sm" onClick={() => setNewRespOpen(true)}><Plus className="h-3.5 w-3.5" /> Add Responsibility</Button>
            )}
          </CardHeader>
          <CardContent className="space-y-2.5">
            {responsibilities.map((r: any) => (
              <div key={r.id} className="flex items-start justify-between rounded-lg border border-slate-200 p-3 text-xs">
                <div>
                  <div className="font-bold text-slate-900">{r.title}</div>
                  <div className="text-slate-600 mt-0.5">{r.description}</div>
                  <div className="text-slate-400 mt-1">{r.department?.name} {r.designation ? `• ${r.designation.name}` : '• General'}</div>
                </div>
                {hasPermission('TEMPLATE_MANAGE') && (
                  <Button size="sm" variant="ghost" onClick={() => templateApi.deleteResponsibility(r.id).then(() => qc.invalidateQueries({ queryKey: ['responsibilities'] }))}>
                    <Trash2 className="h-3.5 w-3.5 text-rose-600" />
                  </Button>
                )}
              </div>
            ))}
          </CardContent>
        </Card>
      )}

      {tab === 'terms' && (
        <Card>
          <CardHeader className="flex flex-row items-center justify-between">
            <CardTitle>Reusable Terms &amp; Conditions</CardTitle>
            {hasPermission('TEMPLATE_MANAGE') && (
              <Button size="sm" onClick={() => setNewTermOpen(true)}><Plus className="h-3.5 w-3.5" /> Add Clause</Button>
            )}
          </CardHeader>
          <CardContent className="space-y-2.5">
            {terms.map((tc: any) => (
              <div key={tc.id} className="flex items-start justify-between rounded-lg border border-slate-200 p-3 text-xs">
                <div>
                  <div className="font-bold text-slate-900">{tc.sectionTitle} <span className="text-slate-400 font-normal">({tc.sectionKey})</span></div>
                  <div className="text-slate-600 mt-0.5">{tc.content}</div>
                  <div className="text-slate-400 mt-1">{tc.department?.name || 'All Departments'}</div>
                </div>
                {hasPermission('TEMPLATE_MANAGE') && (
                  <Button size="sm" variant="ghost" onClick={() => templateApi.deleteTerm(tc.id).then(() => qc.invalidateQueries({ queryKey: ['terms'] }))}>
                    <Trash2 className="h-3.5 w-3.5 text-rose-600" />
                  </Button>
                )}
              </div>
            ))}
          </CardContent>
        </Card>
      )}

      {/* Edit Template Modal */}
      <Modal
        open={!!editingTpl}
        onClose={() => setEditingTpl(null)}
        title={`Edit Template: ${editingTpl?.name || ''}`}
        maxWidthClass="max-w-3xl"
      >
        {editingTpl && (
          <form
            onSubmit={(e) => {
              e.preventDefault();
              updateTplMut.mutate();
            }}
            className="space-y-4"
          >
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div><Label>Template Name</Label><Input value={editingTpl.name} onChange={(e) => setEditingTpl({ ...editingTpl, name: e.target.value })} /></div>
              <div><Label>Header Title</Label><Input value={editingTpl.headerTitle} onChange={(e) => setEditingTpl({ ...editingTpl, headerTitle: e.target.value })} /></div>
            </div>
            <div><Label>Subject Template</Label><Input value={editingTpl.subjectTemplate} onChange={(e) => setEditingTpl({ ...editingTpl, subjectTemplate: e.target.value })} /></div>
            <div><Label>Intro Text</Label><Textarea value={editingTpl.introText || ''} onChange={(e) => setEditingTpl({ ...editingTpl, introText: e.target.value })} /></div>
            <div><Label>Footer Text</Label><Input value={editingTpl.footerText || ''} onChange={(e) => setEditingTpl({ ...editingTpl, footerText: e.target.value })} /></div>
            <div className="space-y-2">
              <Label>Template Sections</Label>
              {editingTpl.sections.map((s, idx) => (
                <div key={idx} className="rounded-lg border border-slate-200 p-2.5 space-y-1.5">
                  <Input
                    value={s.sectionTitle}
                    onChange={(e) => {
                      const next = [...editingTpl.sections];
                      next[idx] = { ...s, sectionTitle: e.target.value };
                      setEditingTpl({ ...editingTpl, sections: next });
                    }}
                  />
                  <Textarea
                    className="min-h-[60px] text-xs"
                    value={s.content}
                    onChange={(e) => {
                      const next = [...editingTpl.sections];
                      next[idx] = { ...s, content: e.target.value };
                      setEditingTpl({ ...editingTpl, sections: next });
                    }}
                  />
                </div>
              ))}
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setEditingTpl(null)}>Cancel</Button>
              <Button type="submit" disabled={updateTplMut.isPending}>Save New Template Version</Button>
            </div>
          </form>
        )}
      </Modal>

      <Modal open={newRespOpen} onClose={() => setNewRespOpen(false)} title="Add Default Job Responsibility">
        <form onSubmit={(e) => { e.preventDefault(); createRespMut.mutate(); }} className="space-y-3">
          <div>
            <Label>Department</Label>
            <Select value={respForm.departmentId} onChange={(e) => setRespForm({ ...respForm, departmentId: Number(e.target.value) })}>
              {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
            </Select>
          </div>
          <div><Label>Title</Label><Input required value={respForm.title} onChange={(e) => setRespForm({ ...respForm, title: e.target.value })} /></div>
          <div><Label>Description</Label><Textarea required value={respForm.description} onChange={(e) => setRespForm({ ...respForm, description: e.target.value })} /></div>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setNewRespOpen(false)}>Cancel</Button>
            <Button type="submit">Save</Button>
          </div>
        </form>
      </Modal>

      <Modal open={newTermOpen} onClose={() => setNewTermOpen(false)} title="Add Reusable Terms Clause">
        <form onSubmit={(e) => { e.preventDefault(); createTermMut.mutate(); }} className="space-y-3">
          <div>
            <Label>Department</Label>
            <Select value={termForm.departmentId} onChange={(e) => setTermForm({ ...termForm, departmentId: Number(e.target.value) })}>
              {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
            </Select>
          </div>
          <div><Label>Section Title</Label><Input required value={termForm.sectionTitle} onChange={(e) => setTermForm({ ...termForm, sectionTitle: e.target.value })} /></div>
          <div><Label>Content</Label><Textarea required value={termForm.content} onChange={(e) => setTermForm({ ...termForm, content: e.target.value })} /></div>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={() => setNewTermOpen(false)}>Cancel</Button>
            <Button type="submit">Save Clause</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
