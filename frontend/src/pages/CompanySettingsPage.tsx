import React, { useEffect, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Upload, Save } from 'lucide-react';
import { companyApi } from '@/api/hrApi';
import { API_BASE_URL, getErrorMessage } from '@/api/client';
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input, Label, Textarea } from '@/components/ui/input';
import type { CompanySettings } from '@/types';

export function CompanySettingsPage() {
  const qc = useQueryClient();
  const { data: settings, isLoading } = useQuery({
    queryKey: ['company-settings'],
    queryFn: async () => (await companyApi.getSettings()).data.data,
  });

  const [form, setForm] = useState<Partial<CompanySettings>>({});
  useEffect(() => {
    if (settings) setForm(settings);
  }, [settings]);

  const saveMut = useMutation({
    mutationFn: () => companyApi.updateSettings(form),
    onSuccess: () => {
      toast.success('Company settings saved');
      qc.invalidateQueries({ queryKey: ['company-settings'] });
    },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const uploadMut = useMutation({
    mutationFn: ({ type, file }: { type: 'logo' | 'signature' | 'seal'; file: File }) =>
      companyApi.uploadBranding(type, file),
    onSuccess: () => {
      toast.success('Branding asset uploaded');
      qc.invalidateQueries({ queryKey: ['company-settings'] });
    },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  if (isLoading) return <div className="p-8 text-sm text-slate-500">Loading settings...</div>;

  return (
    <div className="space-y-6 max-w-5xl">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Company Settings &amp; Branding</h2>
          <p className="text-xs text-slate-500">
            Centralized letterhead, signatory, document prefixes, and optional SMTP settings
          </p>
        </div>
        <Button onClick={() => saveMut.mutate()} disabled={saveMut.isPending}>
          <Save className="h-4 w-4" /> Save Settings
        </Button>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {(['logo', 'signature', 'seal'] as const).map((type) => (
          <Card key={type}>
            <CardHeader>
              <CardTitle className="capitalize">Company {type}</CardTitle>
              <CardDescription>PNG / JPG / WEBP</CardDescription>
            </CardHeader>
            <CardContent className="space-y-3">
              <div className="h-20 rounded-lg border border-slate-200 bg-slate-50 flex items-center justify-center overflow-hidden">
                <img
                  src={`${API_BASE_URL}/company/branding-asset/${type}?t=${settings?.updatedAt || ''}`}
                  alt={type}
                  className="max-h-16 object-contain"
                  onError={(e) => { (e.currentTarget as HTMLImageElement).style.display = 'none'; }}
                />
              </div>
              <label className="flex items-center justify-center gap-2 rounded-lg border border-dashed border-slate-300 px-3 py-2 text-xs font-medium cursor-pointer hover:bg-slate-50">
                <Upload className="h-3.5 w-3.5" /> Upload {type}
                <input
                  type="file"
                  accept="image/*"
                  className="hidden"
                  onChange={(e) => {
                    const f = e.target.files?.[0];
                    if (f) uploadMut.mutate({ type, file: f });
                  }}
                />
              </label>
            </CardContent>
          </Card>
        ))}
      </div>

      <Card>
        <CardHeader><CardTitle>Organization &amp; Letterhead Details</CardTitle></CardHeader>
        <CardContent className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div><Label>Company Name</Label><Input value={form.companyName || ''} onChange={(e) => setForm({ ...form, companyName: e.target.value })} /></div>
          <div><Label>Official HR Email</Label><Input value={form.officialEmail || ''} onChange={(e) => setForm({ ...form, officialEmail: e.target.value })} /></div>
          <div><Label>Contact Number</Label><Input value={form.contactNumber || ''} onChange={(e) => setForm({ ...form, contactNumber: e.target.value })} /></div>
          <div><Label>Website</Label><Input value={form.website || ''} onChange={(e) => setForm({ ...form, website: e.target.value })} /></div>
          <div><Label>Letterhead Title</Label><Input value={form.letterheadTitle || ''} onChange={(e) => setForm({ ...form, letterheadTitle: e.target.value })} /></div>
          <div><Label>Letterhead Subtitle</Label><Input value={form.letterheadSubtitle || ''} onChange={(e) => setForm({ ...form, letterheadSubtitle: e.target.value })} /></div>
          <div><Label>Authorized Signatory Name</Label><Input value={form.authorizedSignatoryName || ''} onChange={(e) => setForm({ ...form, authorizedSignatoryName: e.target.value })} /></div>
          <div><Label>Authorized Signatory Designation</Label><Input value={form.authorizedSignatoryDesignation || ''} onChange={(e) => setForm({ ...form, authorizedSignatoryDesignation: e.target.value })} /></div>
          <div className="sm:col-span-2"><Label>Company Address</Label><Textarea value={form.address || ''} onChange={(e) => setForm({ ...form, address: e.target.value })} /></div>
          <div className="sm:col-span-2"><Label>Document Footer</Label><Input value={form.documentFooter || ''} onChange={(e) => setForm({ ...form, documentFooter: e.target.value })} /></div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle>Document Numbering Prefixes</CardTitle></CardHeader>
        <CardContent className="grid grid-cols-2 sm:grid-cols-5 gap-3">
          <div><Label>Technical Offer</Label><Input value={form.techOfferPrefix || ''} onChange={(e) => setForm({ ...form, techOfferPrefix: e.target.value })} /></div>
          <div><Label>Freelance HR Offer</Label><Input value={form.hrOfferPrefix || ''} onChange={(e) => setForm({ ...form, hrOfferPrefix: e.target.value })} /></div>
          <div><Label>Telecaller Offer</Label><Input value={form.telecallerOfferPrefix || ''} onChange={(e) => setForm({ ...form, telecallerOfferPrefix: e.target.value })} /></div>
          <div><Label>Candidate ID</Label><Input value={form.candidatePrefix || ''} onChange={(e) => setForm({ ...form, candidatePrefix: e.target.value })} /></div>
          <div><Label>Employee ID</Label><Input value={form.employeePrefix || ''} onChange={(e) => setForm({ ...form, employeePrefix: e.target.value })} /></div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle>Optional SMTP Email Configuration</CardTitle></CardHeader>
        <CardContent className="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div className="sm:col-span-3">
            <label className="flex items-center gap-2 text-xs font-semibold cursor-pointer">
              <input type="checkbox" checked={!!form.smtpEnabled} onChange={(e) => setForm({ ...form, smtpEnabled: e.target.checked })} />
              Enable SMTP Email Delivery (requires server SMTP credentials in environment variables)
            </label>
          </div>
          <div><Label>SMTP Host</Label><Input value={form.smtpHost || ''} onChange={(e) => setForm({ ...form, smtpHost: e.target.value })} /></div>
          <div><Label>SMTP Port</Label><Input type="number" value={form.smtpPort || 587} onChange={(e) => setForm({ ...form, smtpPort: Number(e.target.value) })} /></div>
          <div><Label>Sender Address</Label><Input value={form.smtpSenderAddress || ''} onChange={(e) => setForm({ ...form, smtpSenderAddress: e.target.value })} /></div>
        </CardContent>
      </Card>
    </div>
  );
}
