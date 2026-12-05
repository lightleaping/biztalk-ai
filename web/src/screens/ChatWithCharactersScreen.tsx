import React, { useEffect, useMemo, useState } from 'react';
import { ArrowLeft, Search } from 'lucide-react';
import { Input } from '../components/ui/input';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';
import { apiClient, type CharacterRecord } from '../lib/api';
import { characterPortrait } from '../lib/visual-assets';

interface ChatWithCharactersScreenProps {
  onBack: () => void;
  onSelectCharacter: (characterId: string) => void;
}

export function ChatWithCharactersScreen({ onBack, onSelectCharacter }: ChatWithCharactersScreenProps) {
  const [searchQuery, setSearchQuery] = useState('');
  const [characters, setCharacters] = useState<CharacterRecord[] | null>(null);
  const [error, setError] = useState('');

  useEffect(() => {
    void apiClient.getActiveCharacters().then((result) => {
      if (Array.isArray(result.data)) setCharacters(result.data);
      else setError(result.error || '캐릭터 목록을 불러오지 못했습니다.');
    }).catch(() => setError('캐릭터 목록을 불러오지 못했습니다.'));
  }, []);

  const filteredCharacters = useMemo(() => (characters || []).filter((character) =>
    character.name.toLowerCase().includes(searchQuery.toLowerCase()) || character.role.toLowerCase().includes(searchQuery.toLowerCase())
  ), [characters, searchQuery]);

  return (
    <div className="h-full w-full flex flex-col bg-slate-50">
      <div className="app-page-header">
        <div className="flex items-center gap-4 mb-4">
          <button onClick={onBack} className="app-icon-button -ml-2"><ArrowLeft size={22} /></button>
          <div><h2 className="app-page-title">캐릭터와 대화</h2><p className="app-page-subtitle">AI가 캐릭터 설정에 맞춰 응답합니다</p></div>
        </div>
        <div className="relative">
          <Search size={20} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
          <Input value={searchQuery} onChange={(event) => setSearchQuery(event.target.value)} placeholder="이름 또는 역할 검색" className="pl-10 h-12 rounded-xl bg-gray-50 border-gray-200" />
        </div>
      </div>
      <div className="px-6 py-3 bg-blue-50 border-b border-blue-100"><p className="text-sm text-blue-900">서버에 등록된 캐릭터를 선택하면 OpenAI 기반 자유 대화를 시작합니다.</p></div>
      <div className="flex-1 overflow-y-auto p-6">
        {characters === null && !error && <p className="text-center text-sm text-gray-500 py-12">캐릭터를 불러오는 중입니다.</p>}
        {error && <p className="text-center text-sm text-red-600 py-12">{error}</p>}
        {characters?.length === 0 && <p className="text-center text-sm text-gray-500 py-12">현재 대화 가능한 캐릭터가 없습니다.</p>}
        <div className="grid grid-cols-2 sm:grid-cols-3 gap-6">
          {filteredCharacters.map((character) => (
            <button key={character.id} onClick={() => onSelectCharacter(String(character.id))} className="flex flex-col items-center rounded-2xl p-3 hover:bg-white hover:shadow-md transition-all">
              <div className="w-20 h-20 rounded-full overflow-hidden border-4 border-white shadow-lg mb-3"><ImageWithFallback src={characterPortrait(character.name, character.avatarUrl)} alt={character.name} className="w-full h-full object-cover" /></div>
              <p className="text-sm text-center mb-1">{character.name}</p><p className="text-xs text-gray-500 text-center">{character.role}</p>
            </button>
          ))}
        </div>
        {characters && characters.length > 0 && filteredCharacters.length === 0 && <p className="text-center text-sm text-gray-500 py-12">검색 결과가 없습니다.</p>}
      </div>
    </div>
  );
}
