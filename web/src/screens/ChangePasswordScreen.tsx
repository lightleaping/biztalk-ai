import React, { useState } from 'react';
import { ArrowLeft, Lock } from 'lucide-react';
import { Button } from '../components/ui/button';
import { Input } from '../components/ui/input';
import { Card } from '../components/ui/card';
import { apiClient } from '../lib/api';

export function ChangePasswordScreen({ onBack }: { onBack: () => void }) {
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const submit = async () => {
    if (newPassword.length < 8) { setError('새 비밀번호는 8자 이상이어야 합니다.'); return; }
    if (newPassword !== confirmPassword) { setError('새 비밀번호가 일치하지 않습니다.'); return; }
    setLoading(true); setError(''); setMessage('');
    const result = await apiClient.changePassword(currentPassword, newPassword);
    setLoading(false);
    if (result.success && result.data?.success) { setMessage(result.data.message || '비밀번호가 변경되었습니다.'); setCurrentPassword(''); setNewPassword(''); setConfirmPassword(''); }
    else setError(result.error || result.data?.message || '비밀번호 변경에 실패했습니다.');
  };
  return <div className="h-full flex flex-col bg-background"><header className="px-6 pt-6 pb-4 bg-white border-b"><div className="flex items-center gap-3"><button onClick={onBack} className="p-2 -ml-2" aria-label="뒤로"><ArrowLeft/></button><h2>비밀번호 변경</h2></div></header><main className="flex-1 overflow-y-auto p-6"><Card className="p-6 rounded-3xl space-y-4"><div className="w-14 h-14 rounded-full bg-blue-50 flex items-center justify-center"><Lock className="text-primary"/></div><p className="text-sm text-gray-600">이메일로 가입한 계정은 현재 비밀번호를 확인한 뒤 변경할 수 있습니다. Google 계정은 Google 계정 설정에서 비밀번호를 관리합니다.</p><Input type="password" value={currentPassword} onChange={e=>setCurrentPassword(e.target.value)} placeholder="현재 비밀번호" autoComplete="current-password"/><Input type="password" value={newPassword} onChange={e=>setNewPassword(e.target.value)} placeholder="새 비밀번호 (8자 이상)" autoComplete="new-password"/><Input type="password" value={confirmPassword} onChange={e=>setConfirmPassword(e.target.value)} placeholder="새 비밀번호 확인" autoComplete="new-password"/>{error&&<p className="p-3 rounded-xl bg-red-50 text-red-700 text-sm" role="alert">{error}</p>}{message&&<p className="p-3 rounded-xl bg-green-50 text-green-700 text-sm">{message}</p>}<Button onClick={()=>void submit()} disabled={loading||!currentPassword||!newPassword||!confirmPassword} className="w-full h-12">{loading?'변경 중...':'비밀번호 변경'}</Button></Card></main></div>;
}
