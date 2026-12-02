export type CompletionTier = 'excellent' | 'successful' | 'developing';

export function normalizeScore(value: unknown): number {
  const score = Number(value);
  return Number.isFinite(score) ? Math.max(0, Math.min(100, score)) : 0;
}

/**
 * 별점은 AI의 종합 점수(문법·명확성·전문성·주제 적합성·관계 형성의 가중 결과)를
 * 표시한다. 숨은 선택지와 호감도는 엔딩/배지 조건으로 분리해 학습 점수를 왜곡하지 않는다.
 */
export function calculateStarRating(score: unknown): number {
  const normalized = normalizeScore(score);
  if (normalized >= 90) return 5;
  if (normalized >= 80) return 4;
  if (normalized >= 70) return 3;
  if (normalized >= 60) return 2;
  return 1;
}

export function assessCompletion(score: unknown, likability: unknown, foundHiddenChoice: boolean) {
  const normalizedScore = normalizeScore(score);
  const normalizedLikability = normalizeScore(likability);
  const tier: CompletionTier =
    normalizedScore >= 90 && normalizedLikability >= 80 && foundHiddenChoice
      ? 'excellent'
      : normalizedScore >= 70 && normalizedLikability >= 60
        ? 'successful'
        : 'developing';

  return {
    score: normalizedScore,
    likability: normalizedLikability,
    starRating: calculateStarRating(normalizedScore),
    passed: normalizedScore >= 60,
    tier,
    endingType: tier === 'excellent' ? 'perfect' : tier === 'successful' ? 'good' : 'neutral',
    title: tier === 'excellent' ? '완벽한 파트너십' : tier === 'successful' ? '탄탄한 신뢰 형성' : '성장을 위한 경험',
    description: tier === 'excellent'
      ? '높은 영어 수행 점수와 신뢰 관계를 모두 달성하고 숨은 선택지까지 발견했습니다.'
      : tier === 'successful'
        ? '업무 영어를 효과적으로 사용하고 상대와 안정적인 신뢰 관계를 만들었습니다.'
        : '이번 결과에서 확인한 표현과 피드백을 복습하면 다음 대화에서 더 좋은 결과를 만들 수 있습니다.',
  };
}
