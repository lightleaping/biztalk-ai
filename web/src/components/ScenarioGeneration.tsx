import React, { useState } from 'react';
import VoiceInput from '../components/VoiceInput';

interface ScenarioGenerationProps {
  onScenarioGenerated: (scenario: any) => void;
}

const ScenarioGeneration: React.FC<ScenarioGenerationProps> = ({ onScenarioGenerated }) => {
  const [topic, setTopic] = useState('');
  const [difficulty, setDifficulty] = useState('중급');
  const [scenarioType, setScenarioType] = useState('회의');
  const [isGenerating, setIsGenerating] = useState(false);
  const [error, setError] = useState('');

  const handleGenerate = async () => {
    if (!topic.trim()) {
      setError('주제를 입력해주세요.');
      return;
    }

    setIsGenerating(true);
    setError('');

    try {
      const response = await fetch('/api/ai/scenario/generate', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          topic: topic.trim(),
          difficulty,
          scenarioType,
          userLevel: '중급',
          userProfile: {
            level: '중급',
            workExperience: '3년',
            interests: ['비즈니스', '영어'],
            weakAreas: ['발음', '문법']
          }
        }),
      });

      const data = await response.json();

      if (data.success) {
        onScenarioGenerated(data.scenario);
      } else {
        setError(data.error || '시나리오 생성에 실패했습니다.');
      }
    } catch (err) {
      setError('시나리오 생성 중 오류가 발생했습니다.');
    } finally {
      setIsGenerating(false);
    }
  };

  return (
    <div className="max-w-2xl mx-auto p-6 bg-white rounded-lg shadow-lg">
      <h2 className="text-2xl font-bold mb-6 text-gray-800">즉석 시나리오 생성</h2>
      
      <div className="space-y-6">
        {/* 주제 입력 - 음성 입력 지원 */}
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-2">
            주제 *
          </label>
          <VoiceInput
            onTextChange={setTopic}
            placeholder="예: 프로젝트 진행 상황 보고, 고객 불만 처리, 팀 미팅 등"
          />
        </div>

        {/* 난이도 선택 */}
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-2">
            난이도
          </label>
          <select
            value={difficulty}
            onChange={(e) => setDifficulty(e.target.value)}
            className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
          >
            <option value="초급">초급</option>
            <option value="중급">중급</option>
            <option value="고급">고급</option>
          </select>
        </div>

        {/* 시나리오 유형 선택 */}
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-2">
            시나리오 유형
          </label>
          <select
            value={scenarioType}
            onChange={(e) => setScenarioType(e.target.value)}
            className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
          >
            <option value="회의">회의</option>
            <option value="프레젠테이션">프레젠테이션</option>
            <option value="고객상담">고객상담</option>
            <option value="협상">협상</option>
            <option value="면접">면접</option>
            <option value="일반대화">일반대화</option>
          </select>
        </div>

        {/* 오류 메시지 */}
        {error && (
          <div className="bg-red-50 border border-red-200 rounded-md p-3">
            <p className="text-red-600 text-sm">{error}</p>
          </div>
        )}

        {/* 생성 버튼 */}
        <button
          onClick={handleGenerate}
          disabled={isGenerating || !topic.trim()}
          className={`w-full py-3 px-4 rounded-md font-medium transition-colors ${
            isGenerating || !topic.trim()
              ? 'bg-gray-300 text-gray-500 cursor-not-allowed'
              : 'bg-blue-600 text-white hover:bg-blue-700'
          }`}
        >
          {isGenerating ? (
            <div className="flex items-center justify-center gap-2">
              <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin"></div>
              시나리오 생성 중...
            </div>
          ) : (
            '시나리오 생성하기'
          )}
        </button>
      </div>

      {/* 사용 팁 */}
      <div className="mt-6 p-4 bg-blue-50 rounded-md">
        <h3 className="font-medium text-blue-800 mb-2">💡 사용 팁</h3>
        <ul className="text-sm text-blue-700 space-y-1">
          <li>• 주제는 구체적으로 입력하면 더 정확한 시나리오가 생성됩니다.</li>
          <li>• 음성 입력 버튼을 눌러 말로 주제를 입력할 수 있습니다.</li>
          <li>• 예: "프로젝트 지연에 대한 고객사 설명"</li>
        </ul>
      </div>
    </div>
  );
};

export default ScenarioGeneration;
