import React, { useState } from 'react';
import { Button } from '../components/ui/button';
import { Progress } from '../components/ui/progress';
import { ArrowRight, MessageCircle, TrendingUp, TrendingDown } from 'lucide-react';
import { ScenarioCharacterChatScreen } from './ScenarioCharacterChatScreen';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';
import { characterPortrait } from '../lib/visual-assets';

interface Character {
  id: string;
  name: string;
  role: string;
  emoji: string;
  avatarUrl?: string;
  previousLikability: number;
  currentLikability: number;
  relationshipLevel: string;
  message: string;
}

interface CharacterLikabilityScreenProps {
  onContinue: () => void;
  characters: Character[];
  sessionId?: string | null;
}

export function CharacterLikabilityScreen({ onContinue, characters, sessionId }: CharacterLikabilityScreenProps) {
  const [relationshipCharacters, setRelationshipCharacters] = useState(characters);
  const [selectedCharacter, setSelectedCharacter] = useState<Character | null>(null);

  if (selectedCharacter) {
    return (
      <ScenarioCharacterChatScreen
        character={selectedCharacter}
        sessionId={sessionId}
        onBack={() => setSelectedCharacter(null)}
        onRelationshipChange={(currentLikability, relationshipLevel) => {
          setRelationshipCharacters(current => current.map(item => item.id === selectedCharacter.id ? { ...item, currentLikability, relationshipLevel } : item));
          setSelectedCharacter(current => current ? { ...current, currentLikability, relationshipLevel } : current);
        }}
      />
    );
  }

  return (
    <div className="w-full h-full bg-slate-50 flex flex-col">
      {/* Header */}
      <header className="app-page-header app-page-header--gradient relationship-page-header shrink-0">
        <h2 className="app-page-title text-white">캐릭터 관계</h2>
        <p className="app-page-subtitle">이번 대화가 관계에 어떻게 반영됐는지 확인하세요.</p>
      </header>

      {/* Characters Grid */}
      <div className="relationship-page-content flex-1 overflow-y-auto px-6 py-6">
        <div className="relationship-grid mx-auto grid max-w-5xl grid-cols-1 gap-4 sm:grid-cols-2">
          {relationshipCharacters.map((character) => {
            const likabilityChange = character.currentLikability - character.previousLikability;
            const isPositive = likabilityChange > 0;
            const isNegative = likabilityChange < 0;

            return (
              <div
                key={character.id}
                className="relationship-card rounded-3xl border border-gray-200 bg-white p-5 shadow-sm transition-all hover:border-primary"
              >
                {/* Character Info */}
                <div className="relationship-person mb-3 flex flex-col items-center">
                  <ImageWithFallback src={characterPortrait(character.name, character.avatarUrl, character.id)} alt={`${character.name} 프로필 사진`} className="mb-3 h-24 w-24 rounded-full border-4 border-white object-cover shadow-lg ring-2 ring-primary/15" />
                  <h4 className="text-center text-lg font-semibold mb-1">{character.name}</h4>
                  <p className="text-base text-gray-500 text-center">{character.role}</p>
                </div>

                {/* Likability */}
                <div className="relationship-score mb-3">
                  <div className="flex items-center justify-between mb-1.5">
                  <span className="text-base text-gray-600">호감도</span>
                    <div className="flex items-center gap-1">
                      {isPositive && <TrendingUp size={10} className="text-green-500" />}
                      {isNegative && <TrendingDown size={10} className="text-red-500" />}
                      <span className={`text-base font-semibold ${
                        isPositive ? 'text-green-600' : isNegative ? 'text-red-600' : 'text-gray-600'
                      }`}>
                        {character.currentLikability}%
                        {likabilityChange !== 0 && ` (${likabilityChange > 0 ? '+' : ''}${likabilityChange})`}
                      </span>
                    </div>
                  </div>
                  <Progress value={character.currentLikability} className="h-2.5" />
                </div>

                {/* Relationship Level */}
                <div className="relationship-level mb-3 rounded-lg border border-blue-200 bg-blue-50 px-2 py-1 text-center">
                  <p className="text-base font-medium text-primary">{character.relationshipLevel}</p>
                </div>

                {/* Character Message */}
                <div className="relationship-message mb-3 rounded-lg bg-gray-50 p-2">
                  <p className="whitespace-pre-wrap break-words text-base leading-7 text-gray-600 italic">"{character.message}"</p>
                </div>

                {/* Chat Button */}
                <Button
                  onClick={() => setSelectedCharacter(character)}
                  className="relationship-chat-button flex min-h-14 w-full items-center justify-center gap-2 rounded-2xl bg-accent text-white hover:bg-accent/90"
                >
                  <MessageCircle size={20} />
                  <span className="text-base font-semibold">이 인물과 대화하기</span>
                </Button>
              </div>
            );
          })}
        </div>
      </div>

      {/* Bottom Action */}
      <div className="relationship-footer border-t border-gray-200 bg-white px-6 py-4">
        <Button
          onClick={onContinue}
          className="w-full min-h-14 bg-primary hover:bg-primary/90 text-white rounded-2xl flex items-center justify-center gap-2 text-base font-semibold"
        >
          <span>획득 보상 확인</span>
          <ArrowRight size={18} />
        </Button>
      </div>
    </div>
  );
}
