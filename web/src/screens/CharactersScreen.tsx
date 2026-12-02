import React, { useEffect, useState } from 'react';
import { Card } from '../components/ui/card';
import { Progress } from '../components/ui/progress';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';
import { ArrowLeft, MessageCircle } from 'lucide-react';
import { apiClient, type CharacterRecord, type CharacterRelationship } from '../lib/api';
import { characterPortrait } from '../lib/visual-assets';

interface CharactersScreenProps {
  onBack: () => void;
}

export function CharactersScreen({ onBack }: CharactersScreenProps) {
  const [serverCharacters, setServerCharacters] = useState<CharacterRecord[] | null>(null);
  const [relationships, setRelationships] = useState<CharacterRelationship[]>([]);
  const [error, setError] = useState('');
  useEffect(() => {
    void apiClient.getActiveCharacters().then((result) => {
      if (Array.isArray(result.data)) setServerCharacters(result.data);
      else setError(result.error || '캐릭터 목록을 불러오지 못했습니다.');
    }).catch(() => setError('캐릭터 목록을 불러오지 못했습니다.'));
    const userId = Number(localStorage.getItem('userId') || '0');
    if (userId) void apiClient.getCharacterRelationships(userId).then((result) => Array.isArray(result.data) && setRelationships(result.data));
  }, []);
  const resolvedCharacters = (serverCharacters || []).map((character) => ({
    id: String(character.id), name: character.name, role: character.role,
    avatar: characterPortrait(character.name, character.avatarUrl),
    personality: character.personality || '',
    description: character.background || '',
  }));
  return (
    <div className="h-full flex flex-col bg-background">
      {/* Header */}
      <div className="px-6 pt-6 pb-4 bg-white border-b border-gray-200">
        <div className="flex items-center gap-4 mb-4">
          <button onClick={onBack} className="p-2 -ml-2">
            <ArrowLeft size={24} />
          </button>
          <h2>캐릭터</h2>
        </div>
        <p className="text-sm text-gray-600">
          다양한 직무의 캐릭터와 영어로 대화하며 업무 커뮤니케이션을 연습해요
        </p>
      </div>

      {/* Characters List */}
      <div className="flex-1 overflow-y-auto px-6 py-6 space-y-4">
        {serverCharacters === null && !error && <p className="text-center text-sm text-gray-500 py-10">캐릭터를 불러오는 중입니다.</p>}
        {error && <p className="text-center text-sm text-red-600 py-10">{error}</p>}
        {serverCharacters?.length === 0 && <p className="text-center text-sm text-gray-500 py-10">현재 이용 가능한 캐릭터가 없습니다.</p>}
        {resolvedCharacters.map((character) => {
          const relationship = relationships.find((item) => String(item.characterId) === character.id);
          const likability = Math.round(relationship?.likability ?? 50);
          return (
          <Card key={character.id} className="p-6 rounded-3xl border-2 border-gray-100 hover:border-primary transition-all cursor-pointer">
            <div className="flex items-start gap-4 mb-4">
              <div className="w-16 h-16 rounded-2xl overflow-hidden shadow-lg flex-shrink-0 border-2 border-gray-200">
                <ImageWithFallback
                  src={character.avatar}
                  alt={character.name}
                  className="w-full h-full object-cover"
                />
              </div>
              <div className="flex-1 min-w-0">
                <h3 className="mb-1">{character.name}</h3>
                <p className="text-sm text-gray-600 mb-2">{character.role}</p>
                <div className="flex items-center gap-2"><MessageCircle size={14} className="text-gray-400" /><span className="text-xs text-gray-500">대화 가능</span></div>
              </div>
            </div>

            <p className="text-sm text-gray-700 mb-4">{character.description}</p>

            <div className="p-3 bg-gray-50 rounded-xl mb-4">
              <p className="text-xs text-gray-600 mb-2">성격 특성</p>
              <div className="flex flex-wrap gap-2">
                {character.personality.split(',').map((trait) => trait.trim()).filter(Boolean).map((trait, i) => (
                  <span key={i} className="text-xs px-2 py-1 bg-white rounded border border-gray-200">
                    {trait}
                  </span>
                ))}
              </div>
            </div>

            <div><div className="flex justify-between text-sm mb-2"><span>호감도</span><span>{likability}</span></div><Progress value={likability} className="h-2"/><p className="text-xs text-gray-500 mt-2">대화 {relationship?.conversationCount ?? 0}회</p></div>

          </Card>
          );
        })}
      </div>
    </div>
  );
}
