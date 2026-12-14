import React, { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Upload, Download, Calendar, FilePlus2, ArrowLeft } from 'lucide-react';
import { candidateApi, offerApi, triggerBlobDownload } from '@/api/hrApi';
import { getErrorMessage } from '@/api/client';
import { useAuth } from '@/context/AuthContext';
import { formatDate, getDepartmentTheme, getStatusBadgeClass } from '@/lib/utils';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Input, Label, Select, Textarea } from '@/components/ui/input';

export function CandidateProfilePage() {
  const { id } = useParams();
  const candId = Number(id);
  const { hasPermission } = useAuth();
  const qc = useQueryClient();

  const [docType, setDocType] = useState('ID_PROOF');
  const [roundName, setRoundName] = useState('Technical / HR Evaluation');
  const [interviewerName, setInterviewerName] = useState('');
  const [outcome, setOutcome] = useState('PASSED');
  const [feedback, setFeedback] = useState('');

  const { data: profile, isLoading } = useQuery({
    queryKey: ['candidate-profile', candId],
    queryFn: async () => (await candidateApi.getProfile(candId)).data.data,
  });

  const { data: offersPage } = useQuery({
    queryKey: ['candidate-offers', candId],
    queryFn: async () => (await offerApi.list({ candidateId: candId, size: 20 })).data.data,
  });

  const statusMut = useMutation({
    mutationFn: (status: string) => candidateApi.updateStatus(candId, status),
    onSuccess: () => {
      toast.success('Candidate status updated');
      qc.invalidateQueries({ queryKey: ['candidate-profile', candId] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const uploadDocMut = useMutation({
    mutationFn: (file: File) => candidateApi.uploadDocument(candId, docType, file),
    onSuccess: () => {
      toast.success('Document uploaded');
      qc.invalidateQueries({ queryKey: ['candidate-profile', candId] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const interviewMut = useMutation({
    mutationFn: () =>
      candidateApi.addInterview(candId, {
        roundName,
        interviewerName,
        outcome,
        feedback,
        mode: 'Online',
      }),
    onSuccess: () => {
      toast.success('Interview feedback recorded');
      setFeedback('');
      qc.invalidateQueries({ queryKey: ['candidate-profile', candId] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  if (isLoading || !profile) {
    return <div className="p-8 text-sm text-slate-500">Loading candidate profile...</div>;
  }

  const c = profile.candidate;
  const theme = getDepartmentTheme(c.departmentCode);

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to="/candidates">
            <Button variant="outline" size="sm"><ArrowLeft className="h-4 w-4" /> Back</Button>
          </Link>
          <div>
            <div className="flex items-center gap-2">
              <h2 className="text-xl font-bold text-slate-900">{c.fullName}</h2>
              <Badge className={theme.badge}>{c.departmentName}</Badge>
              <Badge className={getStatusBadgeClass(c.status)}>{c.status}</Badge>
            </div>
            <p className="text-xs text-slate-500">
              {c.candidateCode} • {c.effectiveDesignation || 'No designation'} • Registered {formatDate(c.registrationDate)}
            </p>
          </div>
        </div>
        <div className="flex flex-wrap gap-2">
          {hasPermission('CANDIDATE_MANAGE') && (
            <Select
              value={c.status}
              onChange={(e) => statusMut.mutate(e.target.value)}
              className="w-48"
            >
              {['REGISTERED', 'SCREENING', 'INTERVIEW_SCHEDULED', 'INTERVIEWED', 'SELECTED', 'REJECTED'].map((s) => (
                <option key={s} value={s}>{s}</option>
              ))}
            </Select>
          )}
          {hasPermission('OFFER_DRAFT') && (
            <Link to={`/offers/new?candidateId=${c.id}&departmentId=${c.departmentId}`}>
              <Button><FilePlus2 className="h-4 w-4" /> Generate Offer Letter</Button>
            </Link>
          )}
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Candidate Information */}
        <Card className="lg:col-span-2">
          <CardHeader><CardTitle>Candidate Profile &amp; Department Details</CardTitle></CardHeader>
          <CardContent className="space-y-4 text-sm">
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-4">
              <div><div className="text-xs text-slate-500">Email</div><div className="font-medium">{c.email}</div></div>
              <div><div className="text-xs text-slate-500">Phone</div><div className="font-medium">{c.phone}</div></div>
              <div><div className="text-xs text-slate-500">Qualification</div><div className="font-medium">{c.qualification || '—'}</div></div>
              <div><div className="text-xs text-slate-500">Experience</div><div className="font-medium">{c.experienceYears ?? 0} yrs</div></div>
              <div><div className="text-xs text-slate-500">Employment Pref</div><div className="font-medium">{c.employmentPreference || '—'}</div></div>
              <div><div className="text-xs text-slate-500">Work Mode</div><div className="font-medium">{c.workMode || '—'}</div></div>
            </div>
            {c.address && (
              <div><div className="text-xs text-slate-500">Address</div><div>{c.address}</div></div>
            )}
            {c.departmentProfile && Object.keys(c.departmentProfile).length > 0 && (
              <div className="rounded-lg bg-slate-50 border border-slate-200 p-3">
                <div className="text-xs font-bold text-slate-700 mb-2">Department-Specific Attributes</div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
                  {Object.entries(c.departmentProfile).map(([k, v]) => (
                    <div key={k}><span className="text-slate-500 capitalize">{k.replace(/([A-Z])/g, ' $1')}:</span> <strong>{String(v)}</strong></div>
                  ))}
                </div>
              </div>
            )}
            {c.interviewFeedback && (
              <div>
                <div className="text-xs text-slate-500">Latest Interview Feedback</div>
                <div className="rounded-lg bg-slate-50 p-3 text-xs mt-1">{c.interviewFeedback}</div>
              </div>
            )}
          </CardContent>
        </Card>

        {/* Supporting Documents */}
        <Card>
          <CardHeader><CardTitle>Candidate Documents</CardTitle></CardHeader>
          <CardContent className="space-y-3">
            {hasPermission('CANDIDATE_MANAGE') && (
              <div className="space-y-2 border-b border-slate-100 pb-3">
                <Select value={docType} onChange={(e) => setDocType(e.target.value)}>
                  <option value="ID_PROOF">Government ID Proof</option>
                  <option value="EDUCATION_CERT">Educational Certificate</option>
                  <option value="EXPERIENCE_LETTER">Experience / Relieving Letter</option>
                  <option value="PORTFOLIO">Portfolio / Project Doc</option>
                  <option value="SUPPORTING_DOC">Other Supporting Doc</option>
                </Select>
                <label className="flex items-center justify-center gap-2 rounded-lg border border-dashed border-slate-300 px-3 py-2 text-xs font-medium text-slate-600 cursor-pointer hover:bg-slate-50">
                  <Upload className="h-3.5 w-3.5" />
                  <span>{uploadDocMut.isPending ? 'Uploading...' : 'Upload Document (PDF/Image/DOCX)'}</span>
                  <input
                    type="file"
                    className="hidden"
                    onChange={(e) => {
                      const f = e.target.files?.[0];
                      if (f) uploadDocMut.mutate(f);
                    }}
                  />
                </label>
              </div>
            )}
            <div className="space-y-2">
              {(profile.documents || []).length === 0 && (
                <div className="text-xs text-slate-400">No documents uploaded yet.</div>
              )}
              {(profile.documents || []).map((doc: any) => (
                <div key={doc.id} className="flex items-center justify-between rounded-lg border border-slate-200 p-2 text-xs">
                  <div className="min-w-0">
                    <div className="font-medium truncate">{doc.fileName}</div>
                    <div className="text-slate-400">{doc.documentType}</div>
                  </div>
                  <Button
                    size="sm"
                    variant="ghost"
                    onClick={async () => {
                      const res = await candidateApi.downloadDocument(doc.id);
                      triggerBlobDownload(res.data, doc.fileName);
                    }}
                  >
                    <Download className="h-3.5 w-3.5" />
                  </Button>
                </div>
              ))}
            </div>
          </CardContent>
        </Card>

        {/* Interview History & Recording */}
        <Card className="lg:col-span-2">
          <CardHeader><CardTitle className="flex items-center gap-2"><Calendar className="h-4 w-4" /> Interview History</CardTitle></CardHeader>
          <CardContent className="space-y-4">
            {hasPermission('CANDIDATE_MANAGE') && (
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  interviewMut.mutate();
                }}
                className="grid grid-cols-1 sm:grid-cols-3 gap-2.5 rounded-lg bg-slate-50 border border-slate-200 p-3"
              >
                <div><Label>Round</Label><Input required value={roundName} onChange={(e) => setRoundName(e.target.value)} /></div>
                <div><Label>Interviewer</Label><Input value={interviewerName} onChange={(e) => setInterviewerName(e.target.value)} /></div>
                <div>
                  <Label>Outcome</Label>
                  <Select value={outcome} onChange={(e) => setOutcome(e.target.value)}>
                    <option value="SCHEDULED">SCHEDULED</option>
                    <option value="PASSED">PASSED</option>
                    <option value="SELECTED">SELECTED</option>
                    <option value="FAILED">FAILED</option>
                  </Select>
                </div>
                <div className="sm:col-span-2"><Label>Feedback</Label><Textarea className="min-h-[60px]" value={feedback} onChange={(e) => setFeedback(e.target.value)} /></div>
                <div className="flex items-end"><Button type="submit" className="w-full" disabled={interviewMut.isPending}>Record Interview</Button></div>
              </form>
            )}
            <div className="space-y-2">
              {(profile.interviews || []).map((ir: any) => (
                <div key={ir.id} className="rounded-lg border border-slate-200 p-3 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-slate-900">{ir.roundName} {ir.interviewerName ? `• ${ir.interviewerName}` : ''}</span>
                    <Badge className={getStatusBadgeClass(ir.outcome)}>{ir.outcome}</Badge>
                  </div>
                  {ir.feedback && <p className="text-slate-600 mt-1">{ir.feedback}</p>}
                </div>
              ))}
            </div>
          </CardContent>
        </Card>

        {/* Generated Offers */}
        <Card>
          <CardHeader><CardTitle>Generated Offer Letters</CardTitle></CardHeader>
          <CardContent className="space-y-2.5">
            {(offersPage?.content || []).length === 0 && (
              <div className="text-xs text-slate-400">No offer letters created for this candidate yet.</div>
            )}
            {(offersPage?.content || []).map((o) => (
              <Link key={o.id} to={`/offers/${o.id}`} className="block rounded-lg border border-slate-200 p-3 hover:bg-slate-50">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-bold text-blue-900">{o.offerNumber}</span>
                  <Badge className={getStatusBadgeClass(o.status)}>{o.status}</Badge>
                </div>
                <div className="text-xs text-slate-600 mt-1">{o.effectiveDesignation} • v{o.currentVersion}</div>
              </Link>
            ))}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
