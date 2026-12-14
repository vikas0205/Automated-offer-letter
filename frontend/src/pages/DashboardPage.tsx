import React from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Legend,
} from 'recharts';
import {
  Users,
  FilePlus2,
  ClipboardCheck,
  UserCheck,
  FileText,
  UserPlus,
  Clock,
  CheckCircle2,
  XCircle,
  Calendar,
} from 'lucide-react';
import { dashboardApi } from '@/api/hrApi';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { formatDate, getDepartmentTheme, getStatusBadgeClass } from '@/lib/utils';

const PIE_COLORS = ['#1d4ed8', '#7e22ce', '#059669', '#d97706', '#e11d48', '#475569'];

export function DashboardPage() {
  const { data: summaryRes, isLoading } = useQuery({
    queryKey: ['dashboard-summary'],
    queryFn: async () => (await dashboardApi.summary()).data.data,
  });

  const { data: deptStats = [] } = useQuery({
    queryKey: ['dashboard-dept-stats'],
    queryFn: async () => (await dashboardApi.departmentStats()).data.data,
  });

  const { data: recStats } = useQuery({
    queryKey: ['dashboard-rec-stats'],
    queryFn: async () => (await dashboardApi.recruitmentStats()).data.data,
  });

  if (isLoading) {
    return (
      <div className="space-y-6">
        <div className="grid grid-cols-2 md:grid-cols-5 gap-4">
          {Array.from({ length: 10 }).map((_, i) => (
            <div key={i} className="h-24 rounded-xl bg-white border border-slate-200 animate-pulse" />
          ))}
        </div>
      </div>
    );
  }

  const s = summaryRes?.statistics || {};
  const statCards = [
    { label: 'Total Candidates', value: s.totalCandidates ?? 0, tone: 'text-slate-900' },
    { label: 'Technical Candidates', value: s.technicalCandidates ?? 0, tone: 'text-blue-700' },
    { label: 'Freelance HR Candidates', value: s.freelanceHrCandidates ?? 0, tone: 'text-purple-700' },
    { label: 'Telecaller Candidates', value: s.telecallerCandidates ?? 0, tone: 'text-emerald-700' },
    { label: 'Under Screening', value: s.candidatesUnderScreening ?? 0, tone: 'text-amber-700' },
    { label: 'Interview Scheduled', value: s.interviewScheduled ?? 0, tone: 'text-indigo-700' },
    { label: 'Selected Candidates', value: s.selectedCandidates ?? 0, tone: 'text-emerald-700' },
    { label: 'Rejected Candidates', value: s.rejectedCandidates ?? 0, tone: 'text-rose-700' },
    { label: 'Pending Offers', value: s.pendingOfferLetters ?? 0, tone: 'text-amber-700' },
    { label: 'Approved Offers', value: s.approvedOfferLetters ?? 0, tone: 'text-blue-700' },
    { label: 'Issued Offers', value: s.issuedOfferLetters ?? 0, tone: 'text-indigo-700' },
    { label: 'Accepted Offers', value: s.acceptedOffers ?? 0, tone: 'text-emerald-700' },
    { label: 'Declined Offers', value: s.declinedOffers ?? 0, tone: 'text-rose-700' },
    { label: 'Total Employees', value: s.totalEmployees ?? 0, tone: 'text-slate-900' },
    { label: 'Active Employees', value: s.activeEmployees ?? 0, tone: 'text-emerald-700' },
  ];

  const acceptanceChartData = recStats?.offerAcceptanceStats
    ? Object.entries(recStats.offerAcceptanceStats).map(([name, value]) => ({ name, value }))
    : [];

  const selectionChartData = recStats?.candidateSelectionStats
    ? Object.entries(recStats.candidateSelectionStats).map(([name, value]) => ({ name, value }))
    : [];

  return (
    <div className="space-y-6">
      {/* Header & Quick Actions */}
      <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Executive HR Dashboard</h2>
          <p className="text-xs text-slate-500">
            Live database metrics across Technical, Freelance HR, and Telecaller departments
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Link to="/candidates?action=new">
            <Button size="sm"><UserPlus className="h-3.5 w-3.5" /> Add Candidate</Button>
          </Link>
          <Link to="/candidates">
            <Button size="sm" variant="outline"><Users className="h-3.5 w-3.5" /> Manage Candidates</Button>
          </Link>
          <Link to="/offers/new">
            <Button size="sm" className="bg-blue-700 hover:bg-blue-800"><FilePlus2 className="h-3.5 w-3.5" /> Generate Offer Letter</Button>
          </Link>
          <Link to="/offers?status=PENDING_APPROVAL">
            <Button size="sm" variant="outline"><ClipboardCheck className="h-3.5 w-3.5" /> Review Pending Offers</Button>
          </Link>
          <Link to="/employees">
            <Button size="sm" variant="outline"><UserCheck className="h-3.5 w-3.5" /> Manage Employees</Button>
          </Link>
          <Link to="/templates">
            <Button size="sm" variant="outline"><FileText className="h-3.5 w-3.5" /> Templates</Button>
          </Link>
        </div>
      </div>

      {/* 15 Real DB Stat Cards */}
      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-3">
        {statCards.map((st) => (
          <Card key={st.label} className="hover:shadow-md transition-shadow">
            <CardContent className="p-4">
              <div className="text-xs font-medium text-slate-500">{st.label}</div>
              <div className={`text-2xl font-bold mt-1 ${st.tone}`}>{st.value}</div>
            </CardContent>
          </Card>
        ))}
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card>
          <CardHeader>
            <CardTitle>Department-Wise Distribution</CardTitle>
          </CardHeader>
          <CardContent className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={deptStats}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="name" tick={{ fontSize: 11 }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                <Tooltip />
                <Legend />
                <Bar dataKey="candidates" name="Candidates" fill="#1d4ed8" radius={[4, 4, 0, 0]} />
                <Bar dataKey="offers" name="Offers" fill="#7e22ce" radius={[4, 4, 0, 0]} />
                <Bar dataKey="employees" name="Employees" fill="#059669" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Monthly Recruitment &amp; Offer Funnel (6 Months)</CardTitle>
          </CardHeader>
          <CardContent className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={recStats?.monthlyRecruitment || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="month" tick={{ fontSize: 11 }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                <Tooltip />
                <Legend />
                <Bar dataKey="registered" name="Registered" fill="#0284c7" radius={[4, 4, 0, 0]} />
                <Bar dataKey="offersGenerated" name="Offers Generated" fill="#1e3a8a" radius={[4, 4, 0, 0]} />
                <Bar dataKey="offersAccepted" name="Offers Accepted" fill="#059669" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Candidate Pipeline Status</CardTitle>
          </CardHeader>
          <CardContent className="h-64">
            {selectionChartData.length === 0 ? (
              <div className="h-full flex items-center justify-center text-xs text-slate-400">
                No candidate records yet
              </div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={selectionChartData} dataKey="value" nameKey="name" outerRadius={80} label>
                    {selectionChartData.map((_, i) => (
                      <Cell key={i} fill={PIE_COLORS[i % PIE_COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip />
                  <Legend />
                </PieChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Offer Acceptance Statistics</CardTitle>
          </CardHeader>
          <CardContent className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie data={acceptanceChartData} dataKey="value" nameKey="name" outerRadius={80} label>
                  {acceptanceChartData.map((_, i) => (
                    <Cell key={i} fill={PIE_COLORS[i % PIE_COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip />
                <Legend />
              </PieChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>
      </div>

      {/* Recent Activities Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><Users className="h-4 w-4 text-blue-700" /> Recently Registered Candidates</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            {(summaryRes?.recentCandidates || []).length === 0 && (
              <p className="text-xs text-slate-400">No candidates registered yet.</p>
            )}
            {(summaryRes?.recentCandidates || []).map((c: any) => (
              <Link
                key={c.id}
                to={`/candidates/${c.id}`}
                className="flex items-center justify-between rounded-lg border border-slate-100 p-2.5 hover:bg-slate-50"
              >
                <div className="min-w-0">
                  <div className="text-sm font-medium text-slate-900 truncate">{c.fullName}</div>
                  <div className="text-xs text-slate-500">{c.candidateCode} • {c.designation || c.departmentName}</div>
                </div>
                <Badge className={getDepartmentTheme(c.departmentCode).badge}>{c.status}</Badge>
              </Link>
            ))}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><Clock className="h-4 w-4 text-amber-600" /> Pending Offer Approvals</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            {(summaryRes?.pendingApprovals || []).length === 0 && (
              <p className="text-xs text-slate-400">No offers pending approval.</p>
            )}
            {(summaryRes?.pendingApprovals || []).map((o: any) => (
              <Link
                key={o.id}
                to={`/offers/${o.id}`}
                className="flex items-center justify-between rounded-lg border border-slate-100 p-2.5 hover:bg-slate-50"
              >
                <div className="min-w-0">
                  <div className="text-sm font-medium text-slate-900 truncate">{o.offerNumber}</div>
                  <div className="text-xs text-slate-500">{o.candidateName} • {o.designation}</div>
                </div>
                <Badge className={getStatusBadgeClass(o.status)}>Review</Badge>
              </Link>
            ))}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><Calendar className="h-4 w-4 text-emerald-700" /> Upcoming Joining Dates</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            {(summaryRes?.upcomingJoiningDates || []).length === 0 && (
              <p className="text-xs text-slate-400">No upcoming joining dates scheduled.</p>
            )}
            {(summaryRes?.upcomingJoiningDates || []).map((j: any) => (
              <Link
                key={j.offerId}
                to={`/offers/${j.offerId}`}
                className="flex items-center justify-between rounded-lg border border-slate-100 p-2.5 hover:bg-slate-50"
              >
                <div className="min-w-0">
                  <div className="text-sm font-medium text-slate-900 truncate">{j.candidateName}</div>
                  <div className="text-xs text-slate-500">{j.designation} • {j.departmentName}</div>
                </div>
                <Badge className="bg-emerald-50 text-emerald-800 border-emerald-200">{formatDate(j.joiningDate)}</Badge>
              </Link>
            ))}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><FileText className="h-4 w-4 text-indigo-700" /> Recently Generated Offers</CardTitle>
          </CardHeader>
          <CardContent className="space-y-2.5">
            {(summaryRes?.recentOffers || []).length === 0 && (
              <p className="text-xs text-slate-400">No offer letters generated yet.</p>
            )}
            {(summaryRes?.recentOffers || []).map((o: any) => (
              <Link key={o.id} to={`/offers/${o.id}`} className="flex items-center justify-between text-xs border-b border-slate-100 pb-2">
                <div>
                  <div className="font-semibold text-slate-800">{o.offerNumber}</div>
                  <div className="text-slate-500">{o.candidateName} • {o.departmentName}</div>
                </div>
                <Badge className={getStatusBadgeClass(o.status)}>{o.status}</Badge>
              </Link>
            ))}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-700" /> Recently Accepted Offers</CardTitle>
          </CardHeader>
          <CardContent className="space-y-2.5">
            {(summaryRes?.recentlyAcceptedOffers || []).length === 0 && (
              <p className="text-xs text-slate-400">No accepted offers recorded yet.</p>
            )}
            {(summaryRes?.recentlyAcceptedOffers || []).map((o: any) => (
              <Link key={o.id} to={`/offers/${o.id}`} className="flex items-center justify-between text-xs border-b border-slate-100 pb-2">
                <div>
                  <div className="font-semibold text-slate-800">{o.candidateName}</div>
                  <div className="text-slate-500">{o.offerNumber} • {o.designation}</div>
                </div>
                <Badge className={getStatusBadgeClass('ACCEPTED')}>ACCEPTED</Badge>
              </Link>
            ))}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><XCircle className="h-4 w-4 text-slate-600" /> Recent Administrative Activities</CardTitle>
          </CardHeader>
          <CardContent className="space-y-2.5">
            {(summaryRes?.recentActivities || []).length === 0 && (
              <p className="text-xs text-slate-400">No recent activities.</p>
            )}
            {(summaryRes?.recentActivities || []).map((a: any) => (
              <div key={a.id} className="text-xs border-b border-slate-100 pb-2">
                <div className="font-medium text-slate-800">{a.summary}</div>
                <div className="text-slate-400">{a.actorEmail} • {a.action}</div>
              </div>
            ))}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
