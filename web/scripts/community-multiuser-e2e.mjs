const baseUrl = process.env.BIZTALK_API_URL || 'http://127.0.0.1:8080';
async function request(path, { token, method = 'GET', body } = {}) {
  const response = await fetch(`${baseUrl}${path}`, { method, headers: { ...(token ? { authorization: `Bearer ${token}` } : {}), ...(body ? { 'content-type': 'application/json' } : {}) }, ...(body ? { body: JSON.stringify(body) } : {}) });
  const text = await response.text();
  if (!response.ok) throw new Error(`${method} ${path} -> ${response.status}: ${text.slice(0, 300)}`);
  return text ? JSON.parse(text) : null;
}
const guest = async label => request('/api/v1/auth/guest', { method: 'POST', body: { deviceInfo: `community-${label}-${Date.now()}` } });
const first = await guest('author');
const second = await guest('reader');
const title = `공동 검증 게시글 ${Date.now()}`;
const created = await request('/api/community/posts', { token: first.accessToken, method: 'POST', body: { userId: Number(first.userId), title, content: '서로 다른 사용자에게 동일한 게시글과 댓글이 보이는지 확인합니다.', category: 'study' } });
const post = created.data || created;
if (!post?.id) throw new Error('첫 번째 사용자가 게시글을 만들지 못했습니다.');
const listed = await request(`/api/community/posts?userId=${second.userId}&page=0&size=50`, { token: second.accessToken });
const posts = listed.posts || listed.data?.posts || listed.data || [];
if (!posts.some(item => Number(item.id) === Number(post.id) && item.title === title)) throw new Error('두 번째 사용자에게 게시글이 보이지 않습니다.');
const commentCreated = await request(`/api/community/posts/${post.id}/comments`, { token: second.accessToken, method: 'POST', body: { userId: Number(second.userId), content: '두 번째 사용자의 검증 댓글입니다.' } });
const comment = commentCreated.data || commentCreated;
if (!comment?.id) throw new Error('두 번째 사용자가 댓글을 만들지 못했습니다.');
const commentsRaw = await request(`/api/community/posts/${post.id}/comments`, { token: first.accessToken });
const comments = Array.isArray(commentsRaw) ? commentsRaw : (commentsRaw.data || []);
if (!comments.some(item => Number(item.id) === Number(comment.id))) throw new Error('첫 번째 사용자에게 댓글이 보이지 않습니다.');
const likedRaw = await request(`/api/community/posts/${post.id}/like`, { token: second.accessToken, method: 'POST', body: { userId: Number(second.userId) } });
const liked = likedRaw.data || likedRaw;
if (!liked.liked || Number(liked.likes) < 1) throw new Error('좋아요가 공유 상태로 저장되지 않았습니다.');
console.log(JSON.stringify({ success: true, authorUserId: first.userId, readerUserId: second.userId, postId: post.id, commentId: comment.id, likes: liked.likes }, null, 2));
