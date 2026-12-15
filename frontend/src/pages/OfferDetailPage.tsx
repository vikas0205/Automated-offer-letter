import React, { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import {
  ArrowLeft,
  CheckCircle2,
  XCircle,
  Send,
  FileDown,
  Upload,
  UserCheck,
  Edit3,
  Printer,
  History,
} from 'lucide-react';
import { employeeApi, offerApi, triggerBlobDownload } from '@/api/hrApi';
import { getErrorMessage } from '@/api/client';
import { useAuth } from '@/context/AuthContext';
import { formatDate, getDepartmentTheme, getStatusBadgeClass } from '@/lib/utils';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Label, Select, Textarea } from '@/components/ui/input';

export function OfferDetailPage() {
  const { id } = useParams();
  const offerId = Number(id);
  const navigate = useNavigate();
  const qc = useQueryClient();
  const { hasPermission } = useAuth();

  const [comment, setComment] = useState('');
  const [acceptanceChoice, setAcceptanceChoice] = useState('ACCEPTED');
  const [acceptNotes, setAcceptNotes] = useState('');
  const [onboardingDone, setOnboardingDone] = useState(true);

  const { data: detail, isLoading } = useQuery({
    queryKey: ['offer-detail', offerId],
    queryFn: async () => (await offerApi.get(offerId)).data.data,
  });

  const refresh = () => {
    qc.invalidateQueries({ queryKey: ['offer-detail', offerId] });
    qc.invalidateQueries({ queryKey: ['offers'] });
    qc.invalidateQueries({ queryKey: ['dashboard-summary'] });
  };

  const submitMut = useMutation({
    mutationFn: () => offerApi.submit(offerId, comment || 'Submitted for approval'),
    onSuccess: () => { toast.success('Submitted for approval'); refresh(); },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const approveMut = useMutation({
    mutationFn: () => offerApi.approve(offerId, comment || 'Approved'),
    onSuccess: () => { toast.success('Offer approved'); setComment(''); refresh(); },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const rejectMut = useMutation({
    mutationFn: () => offerApi.reject(offerId, comment),
    onSuccess: () => { toast.success('Offer rejected for revision'); setComment(''); refresh(); },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const issueMut = useMutation({
    mutationFn: () => offerApi.issue(offerId),
    onSuccess: () => { toast.success('Official offer letter issued!'); refresh(); },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const acceptMut = useMutation({
    mutationFn: () => offerApi.accept(offerId, acceptanceChoice, acceptNotes, onboardingDone),
    onSuccess: () => { toast.success('Acceptance status recorded'); refresh(); },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const uploadSignedMut = useMutation({
    mutationFn: (file: File) => offerApi.uploadSignedCopy(offerId, file),
    onSuccess: () => { toast.success('Signed offer copy uploaded (manual upload)'); refresh(); },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  const convertMut = useMutation({
    mutationFn: () => employeeApi.fromCandidate(detail.offer.candidateId, offerId),
    onSuccess: (res) => {
      toast.success(`Converted to Employee ${res.data.data.employeeCode}`);
      navigate('/employees');
    },
    onError: (e) => toast.error(getErrorMessage(e)),
  });

  if (isLoading || !detail) {
    return <div className="p-8 text-sm text-slate-500">Loading offer details...</div>;
  }

  const o = detail.offer;
  const theme = getDepartmentTheme(o.departmentCode);
  const canEdit = !['ISSUED', 'SENT', 'ACCEPTED', 'DECLINED', 'EXPIRED', 'REVOKED'].includes(o.status);

  return (
    <div className="space-y-6">
      <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4 no-print">
        <div className="flex items-center gap-3">
          <Link to="/offers">
            <Button size="sm" variant="outline"><ArrowLeft className="h-4 w-4" /> Back</Button>
          </Link>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="text-xl font-bold text-slate-900">{o.offerNumber}</h2>
              {o.employeeCode && (
                <Badge className="bg-indigo-50 text-indigo-800 border border-indigo-200">{o.employeeCode}</Badge>
              )}
              <Badge className={theme.badge}>{o.departmentName}</Badge>
              <Badge className={getStatusBadgeClass(o.status)}>{o.status}</Badge>
              <Badge className="bg-slate-100 text-slate-700">v{o.currentVersion}</Badge>
            </div>
            <p className="text-xs text-slate-500">
              {o.candidateName} ({o.candidateCode}) • {o.effectiveDesignation} • {o.employmentType}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap gap-2">
          {canEdit && hasPermission('OFFER_DRAFT') && (
            <Link to={`/offers/new?offerId=${o.id}`}>
              <Button size="sm" variant="outline"><Edit3 className="h-3.5 w-3.5" /> Edit / Revise</Button>
            </Link>
          )}
          <Button
            size="sm"
            variant="outline"
            onClick={async () => {
              const res = await offerApi.downloadPdf(o.id);
              triggerBlobDownload(res.data, `${o.offerNumber}.pdf`);
            }}
          >
            <FileDown className="h-3.5 w-3.5" /> Download PDF
          </Button>
          <Button
            size="sm"
            variant="outline"
            onClick={async () => {
              const res = await offerApi.downloadDocx(o.id);
              triggerBlobDownload(res.data, `${o.offerNumber}.docx`);
            }}
          >
            <FileDown className="h-3.5 w-3.5" /> Download DOCX
          </Button>
          <Button size="sm" variant="outline" onClick={() => window.print()}>
            <Printer className="h-3.5 w-3.5" /> Print
          </Button>
        </div>
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        {/* Document Preview */}
        <div className="xl:col-span-2 bg-slate-200/70 rounded-xl p-6 border border-slate-300 overflow-auto">
          <div className="bg-white shadow-md border border-slate-200 p-10 max-w-[820px] mx-auto print-only-doc">
            <div dangerouslySetInnerHTML={{ __html: o.renderedHtml || '' }} />
          </div>
        </div>

        {/* Workflow & Acceptance Sidebar */}
        <div className="space-y-5 no-print">
          {/* Approval Actions */}
          <Card>
            <CardHeader><CardTitle>Approval &amp; Issuance Workflow</CardTitle></CardHeader>
            <CardContent className="space-y-3 text-xs">
              {(o.status === 'DRAFT' || o.status === 'REJECTED') && hasPermission('OFFER_DRAFT') && (
                <>
                  <Label>Submission Notes</Label>
                  <Textarea value={comment} onChange={(e) => setComment(e.target.value)} placeholder="Notes for approver..." />
                  <Button className="w-full" onClick={() => submitMut.mutate()} disabled={submitMut.isPending}>
                    <Send className="h-3.5 w-3.5" /> Submit for Approval
                  </Button>
                </>
              )}

              {o.status === 'PENDING_APPROVAL' && hasPermission('OFFER_APPROVE') && (
                <>
                  <Label>Approval / Rejection Comments</Label>
                  <Textarea value={comment} onChange={(e) => setComment(e.target.value)} placeholder="Required if rejecting..." />
                  <div className="grid grid-cols-2 gap-2">
                    <Button variant="success" onClick={() => approveMut.mutate()} disabled={approveMut.isPending}>
                      <CheckCircle2 className="h-3.5 w-3.5" /> Approve
                    </Button>
                    <Button variant="destructive" onClick={() => rejectMut.mutate()} disabled={rejectMut.isPending || !comment.trim()}>
                      <XCircle className="h-3.5 w-3.5" /> Reject
                    </Button>
                  </div>
                </>
              )}

              {o.status === 'APPROVED' && hasPermission('OFFER_ISSUE') && (
                <Button className="w-full" onClick={() => issueMut.mutate()} disabled={issueMut.isPending}>
                  <Send className="h-3.5 w-3.5" /> Issue Official Offer Letter
                </Button>
              )}

              {['ISSUED', 'SENT', 'ACCEPTED', 'DECLINED'].includes(o.status) && (
                <div className="rounded-lg bg-slate-50 border border-slate-200 p-3 space-y-1">
                  <div><strong>Issued At:</strong> {o.issuedAt ? formatDate(o.issuedAt) : '—'}</div>
                  <div><strong>Acceptance:</strong> {o.acceptanceStatus}</div>
                </div>
              )}
            </CardContent>
          </Card>

          {/* Acceptance & Employee Conversion */}
          {['ISSUED', 'SENT', 'ACCEPTED', 'DECLINED'].includes(o.status) && (
            <Card>
              <CardHeader><CardTitle>Candidate Acceptance &amp; Onboarding</CardTitle></CardHeader>
              <CardContent className="space-y-3 text-xs">
                {hasPermission('OFFER_ACCEPTANCE') && (
                  <>
                    <div>
                      <Label>Acceptance Status</Label>
                      <Select value={acceptanceChoice} onChange={(e) => setAcceptanceChoice(e.target.value)}>
                        <option value="ACCEPTED">ACCEPTED</option>
                        <option value="DECLINED">DECLINED</option>
                        <option value="EXPIRED">EXPIRED</option>
                      </Select>
                    </div>
                    <div>
                      <Label>Candidate Comments</Label>
                      <Textarea value={acceptNotes} onChange={(e) => setAcceptNotes(e.target.value)} />
                    </div>
                    <label className="flex items-center gap-2 cursor-pointer">
                      <input type="checkbox" checked={onboardingDone} onChange={(e) => setOnboardingDone(e.target.checked)} />
                      Mark onboarding checklist complete
                    </label>
                    <Button className="w-full" onClick={() => acceptMut.mutate()} disabled={acceptMut.isPending}>
                      Record Acceptance
                    </Button>

                    <div className="pt-2 border-t border-slate-100 space-y-2">
                      <Label>Upload Signed Offer Copy (Manual Upload)</Label>
                      <p className="text-[11px] text-slate-500">
                        Note: Uploaded files are stored as manually signed copies, not cryptographically verified digital signatures.
                      </p>
                      <label className="flex items-center justify-center gap-2 rounded-lg border border-dashed border-slate-300 px-3 py-2 cursor-pointer hover:bg-slate-50">
                        <Upload className="h-3.5 w-3.5" />
                        <span>{o.signedOfferPath ? 'Replace Signed Copy' : 'Upload Signed Copy'}</span>
                        <input
                          type="file"
                          className="hidden"
                          onChange={(e) => {
                            const f = e.target.files?.[0];
                            if (f) uploadSignedMut.mutate(f);
                          }}
                        />
                      </label>
                    </div>
                  </>
                )}

                {o.acceptanceStatus === 'ACCEPTED' && hasPermission('EMPLOYEE_MANAGE') && (
                  <Button
                    variant="success"
                    className="w-full mt-2"
                    onClick={() => convertMut.mutate()}
                    disabled={convertMut.isPending}
                  >
                    <UserCheck className="h-4 w-4" /> Convert to Employee / Freelancer Record
                  </Button>
                )}
              </CardContent>
            </Card>
          )}

          {/* Approval History & Versions */}
          <Card>
            <CardHeader><CardTitle className="flex items-center gap-2"><History className="h-4 w-4" /> Approval &amp; Version History</CardTitle></CardHeader>
            <CardContent className="space-y-3 text-xs">
              <div className="space-y-2">
                {(detail.history || []).map((h: any) => (
                  <div key={h.id} className="border-l-2 border-blue-800 pl-2.5 py-0.5">
                    <div className="font-semibold text-slate-900">{h.action} (v{h.versionNumber})</div>
                    <div className="text-slate-500">{h.actorName} • {formatDate(h.createdAt)}</div>
                    {h.comments && <div className="text-slate-700 mt-0.5">{h.comments}</div>}
                  </div>
                ))}
              </div>
              <div className="pt-2 border-t border-slate-100">
                <div className="font-semibold text-slate-700 mb-1.5">Stored Immutable Snapshots</div>
                {(detail.versions || []).map((v: any) => (
                  <div key={v.id} className="flex justify-between text-[11px] text-slate-600 py-1 border-b border-slate-50">
                    <span>v{v.versionNumber} ({v.statusAtVersion})</span>
                    <span>{v.changeNotes || 'Snapshot'}</span>
                  </div>
                ))}
              </div>
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
