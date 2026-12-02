import { readFile } from 'node:fs/promises';

const source = await readFile(new URL('../src/screens/ScenarioSelectionScreen.tsx', import.meta.url), 'utf8');
const catalogBlock = source.match(/const scenarioCatalog = \[(.*?)\]\.map/s)?.[1] || '';
const koreanBlock = source.match(/const scenarioKoreanTitles = \[(.*?)\];/s)?.[1] || '';
const catalogRows = [...catalogBlock.matchAll(/^\s*\['([^']+)',\s*'([^']+)',\s*'(Beginner|Intermediate|Advanced)',\s*'([^']+)'\],?$/gm)]
  .map(match => ({ title: match[1], description: match[2], difficulty: match[3], icon: match[4] }));
const koreanTitles = [...koreanBlock.matchAll(/'([^']+)'/g)].map(match => match[1]);
const assert = (condition, message) => { if (!condition) throw new Error(message); };
assert(catalogRows.length === 50, `카탈로그 개수 오류: ${catalogRows.length}`);
assert(koreanTitles.length === 50, `한국어 제목 개수 오류: ${koreanTitles.length}`);
assert(new Set(catalogRows.map(item => item.title)).size === 50, '영문 학습 주제가 중복됩니다.');
assert(new Set(koreanTitles).size === 50, '한국어 화면 제목이 중복됩니다.');
assert(koreanTitles.every(title => /[가-힣]/.test(title)), '한국어 화면 제목에 한글이 없는 항목이 있습니다.');
assert(catalogRows.every(item => item.description.length >= 20 && item.icon), '주제 설명 또는 아이콘이 누락됐습니다.');
const difficultyCounts = Object.fromEntries(['Beginner', 'Intermediate', 'Advanced'].map(level => [level, catalogRows.filter(item => item.difficulty === level).length]));
console.log(JSON.stringify({ success: true, catalogCount: catalogRows.length, koreanTitleCount: koreanTitles.length, uniqueTopics: 50, difficultyCounts }, null, 2));
