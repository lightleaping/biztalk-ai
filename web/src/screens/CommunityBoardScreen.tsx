import React, { useEffect, useMemo, useState } from 'react';
import { ArrowLeft, ThumbsUp, MessageCircle, Eye, TrendingUp, Clock, Plus, RefreshCw, Send } from 'lucide-react';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { Input } from '../components/ui/input';
import { apiClient } from '../lib/api';
import type { CommunityComment, CommunityPost } from '../lib/api';

interface Props { onBack: () => void; onViewPost: (postId: number) => void; onPracticeTopic?: (topic: string) => void; }

export function CommunityBoardScreen({ onBack, onPracticeTopic }: Props) {
  const userId = Number(localStorage.getItem('userId') || '0');
  const [posts, setPosts] = useState<CommunityPost[]>([]);
  const [sort, setSort] = useState<'trending' | 'recent'>('trending');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showComposer, setShowComposer] = useState(false);
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [category, setCategory] = useState('tips');
  const [submitting, setSubmitting] = useState(false);
  const [expandedPost, setExpandedPost] = useState<number | null>(null);
  const [comments, setComments] = useState<Record<number, CommunityComment[]>>({});
  const [commentText, setCommentText] = useState('');

  const loadPosts = async () => {
    setLoading(true); setError('');
    const result = await apiClient.getCommunityPosts(userId);
    if (result.success && result.data) setPosts(result.data.posts);
    else setError(result.error || '커뮤니티 게시물을 불러오지 못했습니다.');
    setLoading(false);
  };
  useEffect(() => { void loadPosts(); }, []);

  const sortedPosts = useMemo(() => [...posts].sort((a, b) => sort === 'recent'
    ? new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
    : (b.likes * 3 + b.comments * 2 + b.views) - (a.likes * 3 + a.comments * 2 + a.views)), [posts, sort]);

  const createPost = async () => {
    if (!userId || !title.trim() || !content.trim()) return;
    setSubmitting(true);
    const result = await apiClient.createCommunityPost({ userId, title: title.trim(), content: content.trim(), category });
    setSubmitting(false);
    if (result.success) { setTitle(''); setContent(''); setShowComposer(false); await loadPosts(); }
    else setError(result.error || '게시물을 등록하지 못했습니다.');
  };

  const toggleLike = async (post: CommunityPost) => {
    const result = await apiClient.toggleCommunityLike(post.id, userId);
    if (result.success && result.data) setPosts(current => current.map(item => item.id === post.id ? { ...item, likes: result.data!.likes, likedByMe: result.data!.liked } : item));
    else setError(result.error || '좋아요를 반영하지 못했습니다.');
  };

  const toggleComments = async (postId: number) => {
    setCommentText('');
    if (expandedPost === postId) { setExpandedPost(null); return; }
    setExpandedPost(postId);
    const result = await apiClient.getCommunityComments(postId);
    if (result.success && result.data) setComments(current => ({ ...current, [postId]: result.data! }));
    else setError(result.error || '댓글을 불러오지 못했습니다.');
  };

  const addComment = async (postId: number) => {
    if (!commentText.trim()) return;
    const result = await apiClient.createCommunityComment(postId, userId, commentText.trim());
    if (result.success) {
      setCommentText('');
      const refreshed = await apiClient.getCommunityComments(postId);
      if (refreshed.data) setComments(current => ({ ...current, [postId]: refreshed.data! }));
      setPosts(current => current.map(post => post.id === postId ? { ...post, comments: post.comments + 1 } : post));
    } else setError(result.error || '댓글을 등록하지 못했습니다.');
  };

  return <div className="h-full min-h-0 flex flex-col bg-slate-50">
    <header className="px-5 pt-5 pb-4 bg-white border-b shrink-0">
      <div className="flex items-center gap-3"><button onClick={onBack} className="p-2 -ml-2" aria-label="뒤로"><ArrowLeft size={24}/></button><div className="flex-1"><h2>함께 성장하는 커뮤니티</h2><p className="text-xs text-gray-600">실전 표현과 대화 경험을 모든 사용자와 공유해요</p></div><button onClick={() => void loadPosts()} className="p-2" aria-label="새로고침"><RefreshCw size={18}/></button></div>
      <div className="grid grid-cols-2 gap-2 mt-4"><Button variant={sort === 'trending' ? 'default' : 'outline'} onClick={() => setSort('trending')}><TrendingUp size={15} className="mr-1"/> 인기</Button><Button variant={sort === 'recent' ? 'default' : 'outline'} onClick={() => setSort('recent')}><Clock size={15} className="mr-1"/> 최신</Button></div>
      <Button className="w-full mt-3" onClick={() => setShowComposer(v => !v)}><Plus size={17} className="mr-1"/> 경험 공유하기</Button>
    </header>
    <main className="flex-1 min-h-0 overflow-y-auto px-4 py-4 pb-24 space-y-4">
      {showComposer && <Card className="p-4 space-y-3 border-2 border-primary/30"><h3>새 커뮤니티 글</h3><Input value={title} onChange={e => setTitle(e.target.value)} placeholder="제목" maxLength={120}/><textarea value={content} onChange={e => setContent(e.target.value)} placeholder="배운 표현, 어려웠던 상황, 동료에게 묻고 싶은 점을 적어주세요." className="w-full min-h-28 p-3 rounded-xl border bg-white" maxLength={2000}/><select value={category} onChange={e => setCategory(e.target.value)} className="w-full h-10 px-3 rounded-lg border bg-white"><option value="tips">학습 팁</option><option value="scenario-share">시나리오 공유</option><option value="questions">질문</option><option value="achievements">성취</option><option value="feedback">피드백</option><option value="general">자유</option></select><Button className="w-full" disabled={submitting || !title.trim() || !content.trim()} onClick={() => void createPost()}>{submitting ? '등록 중...' : '모두에게 공유'}</Button></Card>}
      {error && <p className="p-3 rounded-xl bg-red-50 text-red-700 text-sm" role="alert">{error}</p>}
      {loading && <p className="text-center py-12 text-gray-500">커뮤니티를 불러오는 중...</p>}
      {!loading && posts.length === 0 && <Card className="p-8 text-center">첫 번째 학습 경험을 공유해보세요.</Card>}
      {onPracticeTopic && sortedPosts.some(post => post.scenarioTopic) && <Card className="p-4 rounded-2xl border-primary/20"><h3 className="text-sm">공유된 주제로 연습하기</h3><div className="mt-3 flex flex-wrap gap-2">{sortedPosts.filter(post => post.scenarioTopic).slice(0, 6).map(post => <Button key={`practice-${post.id}`} size="sm" variant="outline" onClick={() => onPracticeTopic(post.scenarioTopic!)}>{post.scenarioTopic}</Button>)}</div></Card>}
      {sortedPosts.map(post => <Card key={post.id} className="p-4 rounded-2xl"><div className="flex justify-between"><div><p className="text-sm font-medium">{post.authorName}</p><p className="text-xs text-gray-500">{new Date(post.createdAt).toLocaleString('ko-KR')} · #{post.category}</p></div><span>💬</span></div><h3 className="mt-3">{post.title}</h3><p className="text-sm text-gray-700 whitespace-pre-wrap mt-2">{post.content}</p><div className="flex items-center justify-between mt-4 pt-3 border-t"><span className="flex items-center gap-1 text-xs text-gray-500"><Eye size={14}/> {post.views}</span><div className="flex gap-2"><Button size="sm" variant="outline" onClick={() => void toggleComments(post.id)}><MessageCircle size={14} className="mr-1"/>{post.comments}</Button><Button size="sm" variant={post.likedByMe ? 'default' : 'outline'} onClick={() => void toggleLike(post)}><ThumbsUp size={14} className="mr-1"/>{post.likes}</Button></div></div>{expandedPost === post.id && <div className="mt-3 pt-3 border-t space-y-3">{(comments[post.id] || []).map(c => <div key={c.id} className="bg-gray-50 rounded-xl p-3"><p className="text-xs font-medium">{c.authorName}</p><p className="text-sm mt-1">{c.content}</p></div>)}<div className="flex gap-2"><Input value={commentText} onChange={e => setCommentText(e.target.value)} placeholder="댓글을 입력하세요"/><Button onClick={() => void addComment(post.id)} aria-label="댓글 등록"><Send size={16}/></Button></div></div>}</Card>)}
    </main>
  </div>;
}
