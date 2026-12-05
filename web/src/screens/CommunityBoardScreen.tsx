import React, { useEffect, useMemo, useState } from 'react';
import { ArrowLeft, Clock, Eye, Flag, MessageCircle, Plus, RefreshCw, Send, ThumbsUp, TrendingUp, Zap } from 'lucide-react';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { Input } from '../components/ui/input';
import { apiClient } from '../lib/api';
import type { CommunityComment, CommunityPost } from '../lib/api';

interface Props { onBack: () => void; onPracticeTopic?: (topic: string) => void; }

const categoryLabels: Record<string, string> = {
  tips: '학습 팁', 'scenario-share': '시나리오 공유', questions: '질문',
  achievements: '성취', feedback: '피드백', general: '자유',
};
const difficultyLabels: Record<string, string> = {
  beginner: '초급', elementary: '초급', intermediate: '중급', advanced: '고급',
};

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
  const [reportedPosts, setReportedPosts] = useState<Set<number>>(new Set());

  const loadPosts = async () => {
    setLoading(true); setError('');
    const result = await apiClient.getCommunityPosts(userId);
    if (result.success && result.data) setPosts(result.data.posts);
    else setError('게시물을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.');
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
    if (result.success) {
      setTitle(''); setContent(''); setShowComposer(false); setSort('recent'); await loadPosts();
    } else setError('게시물을 등록하지 못했습니다. 입력 내용을 유지했으니 다시 시도해 주세요.');
  };

  const toggleLike = async (post: CommunityPost) => {
    const result = await apiClient.toggleCommunityLike(post.id, userId);
    if (result.success && result.data) setPosts(current => current.map(item => item.id === post.id
      ? { ...item, likes: result.data!.likes, likedByMe: result.data!.liked } : item));
    else setError('좋아요를 반영하지 못했습니다. 다시 시도해 주세요.');
  };

  const toggleComments = async (postId: number) => {
    setCommentText('');
    if (expandedPost === postId) { setExpandedPost(null); return; }
    setExpandedPost(postId);
    const result = await apiClient.getCommunityComments(postId);
    if (result.success && result.data) setComments(current => ({ ...current, [postId]: result.data! }));
    else setError('댓글을 불러오지 못했습니다. 다시 시도해 주세요.');
  };

  const addComment = async (postId: number) => {
    if (!commentText.trim()) return;
    const result = await apiClient.createCommunityComment(postId, userId, commentText.trim());
    if (result.success) {
      setCommentText('');
      const refreshed = await apiClient.getCommunityComments(postId);
      if (refreshed.data) setComments(current => ({ ...current, [postId]: refreshed.data! }));
      setPosts(current => current.map(post => post.id === postId ? { ...post, comments: post.comments + 1 } : post));
    } else setError('댓글을 등록하지 못했습니다. 입력 내용을 확인하고 다시 시도해 주세요.');
  };

  const reportPost = async (post: CommunityPost) => {
    if (!userId || reportedPosts.has(post.id)) return;
    if (!window.confirm('이 게시글을 부적절한 콘텐츠로 신고할까요?')) return;
    const result = await apiClient.reportCommunityPost(post.id, userId, 'other');
    if (result.success && result.data?.success) {
      setReportedPosts(current => new Set(current).add(post.id));
    } else setError('신고를 접수하지 못했습니다. 잠시 후 다시 시도해 주세요.');
  };

  return <div className="h-full min-h-0 flex flex-col bg-slate-50">
    <header className="app-page-header">
      <div className="flex items-center gap-4 mb-4">
        <button onClick={onBack} className="p-2 -ml-2" aria-label="뒤로"><ArrowLeft size={24}/></button>
        <div className="flex-1 min-w-0"><h2 className="app-page-title">커뮤니티</h2><p className="app-page-subtitle">다른 학습자의 경험에서 표현과 대화 방법을 배워요</p></div>
        <button onClick={() => void loadPosts()} className="p-2" aria-label="새로고침"><RefreshCw size={20}/></button>
      </div>
      <div className="grid grid-cols-2 gap-2">
        <Button variant={sort === 'trending' ? 'default' : 'outline'} className="h-12 rounded-xl" onClick={() => setSort('trending')}><TrendingUp size={15} className="mr-1.5"/>인기</Button>
        <Button variant={sort === 'recent' ? 'default' : 'outline'} className="h-12 rounded-xl" onClick={() => setSort('recent')}><Clock size={15} className="mr-1.5"/>최신</Button>
      </div>
      <Button className="w-full h-12 mt-3 rounded-xl bg-gradient-to-r from-accent to-primary text-white" onClick={() => setShowComposer(value => !value)}><Plus size={17} className="mr-1.5"/>{showComposer ? '글쓰기 닫기' : '경험 공유하기'}</Button>
    </header>

    <main className="flex-1 min-h-0 overflow-y-auto px-6 py-6 pb-24 space-y-4">
      {showComposer && <Card className="p-4 rounded-3xl border-2 border-primary/20 shadow-sm space-y-3">
        <h3>새 커뮤니티 글</h3>
        <Input value={title} onChange={event => setTitle(event.target.value)} placeholder="제목" maxLength={120}/>
        <textarea value={content} onChange={event => setContent(event.target.value)} placeholder="배운 표현, 어려웠던 상황, 동료에게 묻고 싶은 점을 적어주세요." className="w-full min-h-28 p-3 rounded-xl border bg-white resize-y" maxLength={2000}/>
        <select value={category} onChange={event => setCategory(event.target.value)} className="w-full h-10 px-3 rounded-lg border bg-white" aria-label="게시글 분류">
          <option value="tips">학습 팁</option><option value="scenario-share">시나리오 공유</option><option value="questions">질문</option><option value="achievements">성취</option><option value="feedback">피드백</option><option value="general">자유</option>
        </select>
        <Button className="w-full rounded-xl" disabled={submitting || !title.trim() || !content.trim()} onClick={() => void createPost()}>{submitting ? '등록 중...' : '모두에게 공유'}</Button>
      </Card>}
      {error && <div className="p-3 rounded-xl bg-red-50 text-red-700 text-sm" role="alert"><p>{error}</p><Button size="sm" variant="outline" className="mt-2" onClick={() => void loadPosts()}>다시 시도</Button></div>}
      {loading && <p className="text-center py-12 text-gray-500">커뮤니티를 불러오는 중...</p>}
      {!loading && posts.length === 0 && <Card className="p-8 rounded-3xl border-2 border-gray-100 shadow-sm text-center">첫 번째 학습 경험을 공유해보세요.</Card>}

      {sortedPosts.map(post => {
        const categoryLabel = categoryLabels[post.category] || post.category;
        return <Card key={post.id} className="p-4 rounded-3xl border-2 border-gray-100 shadow-sm hover:border-primary/40 transition-colors">
          <div className="flex items-center gap-3 mb-3">
            <div className="w-10 h-10 rounded-full bg-gradient-to-br from-blue-500 to-purple-500 text-white flex items-center justify-center font-semibold shrink-0">{(post.authorName.trim()[0] || 'B').toUpperCase()}</div>
            <div className="flex-1 min-w-0"><p className="text-sm font-medium truncate">{post.authorName}</p><p className="text-xs text-gray-500">{new Date(post.createdAt).toLocaleString('ko-KR')}</p></div>
            <span className="text-xs px-2 py-1 bg-purple-100 text-purple-700 rounded-full shrink-0">#{categoryLabel}</span>
          </div>

          {post.scenarioTopic && <div className="mb-3 p-3 bg-gradient-to-br from-blue-50 to-purple-50 rounded-xl border border-blue-200">
            <div className="flex items-start gap-2"><Zap size={15} className="text-yellow-600 shrink-0 mt-0.5"/><div className="flex-1 min-w-0"><p className="text-xs text-gray-500 mb-1">공유한 연습 주제</p><h4 className="text-sm leading-snug">{post.scenarioTopic}</h4><div className="flex flex-wrap gap-2 mt-2 text-xs">{post.scenarioDifficulty && <span className="px-2 py-1 bg-white/80 rounded-md text-primary">{difficultyLabels[post.scenarioDifficulty] || post.scenarioDifficulty}</span>}{post.scenarioType && <span className="px-2 py-1 bg-white/80 rounded-md text-gray-600">{post.scenarioType}</span>}</div></div></div>
            {onPracticeTopic && <Button size="sm" className="w-full mt-3 rounded-xl" onClick={() => onPracticeTopic(post.scenarioTopic!)}><Zap size={14} className="mr-1.5"/>이 주제로 연습하기</Button>}
          </div>}

          <button className="block w-full text-left" onClick={() => void toggleComments(post.id)} aria-label={`${post.title} 게시글 상세 및 댓글 열기`}><h3 className="text-base leading-snug">{post.title}</h3><p className="text-sm text-gray-700 whitespace-pre-wrap mt-2 leading-relaxed">{post.content}</p></button>
          <div className="flex items-center justify-between mt-4 pt-3 border-t border-gray-200">
            <span className="flex items-center gap-1 text-xs text-gray-500"><Eye size={14}/>{post.views}</span>
            <div className="flex items-center gap-2">
              <Button size="sm" variant="ghost" className="rounded-xl text-gray-500" disabled={reportedPosts.has(post.id)} onClick={() => void reportPost(post)} aria-label={`${post.title} 신고`}><Flag size={14} className="mr-1.5"/>{reportedPosts.has(post.id) ? '신고됨' : '신고'}</Button>
              <Button size="sm" variant="outline" className="rounded-xl" onClick={() => void toggleComments(post.id)}><MessageCircle size={14} className="mr-1.5"/>{post.comments}</Button>
              <Button size="sm" variant={post.likedByMe ? 'default' : 'outline'} className="rounded-xl" onClick={() => void toggleLike(post)}><ThumbsUp size={14} className={`mr-1.5 ${post.likedByMe ? 'fill-current' : ''}`}/>{post.likes}</Button>
            </div>
          </div>
          {expandedPost === post.id && <div className="mt-3 pt-3 border-t space-y-3">
            {(comments[post.id] || []).length === 0 && <p className="text-sm text-gray-500 text-center py-2">첫 댓글을 남겨보세요.</p>}
            {(comments[post.id] || []).map(comment => <div key={comment.id} className="bg-gray-50 rounded-xl p-3"><p className="text-xs font-medium">{comment.authorName}</p><p className="text-sm mt-1">{comment.content}</p></div>)}
            <div className="flex gap-2"><Input value={commentText} onChange={event => setCommentText(event.target.value)} placeholder="댓글을 입력하세요" maxLength={1000}/><Button onClick={() => void addComment(post.id)} disabled={!commentText.trim()} aria-label="댓글 등록"><Send size={16}/></Button></div>
          </div>}
        </Card>;
      })}
    </main>
  </div>;
}
